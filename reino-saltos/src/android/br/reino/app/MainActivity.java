package br.reino.app;

import android.app.Activity;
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
import br.reino.core.App;
import br.reino.core.Art;
import br.reino.core.Audio;
import br.reino.core.Batch;
import java.io.File;
import java.io.FileOutputStream;
import java.io.PrintWriter;
import java.io.StringWriter;
import javax.microedition.khronos.egl.EGLConfig;
import javax.microedition.khronos.opengles.GL10;

/** Tela unica: OpenGL com o jogo, audio em thread propria, controles e toque. */
public final class MainActivity extends Activity {
    private final Object lock = new Object();
    private GLSurfaceView glView;
    private App app;
    private AudioThread audioThread;
    private volatile boolean glBroken;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        installCrashHandler();
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON | WindowManager.LayoutParams.FLAG_FULLSCREEN);

        app = new App(new App.Platform() {
            public File dataDir() { return getFilesDir(); }

            public void exit() {
                runOnUiThread(new Runnable() {
                    public void run() { finish(); }
                });
            }
        });

        glView = new GLSurfaceView(this) {
            @Override
            public boolean onTouchEvent(MotionEvent e) { return touch(e); }
        };
        glView.setEGLContextClientVersion(2);
        glView.setEGLConfigChooser(8, 8, 8, 0, 0, 0);
        glView.setPreserveEGLContextOnPause(true);
        // 1080 linhas: bonecos em alta definicao ficam nitidos (6 pixels por unidade no jogo)
        glView.getHolder().setFixedSize(1920, 1080);
        glView.addOnLayoutChangeListener(new View.OnLayoutChangeListener() {
            private int lastW;

            public void onLayoutChange(View v, int l, int t, int r, int bt, int ol, int ot, int or, int ob) {
                int vw = r - l, vh = bt - t;
                if (vw <= 0 || vh <= 0) return;
                int fw = Math.max(1440, Math.min(2700, Math.round(1080f * vw / vh)));
                if (fw != lastW) {
                    lastW = fw;
                    glView.getHolder().setFixedSize(fw, 1080);
                }
            }
        });
        glView.setRenderer(new GameRenderer());
        setContentView(glView);
        hideSystemUi();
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
            app.onPause();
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

    // ------------------------------------------------------------------ teclas e botoes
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
        boolean pad = fromPad(e.getSource());
        int btn = 0;
        switch (kc) {
            case KeyEvent.KEYCODE_DPAD_UP: btn = App.B_UP; break;
            case KeyEvent.KEYCODE_DPAD_DOWN: btn = App.B_DOWN; break;
            case KeyEvent.KEYCODE_DPAD_LEFT: btn = App.B_LEFT; break;
            case KeyEvent.KEYCODE_DPAD_RIGHT: btn = App.B_RIGHT; break;
            // giro: bolinha (B no padrao Android)
            case KeyEvent.KEYCODE_BUTTON_B:
            case KeyEvent.KEYCODE_C: btn = App.B_SPIN; break;
            // pular: X (A no padrao Android), OK do controle remoto
            case KeyEvent.KEYCODE_BUTTON_A:
            case KeyEvent.KEYCODE_DPAD_CENTER:
            case KeyEvent.KEYCODE_ENTER:
            case KeyEvent.KEYCODE_NUMPAD_ENTER:
            case KeyEvent.KEYCODE_SPACE: btn = App.B_JUMP; break;
            // correr / faisca: quadrado, triangulo, L1, R1, gatilhos; play/pause no controle remoto
            case KeyEvent.KEYCODE_BUTTON_X:
            case KeyEvent.KEYCODE_BUTTON_Y:
            case KeyEvent.KEYCODE_BUTTON_L1:
            case KeyEvent.KEYCODE_BUTTON_R1:
            case KeyEvent.KEYCODE_BUTTON_L2:
            case KeyEvent.KEYCODE_BUTTON_R2:
            case KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE:
            case KeyEvent.KEYCODE_MEDIA_PLAY:
            case KeyEvent.KEYCODE_MEDIA_PAUSE:
            case KeyEvent.KEYCODE_SHIFT_LEFT:
            case KeyEvent.KEYCODE_Z: btn = App.B_RUN; break;
            case KeyEvent.KEYCODE_BUTTON_START:
            case KeyEvent.KEYCODE_BUTTON_SELECT:
            case KeyEvent.KEYCODE_BUTTON_MODE:
            case KeyEvent.KEYCODE_MENU: btn = App.B_START; break;
            case KeyEvent.KEYCODE_BACK:
            case KeyEvent.KEYCODE_ESCAPE: btn = App.B_BACK; break;
        }
        if (btn == 0) return super.dispatchKeyEvent(e);
        synchronized (lock) {
            app.onButton(e.getDeviceId(), btn, down, pad);
        }
        return true;
    }

    /** Estado por controle: direcional em forma de eixo (HAT). */
    private static final class PadInfo {
        int hatX, hatY;
    }

    private final SparseArray<PadInfo> pads = new SparseArray<PadInfo>();

    @Override
    public boolean onGenericMotionEvent(MotionEvent e) {
        if (!fromPad(e.getSource()) || e.getAction() != MotionEvent.ACTION_MOVE) return super.onGenericMotionEvent(e);
        int dev = e.getDeviceId();
        PadInfo p = pads.get(dev);
        if (p == null) {
            p = new PadInfo();
            pads.put(dev, p);
        }
        float lx = e.getAxisValue(MotionEvent.AXIS_X), ly = e.getAxisValue(MotionEvent.AXIS_Y);
        int hx = Math.round(e.getAxisValue(MotionEvent.AXIS_HAT_X)), hy = Math.round(e.getAxisValue(MotionEvent.AXIS_HAT_Y));
        synchronized (lock) {
            if (hx != p.hatX) {
                if (p.hatX < 0) app.onButton(dev, App.B_LEFT, false, true);
                if (p.hatX > 0) app.onButton(dev, App.B_RIGHT, false, true);
                if (hx < 0) app.onButton(dev, App.B_LEFT, true, true);
                if (hx > 0) app.onButton(dev, App.B_RIGHT, true, true);
                p.hatX = hx;
            }
            if (hy != p.hatY) {
                if (p.hatY < 0) app.onButton(dev, App.B_UP, false, true);
                if (p.hatY > 0) app.onButton(dev, App.B_DOWN, false, true);
                if (hy < 0) app.onButton(dev, App.B_UP, true, true);
                if (hy > 0) app.onButton(dev, App.B_DOWN, true, true);
                p.hatY = hy;
            }
            app.onStick(dev, lx, ly);
        }
        return true;
    }

    // ------------------------------------------------------------------ toque
    private boolean touch(MotionEvent e) {
        float sw = glView.getWidth(), sh = glView.getHeight();
        if (sw <= 0 || sh <= 0) return true;
        int am = e.getActionMasked();
        synchronized (lock) {
            switch (am) {
                case MotionEvent.ACTION_DOWN:
                case MotionEvent.ACTION_POINTER_DOWN: {
                    int i = e.getActionIndex();
                    app.onTouch(App.T_DOWN, e.getPointerId(i), e.getX(i), e.getY(i), sw, sh);
                    break;
                }
                case MotionEvent.ACTION_MOVE:
                    for (int i = 0; i < e.getPointerCount(); i++)
                        app.onTouch(App.T_MOVE, e.getPointerId(i), e.getX(i), e.getY(i), sw, sh);
                    break;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_POINTER_UP: {
                    int i = e.getActionIndex();
                    app.onTouch(App.T_UP, e.getPointerId(i), e.getX(i), e.getY(i), sw, sh);
                    break;
                }
                case MotionEvent.ACTION_CANCEL:
                    for (int i = 0; i < e.getPointerCount(); i++)
                        app.onTouch(App.T_UP, e.getPointerId(i), e.getX(i), e.getY(i), sw, sh);
                    break;
            }
        }
        return true;
    }

    // ------------------------------------------------------------------ desenho
    private final class GameRenderer implements GLSurfaceView.Renderer {
        private int w = 1920, h = 1080;
        private long last;

        public void onSurfaceCreated(GL10 unused, EGLConfig config) {
            synchronized (lock) {
                try {
                    app.batch = new Batch(new AndroidGL());
                    app.batch.init(Art.rgba());
                    glBroken = false;
                } catch (Throwable t) {
                    glBroken = true;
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
                app.tick(dt);
                if (!glBroken) app.render(w, h);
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
                    app.audio.render(buf, buf.length); // Audio ja e sincronizado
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
    private void installCrashHandler() {
        final Thread.UncaughtExceptionHandler prev = Thread.getDefaultUncaughtExceptionHandler();
        Thread.setDefaultUncaughtExceptionHandler(new Thread.UncaughtExceptionHandler() {
            public void uncaughtException(Thread t, Throwable ex) {
                try {
                    StringWriter sw = new StringWriter();
                    ex.printStackTrace(new PrintWriter(sw));
                    FileOutputStream out = new FileOutputStream(new File(getFilesDir(), "ultimo_erro.txt"));
                    out.write(sw.toString().getBytes("UTF-8"));
                    out.close();
                } catch (Throwable ignored) {
                }
                if (prev != null) prev.uncaughtException(t, ex);
            }
        });
    }
}
