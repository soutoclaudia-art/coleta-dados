package br.terra.app;

import android.app.Activity;
import android.content.Context;
import android.graphics.Canvas;
import android.media.AudioFormat;
import android.media.AudioManager;
import android.media.AudioTrack;
import android.opengl.GLSurfaceView;
import android.os.Bundle;
import android.util.SparseArray;
import android.view.InputDevice;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.FrameLayout;
import br.terra.core.Audio;
import br.terra.core.Renderer;
import br.terra.core.Tex;
import br.terra.core.Ui;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.PrintWriter;
import java.io.StringWriter;
import javax.microedition.khronos.egl.EGLConfig;
import javax.microedition.khronos.opengles.GL10;

/** Tela unica do jogo: OpenGL por baixo, interface (Canvas) por cima, audio em thread propria. */
public final class MainActivity extends Activity {
    private final Object lock = new Object();
    private GLSurfaceView glView;
    private Hud hud;
    private Ui ui;
    private Renderer renderer;
    private int[] atlas;
    private AudioThread audioThread;
    private final Audio audio = new Audio();
    private volatile String lastError = "";
    private volatile boolean glBroken;

    private static String brief(Throwable t) {
        StringWriter sw = new StringWriter();
        t.printStackTrace(new PrintWriter(sw));
        return sw.toString().replace('\n', ' ').replace('\t', ' ');
    }

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        installCrashHandler();
        lastError = readLastError();
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON | WindowManager.LayoutParams.FLAG_FULLSCREEN);

        atlas = Tex.build();
        renderer = new Renderer(new AndroidGL());
        ui = new Ui(new Ui.Platform() {
            public File dataDir() { return getFilesDir(); }

            public void exit() {
                runOnUiThread(new Runnable() {
                    public void run() { finish(); }
                });
            }

            public String lastError() { return lastError; }

            public boolean deviceConnected(int id) { return InputDevice.getDevice(id) != null; }

            public void savePhoto(final int[] argb, final int w, final int h) {
                // Android 10+: vai para a galeria sem pedir permissao; antes disso fica so no Livro
                if (android.os.Build.VERSION.SDK_INT < 29) return;
                new Thread("foto") {
                    public void run() {
                        try {
                            android.content.ContentValues v = new android.content.ContentValues();
                            v.put("_display_name", "terra-de-blocos-" + System.currentTimeMillis() + ".jpg");
                            v.put("mime_type", "image/jpeg");
                            v.put("relative_path", "Pictures/Terra de Blocos");
                            android.net.Uri u = getContentResolver().insert(android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI, v);
                            if (u == null) return;
                            java.io.OutputStream out = getContentResolver().openOutputStream(u);
                            if (out == null) return;
                            try {
                                android.graphics.Bitmap.createBitmap(argb, w, h, android.graphics.Bitmap.Config.ARGB_8888)
                                        .compress(android.graphics.Bitmap.CompressFormat.JPEG, 92, out);
                            } finally {
                                out.close();
                            }
                        } catch (Exception e) {
                            // sem galeria (TV): a foto continua no Livro
                        } catch (OutOfMemoryError e) {
                            // idem
                        }
                    }
                }.start();
            }

            public void vibrate(int id, int ms) {
                try {
                    android.os.Vibrator v;
                    if (id < 0) v = (android.os.Vibrator) getSystemService(VIBRATOR_SERVICE);
                    else {
                        InputDevice d = InputDevice.getDevice(id);
                        v = d == null ? null : d.getVibrator();
                    }
                    if (v != null && v.hasVibrator()) v.vibrate(ms);
                } catch (RuntimeException e) {
                    // aparelho sem suporte: segue sem vibrar
                }
            }
        }, renderer);
        ui.audio = audio;

        FrameLayout root = new FrameLayout(this);
        glView = new GLSurfaceView(this);
        glView.setEGLContextClientVersion(2);
        glView.setEGLConfigChooser(8, 8, 8, 0, 16, 0);
        glView.setPreserveEGLContextOnPause(true);
        // renderiza com 720 linhas e o hardware amplia: bem mais leve para os sticks de TV.
        // A largura segue a proporcao da area do jogo (celulares sao mais largos que 16:9).
        applySize();
        glView.addOnLayoutChangeListener(new View.OnLayoutChangeListener() {
            public void onLayoutChange(View v, int l, int t, int r, int b, int ol, int ot, int or, int ob) {
                applySize();
            }
        });
        glView.setRenderer(new GameRenderer());
        glView.setFocusable(false);
        root.addView(glView, new FrameLayout.LayoutParams(-1, -1));
        hud = new Hud(this);
        root.addView(hud, new FrameLayout.LayoutParams(-1, -1));
        setContentView(root);
        hideSystemUi();
    }

    private int lastW, lastLines;

    /** Resolucao do 3D: linhas escolhidas nas opcoes; o hardware amplia para a tela. */
    private void applySize() {
        int lines = ui.resLines, vw = glView.getWidth(), vh = glView.getHeight();
        float shape = vw > 0 && vh > 0 ? vw / (float) vh : 16f / 9;
        int fw = Math.round(lines * Math.max(4f / 3, Math.min(2.5f, shape))) & ~1;
        if (fw == lastW && lines == lastLines) return;
        lastW = fw;
        lastLines = lines;
        glView.getHolder().setFixedSize(fw, lines);
    }

    private void hideSystemUi() {
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_FULLSCREEN
                | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                | View.SYSTEM_UI_FLAG_LAYOUT_STABLE);
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) hideSystemUi();
    }

    @Override
    protected void onResume() {
        super.onResume();
        glView.onResume();
        audioThread = new AudioThread();
        audioThread.start();
    }

    @Override
    protected void onPause() {
        synchronized (lock) {
            ui.onPause();
        }
        if (audioThread != null) {
            audioThread.running = false;
            try {
                audioThread.join(500);
            } catch (InterruptedException ignored) {
            }
            audioThread = null;
        }
        glView.onPause();
        super.onPause();
    }

    // ------------------------------------------------------------------ entrada
    private static boolean fromPad(int source) {
        return (source & InputDevice.SOURCE_GAMEPAD) == InputDevice.SOURCE_GAMEPAD
                || (source & InputDevice.SOURCE_JOYSTICK) == InputDevice.SOURCE_JOYSTICK;
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent e) {
        int kc = e.getKeyCode();
        if (kc == KeyEvent.KEYCODE_HOME || kc == KeyEvent.KEYCODE_VOLUME_UP || kc == KeyEvent.KEYCODE_VOLUME_DOWN
                || kc == KeyEvent.KEYCODE_VOLUME_MUTE || kc == KeyEvent.KEYCODE_POWER)
            return super.dispatchKeyEvent(e);
        int action = e.getAction();
        if (action != KeyEvent.ACTION_DOWN && action != KeyEvent.ACTION_UP) return true;
        if (action == KeyEvent.ACTION_DOWN && e.getRepeatCount() > 0) return true;
        boolean down = action == KeyEvent.ACTION_DOWN;
        // alguns controles mandam o direcional como teclado: vale o que o aparelho e, nao so a tecla
        InputDevice src = e.getDevice();
        boolean pad = fromPad(e.getSource()) || src != null && fromPad(src.getSources());
        int dev = e.getDeviceId();
        synchronized (lock) {
            int dir = 0;
            switch (kc) {
                case KeyEvent.KEYCODE_DPAD_UP: dir = Ui.K_UP; break;
                case KeyEvent.KEYCODE_DPAD_DOWN: dir = Ui.K_DOWN; break;
                case KeyEvent.KEYCODE_DPAD_LEFT: dir = Ui.K_LEFT; break;
                case KeyEvent.KEYCODE_DPAD_RIGHT: dir = Ui.K_RIGHT; break;
            }
            if (dir != 0) {
                ui.onKey(dir, down, pad, dev);
            } else if (pad && kc != KeyEvent.KEYCODE_DPAD_CENTER) {
                ui.onPadButton(dev, kc, down);
            } else {
                int k = 0;
                switch (kc) {
                    case KeyEvent.KEYCODE_DPAD_CENTER:
                    case KeyEvent.KEYCODE_ENTER:
                    case KeyEvent.KEYCODE_NUMPAD_ENTER:
                    case KeyEvent.KEYCODE_BUTTON_A: k = Ui.K_OK; break;
                    case KeyEvent.KEYCODE_BACK:
                    case KeyEvent.KEYCODE_ESCAPE:
                    case KeyEvent.KEYCODE_BUTTON_B: k = Ui.K_BACK; break;
                    case KeyEvent.KEYCODE_MENU: k = Ui.K_MENU; break;
                    case KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE:
                    case KeyEvent.KEYCODE_MEDIA_PLAY:
                    case KeyEvent.KEYCODE_MEDIA_PAUSE:
                    case KeyEvent.KEYCODE_SPACE: k = Ui.K_PLAY; break;
                    case KeyEvent.KEYCODE_MEDIA_REWIND:
                    case KeyEvent.KEYCODE_MEDIA_PREVIOUS: k = Ui.K_REW; break;
                    case KeyEvent.KEYCODE_MEDIA_FAST_FORWARD:
                    case KeyEvent.KEYCODE_MEDIA_NEXT: k = Ui.K_FF; break;
                }
                if (k != 0) ui.onKey(k, down, pad, dev);
            }
        }
        hud.invalidate();
        return true;
    }

    /** Calibracao por controle: descobre quais eixos sao gatilhos (repousam em -1). */
    private static final class PadInfo {
        boolean rightZ = true;           // analogico direito em Z/RZ (senao RX/RY)
        int trigL = -1, trigR = -1;      // eixos extras que sao gatilhos (-1..1)
        int hatX, hatY;
    }

    private final SparseArray<PadInfo> pads = new SparseArray<PadInfo>();

    private PadInfo info(MotionEvent e) {
        int id = e.getDeviceId();
        PadInfo p = pads.get(id);
        if (p != null) return p;
        p = new PadInfo();
        InputDevice dev = e.getDevice();
        boolean hasZ = dev != null && dev.getMotionRange(MotionEvent.AXIS_Z, e.getSource()) != null
                && dev.getMotionRange(MotionEvent.AXIS_RZ, e.getSource()) != null;
        boolean hasRX = dev != null && dev.getMotionRange(MotionEvent.AXIS_RX, e.getSource()) != null
                && dev.getMotionRange(MotionEvent.AXIS_RY, e.getSource()) != null;
        float z = e.getAxisValue(MotionEvent.AXIS_Z), rz = e.getAxisValue(MotionEvent.AXIS_RZ);
        float rxv = e.getAxisValue(MotionEvent.AXIS_RX), ryv = e.getAxisValue(MotionEvent.AXIS_RY);
        if (hasZ && hasRX) {
            // um dos pares e o analogico, o outro sao os gatilhos (repousam em -1)
            if (z < -0.9f && rz < -0.9f) {
                p.rightZ = false;
                p.trigL = MotionEvent.AXIS_Z;
                p.trigR = MotionEvent.AXIS_RZ;
            } else {
                p.rightZ = true;
                if (rxv < -0.9f || ryv < -0.9f) {
                    p.trigL = MotionEvent.AXIS_RX;
                    p.trigR = MotionEvent.AXIS_RY;
                }
            }
        } else {
            p.rightZ = hasZ || !hasRX;
        }
        pads.put(id, p);
        return p;
    }

    @Override
    public boolean onGenericMotionEvent(MotionEvent e) {
        if (!fromPad(e.getSource()) || e.getAction() != MotionEvent.ACTION_MOVE) return super.onGenericMotionEvent(e);
        PadInfo p = info(e);
        float lx = e.getAxisValue(MotionEvent.AXIS_X), ly = e.getAxisValue(MotionEvent.AXIS_Y);
        float rx = e.getAxisValue(p.rightZ ? MotionEvent.AXIS_Z : MotionEvent.AXIS_RX);
        float ry = e.getAxisValue(p.rightZ ? MotionEvent.AXIS_RZ : MotionEvent.AXIS_RY);
        float lt = Math.max(e.getAxisValue(MotionEvent.AXIS_LTRIGGER), e.getAxisValue(MotionEvent.AXIS_BRAKE));
        float rt = Math.max(e.getAxisValue(MotionEvent.AXIS_RTRIGGER), e.getAxisValue(MotionEvent.AXIS_GAS));
        if (p.trigL >= 0) lt = Math.max(lt, (e.getAxisValue(p.trigL) + 1) / 2);
        if (p.trigR >= 0) rt = Math.max(rt, (e.getAxisValue(p.trigR) + 1) / 2);
        int hx = Math.round(e.getAxisValue(MotionEvent.AXIS_HAT_X)), hy = Math.round(e.getAxisValue(MotionEvent.AXIS_HAT_Y));
        int dev = e.getDeviceId();
        synchronized (lock) {
            // direcional em forma de eixo (HAT) vira teclas
            if (hx != p.hatX) {
                if (p.hatX < 0) ui.onKey(Ui.K_LEFT, false, true, dev);
                if (p.hatX > 0) ui.onKey(Ui.K_RIGHT, false, true, dev);
                if (hx < 0) ui.onKey(Ui.K_LEFT, true, true, dev);
                if (hx > 0) ui.onKey(Ui.K_RIGHT, true, true, dev);
                p.hatX = hx;
            }
            if (hy != p.hatY) {
                if (p.hatY < 0) ui.onKey(Ui.K_UP, false, true, dev);
                if (p.hatY > 0) ui.onKey(Ui.K_DOWN, false, true, dev);
                if (hy < 0) ui.onKey(Ui.K_UP, true, true, dev);
                if (hy > 0) ui.onKey(Ui.K_DOWN, true, true, dev);
                p.hatY = hy;
            }
            ui.onAxes(dev, lx, ly, rx, ry, lt, rt);
        }
        return true;
    }

    // ------------------------------------------------------------------ desenho
    private final class GameRenderer implements GLSurfaceView.Renderer {
        private int w = 1280, h = 720;
        private long last;
        private int frame;

        public void onSurfaceCreated(GL10 unused, EGLConfig config) {
            synchronized (lock) {
                try {
                    renderer.initGL(atlas);
                    glBroken = false;
                } catch (Throwable t) {
                    glBroken = true;
                    lastError = "OpenGL: " + brief(t);
                }
            }
            last = System.nanoTime();
        }

        public void onSurfaceChanged(GL10 unused, int width, int height) {
            w = width;
            h = height;
        }

        public void onDrawFrame(GL10 unused) {
            long now = System.nanoTime();
            float dt = (now - last) / 1e9f;
            last = now;
            if (dt > 0.1f) dt = 0.1f;
            synchronized (lock) {
                ui.tick(dt);
                if (!glBroken) {
                    try {
                        ui.render(w, h);
                    } catch (RuntimeException t) {
                        glBroken = true;
                        lastError = "Desenho: " + brief(t);
                    }
                }
            }
            if (++frame % 2 == 0) hud.postInvalidate();
            if (ui.resLines != lastLines) runOnUiThread(new Runnable() {
                public void run() { applySize(); }
            });
        }
    }

    private final class Hud extends View {
        private final CanvasPainter painter;

        Hud(Context c) {
            super(c);
            painter = new CanvasPainter(atlas);
            setWillNotDraw(false);
        }

        @Override
        public boolean onTouchEvent(MotionEvent e) {
            int am = e.getActionMasked();
            synchronized (lock) {
                switch (am) {
                    case MotionEvent.ACTION_DOWN:
                    case MotionEvent.ACTION_POINTER_DOWN: {
                        int i = e.getActionIndex();
                        ui.onTouch(Ui.T_DOWN, e.getPointerId(i), e.getX(i), e.getY(i));
                        break;
                    }
                    case MotionEvent.ACTION_MOVE:
                        for (int i = 0; i < e.getPointerCount(); i++)
                            ui.onTouch(Ui.T_MOVE, e.getPointerId(i), e.getX(i), e.getY(i));
                        break;
                    case MotionEvent.ACTION_UP:
                    case MotionEvent.ACTION_POINTER_UP: {
                        int i = e.getActionIndex();
                        ui.onTouch(Ui.T_UP, e.getPointerId(i), e.getX(i), e.getY(i));
                        break;
                    }
                    case MotionEvent.ACTION_CANCEL:
                        for (int i = 0; i < e.getPointerCount(); i++)
                            ui.onTouch(Ui.T_CANCEL, e.getPointerId(i), e.getX(i), e.getY(i));
                        break;
                }
            }
            invalidate();
            return true;
        }

        @Override
        protected void onDraw(Canvas canvas) {
            synchronized (lock) {
                painter.refresh(atlas, renderer.atlasVersion);
                painter.begin(canvas, getWidth(), getHeight());
                ui.draw(painter);
            }
        }
    }

    // ------------------------------------------------------------------ audio
    private final class AudioThread extends Thread {
        volatile boolean running = true;

        public void run() {
            AudioTrack track = null;
            try {
                int min = AudioTrack.getMinBufferSize(Audio.RATE, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT);
                int size = Math.max(min, 4096) * 2;
                track = new AudioTrack(AudioManager.STREAM_MUSIC, Audio.RATE, AudioFormat.CHANNEL_OUT_MONO,
                        AudioFormat.ENCODING_PCM_16BIT, size, AudioTrack.MODE_STREAM);
                track.play();
                short[] buf = new short[1024];
                while (running) {
                    audio.render(buf, buf.length);
                    track.write(buf, 0, buf.length);
                }
            } catch (Throwable t) {
                // sem audio: o jogo continua mudo
            } finally {
                if (track != null) {
                    try {
                        track.stop();
                    } catch (Throwable ignored) {
                    }
                    track.release();
                }
            }
        }
    }

    // ------------------------------------------------------------------ erros
    private File errorFile() { return new File(getFilesDir(), "ultimo_erro.txt"); }

    private void installCrashHandler() {
        final Thread.UncaughtExceptionHandler prev = Thread.getDefaultUncaughtExceptionHandler();
        Thread.setDefaultUncaughtExceptionHandler(new Thread.UncaughtExceptionHandler() {
            public void uncaughtException(Thread t, Throwable ex) {
                try {
                    StringWriter sw = new StringWriter();
                    ex.printStackTrace(new PrintWriter(sw));
                    FileOutputStream out = new FileOutputStream(errorFile());
                    out.write(sw.toString().getBytes("UTF-8"));
                    out.close();
                } catch (Throwable ignored) {
                }
                if (prev != null) prev.uncaughtException(t, ex);
            }
        });
    }

    private String readLastError() {
        File f = errorFile();
        if (!f.exists()) return "";
        try {
            FileInputStream in = new FileInputStream(f);
            byte[] d = new byte[(int) Math.min(f.length(), 4000)];
            int n = in.read(d);
            in.close();
            f.delete();
            String s = new String(d, 0, Math.max(0, n), "UTF-8");
            return s.replace('\n', ' ').replace('\t', ' ');
        } catch (Exception e) {
            return "";
        }
    }
}
