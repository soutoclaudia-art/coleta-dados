package br.terra.core;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;

/** Desenha o mundo com OpenGL ES 2.0 e cuida de carregar/descarregar chunks. */
public final class Renderer {
    private static final String VS =
            "uniform mat4 uVP;\n" +
            "uniform vec3 uOffset;\n" +
            "uniform float uDay;\n" +
            "uniform float uFogStart;\n" +
            "uniform float uFogEnd;\n" +
            "uniform float uTime;\n" +
            "uniform float uWave;\n" +
            "uniform vec3 uCam;\n" +
            "uniform float uMinLight;\n" +
            "uniform float uWind;\n" +
            "uniform float uFlick;\n" +
            "uniform vec3 uTint;\n" +
            "uniform float uShim;\n" +
            "uniform float uCaust;\n" +
            "uniform vec2 uCloud;\n" +
            "uniform float uRefl;\n" +
            "varying vec3 vPos;\n" +
            "varying vec2 vWat;\n" +
            "attribute vec3 aPos;\n" +
            "attribute vec2 aUv;\n" +
            "attribute float aShade;\n" +
            "attribute float aLight;\n" +
            "varying vec2 vUv;\n" +
            "varying vec3 vLight;\n" +
            "varying float vFog;\n" +
            "void main() {\n" +
            "  vec3 p = aPos + uOffset;\n" +
            "  float L = aLight;\n" +
            "  float sway = 0.0;\n" +
            "  float lava = 0.0;\n" +
            "  if (L > 32767.5) { L -= 32768.0; lava = 1.0; }\n" +
            "  if (L > 16383.5) { L -= 16384.0; sway = 1.0; } else if (L > 8191.5) { L -= 8192.0; sway = 0.4; }\n" +
            "  if (sway > 0.0 && uWind > 0.5) {\n" +
            "    vec3 w = p + uCam;\n" +
            "    float ph = uTime * 1.7 + w.x * 0.45 + w.z * 0.6;\n" +
            "    p.x += sin(ph) * 0.07 * sway;\n" +
            "    p.z += cos(ph * 0.8) * 0.05 * sway;\n" +
            "  }\n" +
            "  float shim = 1.0;\n" +
            "  vWat = vec2(uRefl > 0.0 && aShade > 1.01 && aShade < 1.5 ? 1.0 : 0.0, 0.0);\n" +
            "  if (uWave > 0.5 && lava > 0.5) { lava = 0.0; vWat.y = 1.0; }\n" +
            "  if (uWave > 0.5) {\n" +
            "    vec3 w = p + uCam;\n" +
            "    if (abs(fract(w.y) - 0.88) < 0.03) p.y += (sin(w.x * 1.3 + uTime * 1.7) + sin(w.z * 1.1 + uTime * 1.3)) * 0.035 - 0.07;\n" +
            "    shim = 1.0 + uShim * sin(w.x * 0.8 + w.z * 0.6 + uTime * 2.2) + uShim * 0.6 * sin(w.x * 2.3 - w.z * 1.9 + uTime * 3.1);\n" +
            "  }\n" +
            "  if (lava > 0.5) {\n" +
            "    vec3 w = p + uCam;\n" +
            "    if (abs(fract(w.y) - 0.88) < 0.03) p.y += (sin(w.x * 0.9 + uTime * 0.9) + sin(w.z * 0.7 - uTime * 0.7)) * 0.045 - 0.05;\n" +
            "    shim = 0.86 + 0.16 * sin(w.x * 0.7 + w.z * 0.5 - uTime * 1.3) + 0.1 * sin(w.x * 1.9 - w.z * 1.6 + uTime * 2.0);\n" +
            "    vUv = aUv;\n" +
            "  }\n" +
            "  gl_Position = uVP * vec4(p, 1.0);\n" +
            "  vPos = p;\n" +
            "  vUv = aUv;\n" +
            "  float s4 = floor(L / 64.0 + 0.001);\n" +
            "  float sky = s4 * 0.25;\n" +
            "  float bl = (L - s4 * 64.0) * 0.25;\n" +
            "  float bs = pow(0.8, 15.0 - sky) * uDay;\n" +
            "  if (uCloud.y > 0.0 && sky > 13.5) {\n" +
            "    vec3 w = p + uCam;\n" +
            "    float cx = w.x + uCloud.x;\n" +
            "    float c = sin(cx * 0.045) * sin(w.z * 0.06 + 1.7) + 0.45 * sin(cx * 0.13 + w.z * 0.11);\n" +
            "    bs *= 1.0 - uCloud.y * smoothstep(0.25, 0.6, c);\n" +
            "  }\n" +
            "  float bb = pow(0.86, 15.0 - bl) * uFlick;\n" +
            "  vec3 l = max(vec3(bs) * uTint, vec3(bb) * vec3(1.0, 0.86, 0.66));\n" +
            "  l = max(l, vec3(uMinLight));\n" +
            "  if (uCaust > 0.0) {\n" +
            "    vec3 w = p + uCam;\n" +
            "    float q = sin(w.x * 1.7 + uTime * 1.1 + sin(w.z * 1.3 - uTime * 0.7)) * sin(w.z * 1.9 - uTime * 0.9 + sin(w.x * 1.1 + uTime * 0.6));\n" +
            "    shim *= 1.0 + uCaust * q * clamp(sky / 12.0, 0.0, 1.0);\n" +
            "  }\n" +
            "  vLight = (aShade > 1.5 ? vec3(1.0) : l * aShade) * shim;\n" +
            "  float d = length(p.xz);\n" +
            "  vFog = clamp((d - uFogStart) / (uFogEnd - uFogStart), 0.0, 1.0);\n" +
            "}\n";
    private static final String FS =
            "#ifdef GL_FRAGMENT_PRECISION_HIGH\n" +
            "precision highp float;\n" +
            "#else\n" +
            "precision mediump float;\n" +
            "#endif\n" +
            "uniform sampler2D uTex;\n" +
            "uniform vec3 uFogColor;\n" +
            "uniform float uAlpha;\n" +
            // copia propria: um uniform repetido nos dois shaders exige a mesma precisao em ambos
            "uniform vec4 uWat;\n" +
            "uniform vec3 uSunDir;\n" +
            "uniform vec3 uSunCol;\n" +
            "varying vec3 vPos;\n" +
            "varying vec2 vWat;\n" +
            "varying vec2 vUv;\n" +
            "varying vec3 vLight;\n" +
            "varying float vFog;\n" +
            "void main() {\n" +
            "  vec4 t = texture2D(uTex, vUv);\n" +
            "  if (t.a < 0.5) discard;\n" +
            "  vec3 lit = t.rgb * vLight;\n" +
            "  float a = uAlpha;\n" +
            "  if (vWat.y > 0.5) {\n" +
            // corrente: riscos claros descendo (ou correndo) com o tempo
            "    vec3 w = vPos + uWat.xyz;\n" +
            "    float s = sin((w.x + w.z) * 9.0 + sin(w.y * 2.0) * 1.5) * sin(w.y * 3.0 + uWat.w * 9.0 + (w.x - w.z) * 2.0);\n" +
            "    lit *= 1.0 + 0.22 * s;\n" +
            "    a = min(1.0, uAlpha + 0.12);\n" +
            "  }\n" +
            "  if (vWat.x > 0.5) {\n" +
            // reflexo do ceu e do sol (ou da lua) na superficie, com ondinhas
            "    vec2 q = vPos.xz + uWat.xz;\n" +
            "    vec3 nn = normalize(vec3(0.05 * sin(q.x * 2.1 + uWat.w * 1.6) + 0.04 * sin(q.y * 3.7 - uWat.w * 2.1), 1.0,\n" +
            "        0.05 * sin(q.y * 1.8 + uWat.w * 1.3) + 0.04 * sin(q.x * 3.1 + q.y * 2.0 + uWat.w * 1.9)));\n" +
            "    vec3 v = normalize(vPos);\n" +
            "    float f = 1.0 - max(dot(-v, nn), 0.0);\n" +
            "    f = (0.06 + 0.7 * f * f * f * f) * min(1.0, vLight.b * 1.6);\n" +
            "    vec3 r = reflect(v, nn);\n" +
            "    float sp = max(dot(r, uSunDir), 0.0);\n" +
            "    sp = sp * sp; sp = sp * sp; sp = sp * sp; sp = sp * sp;\n" +
            "    float hot = sp * sp; hot = hot * hot * hot;\n" +
            "    vec3 sun = uSunCol * (sp * 0.35 + hot);\n" +
            "    lit = mix(lit, uFogColor * (1.0 - 0.25 * max(r.y, 0.0)) + 0.04, f) + sun;\n" +
            "    a = clamp(a + f * 0.5 + sun.r * 0.6, 0.0, 1.0);\n" +
            "  }\n" +
            "  vec3 c = mix(lit, uFogColor, vFog);\n" +
            "  gl_FragColor = vec4(c, a);\n" +
            "}\n";

    private static final int STRIDE = Mesher.FLOATS * 4;
    private static final int MAX_QUADS = 16384;

    private final GL gl;
    private int uMinLight;
    private int prog, uVP, uOffset, uDay, uFogStart, uFogEnd, uFogColor, uAlpha, uTex, uTime, uWave, uCam;
    private int uWind, uFlick, uTint, uShim, uCloud, uCaust, uRefl, uSunDir, uSunCol, uWat;
    /** Brilho do por/nascer do sol (0..1), calculado a cada quadro. */
    public float glow;
    private float flick = 1f, flickTarget = 1f;
    /** Graficos completos: nuvens, ondas na agua e particulas. Falso no modo leve. */
    public static boolean fancy = true;
    private float clock, cloudK, swampK, snowK, curFogS, curFogE;
    private int tex, ibo, dynVbo;
    private ByteBuffer scratch = ByteBuffer.allocateDirect(1 << 20).order(ByteOrder.nativeOrder());
    private final Mesher mesher = new Mesher();
    private final ArrayList<Chunk> onGpu = new ArrayList<Chunk>();
    private Game last;
    private int[][] offsets;
    private int offsetsFor = -1;
    private float[] dyn = new float[65536];
    private final float[] rz = new float[16];
    private final float[] lidT = new float[2];
    private final float[] proj = new float[16], rx = new float[16], ry = new float[16], view = new float[16], vp = new float[16];
    private int frameNo;

    public int radius = 4;
    /** Campo de visao vertical (graus). */
    public float fovY = 70;
    /** 3.7: a visao abre um pouco ao correr e planar; modo foto esconde a mao e o contorno. */
    public static boolean fovKick = true;
    public boolean photo;
    /** 0..1: fracao dos chunks proximos ja prontos (tela de carregamento). */
    public float progress;
    public boolean glReady;
    public float skyR, skyG, skyB;

    public Renderer(GL gl) { this.gl = gl; }

    // ---------------------------------------------------------------- personagens
    private int[] atlas;
    private final Look[] looks = {Look.boy(), Look.girl()};
    private volatile boolean looksDirty = true;

    /** Aparencia dos jogadores 1 e 2 (as texturas sao refeitas na thread do OpenGL). */
    public void setLooks(Look a, Look b) {
        synchronized (looks) {
            looks[0].copy(a);
            looks[1].copy(b);
        }
        looksDirty = true;
    }

    public Look look(int player) { return looks[player]; }

    /** 3.3: balanço da mao ao andar (acessibilidade). */
    public static boolean bobOn = true;
    private volatile boolean atlasRebuild;

    /** Refaz o atlas (ex.: minerios em alto contraste); aplica no proximo quadro, na thread do OpenGL. */
    public void rebuildAtlas() {
        atlasRebuild = true;
        looksDirty = true;
    }

    /** 3.7: muda quando o atlas muda; a interface 2D do Android refaz a copia dela (bonequinho, icones). */
    public volatile int atlasVersion;
    private volatile int[] atlasReady;
    private volatile boolean atlasBusy;

    /** Troca a estacao do ano: monta as texturas em segundo plano para nao travar o jogo. */
    public void setSeason(final int s) {
        if (TexHi.season == s || atlasBusy) return;
        atlasBusy = true;
        TexHi.season = s;
        Thread t = new Thread("estacao") {
            public void run() {
                try {
                    atlasReady = Tex.build();
                } finally {
                    atlasBusy = false;
                    looksDirty = true;
                }
            }
        };
        t.setPriority(Thread.MIN_PRIORITY);
        t.start();
    }

    public boolean seasonPending() { return atlasBusy || atlasReady != null; }

    private void refreshLooks() {
        if (!looksDirty || atlas == null) return;
        looksDirty = false;
        int[] ready = atlasReady;
        if (ready != null) {
            atlasReady = null;
            System.arraycopy(ready, 0, atlas, 0, Math.min(ready.length, atlas.length));
        }
        if (atlasRebuild) {
            atlasRebuild = false;
            int[] a = Tex.build();
            System.arraycopy(a, 0, atlas, 0, Math.min(a.length, atlas.length));
        }
        synchronized (looks) {
            Skins.paint(atlas, 0, looks[0]);
            Skins.paint(atlas, 1, looks[1]);
        }
        atlasVersion++;
        uploadAtlas();
    }

    private int strip;

    private void uploadAtlas() {
        gl.bindTexture(GL.TEXTURE_2D, tex);
        int[][] mips = Tex.mipmaps(atlas);
        for (int lv = 0, sz = Tex.SIZE; lv < mips.length; lv++, sz /= 2) {
            byte[] rgba = Tex.toRgba(mips[lv]);
            ByteBuffer tb = ByteBuffer.allocateDirect(rgba.length).order(ByteOrder.nativeOrder());
            tb.put(rgba).position(0);
            gl.texImage2D(lv, sz, sz, tb);
        }
        // tira: os blocos mais comuns empilhados, um por linha, para a textura repetir nas faces unidas
        gl.bindTexture(GL.TEXTURE_2D, strip);
        int rows = Mesher.STRIP.length, w = Tex.TILE, h = Tex.TILE * rows;
        int[] cur = null;
        for (int lv = 0; ; lv++) {
            int[] nx = new int[w * h];
            if (w > 1 || cur == null || h == rows) {
                int px = Math.max(1, Tex.TILE >> lv), side = Tex.SIZE >> lv;
                for (int k = 0; k < Mesher.stripN; k++) {
                    int t = Mesher.STRIP[k], tx = (t % Tex.PER_ROW) * px, ty = (t / Tex.PER_ROW) * px;
                    for (int y = 0; y < px; y++) System.arraycopy(mips[lv], (ty + y) * side + tx, nx, (k * px + y) * w, px);
                }
            } else for (int y = 0; y < h; y++) nx[y] = cur[y * 2];
            byte[] rgba = Tex.toRgba(nx);
            ByteBuffer tb = ByteBuffer.allocateDirect(rgba.length).order(ByteOrder.nativeOrder());
            tb.put(rgba).position(0);
            gl.texImage2D(lv, w, h, tb);
            if (w == 1 && h == 1) break;
            cur = nx;
            w = Math.max(1, w / 2);
            h = Math.max(1, h / 2);
        }
        gl.bindTexture(GL.TEXTURE_2D, tex);
    }

    /** Personagem girando no centro do retangulo (editor de personagem). */
    public void preview(int player, int vx, int vy, int w, int h, float t) {
        refreshLooks();
        gl.viewport(vx, vy, w, h);
        gl.scissor(vx, vy, w, h);
        gl.enable(GL.SCISSOR_TEST);
        gl.clearColor(0.16f, 0.24f, 0.42f, 1);
        gl.clear(GL.COLOR_BUFFER_BIT | GL.DEPTH_BUFFER_BIT);
        Mat4.perspective(proj, (float) Math.toRadians(30), w / (float) h, 0.1f, 50f);
        Mat4.rotX(rx, -0.04f);
        Mat4.mul(vp, proj, rx);
        gl.useProgram(prog);
        gl.uniformMatrix4fv(uVP, vp);
        gl.uniform1f(uDay, 1f);
        gl.uniform1f(uMinLight, 0.05f);
        gl.uniform1f(uFogStart, 1e6f);
        gl.uniform1f(uFogEnd, 2e6f);
        gl.uniform3f(uFogColor, 0, 0, 0);
        gl.uniform1f(uAlpha, 1f);
        gl.uniform1i(uTex, 0);
        gl.uniform1f(uWave, 0f);
        gl.uniform3f(uOffset, 0, 0, 0);
        // Uniformes da 3.1: sem eles a previa ficava preta antes de abrir um mundo
        gl.uniform1f(uTime, t);
        gl.uniform3f(uCam, 0, 0, 0);
        gl.uniform1f(uWind, 0f);
        gl.uniform1f(uShim, 0f);
        gl.uniform1f(uCaust, 0f);
        gl.uniform1f(uRefl, 0f);
        gl.uniform1f(uFlick, 1f);
        gl.uniform3f(uTint, 1f, 1f, 1f);
        gl.uniform2f(uCloud, 0f, 0f);
        gl.activeTexture(GL.TEXTURE0);
        gl.bindTexture(GL.TEXTURE_2D, tex);
        gl.enable(GL.DEPTH_TEST);
        gl.enable(GL.CULL_FACE);
        gl.disable(GL.BLEND);
        gl.depthMask(true);
        for (int i = 0; i < 4; i++) gl.enableVertexAttribArray(i);
        gl.bindBuffer(GL.ELEMENT_ARRAY_BUFFER, ibo);
        float swing = (float) Math.sin(t * 2.4f) * 0.06f;
        int n = Skins.mesh(dyn, 0, 0, -0.98, -4.5, (float) (Math.PI + Math.sin(t * 0.7) * 0.9), looks[player], player,
                swing, -swing, 15 * 16);
        gl.bindBuffer(GL.ARRAY_BUFFER, dynVbo);
        gl.bufferData(GL.ARRAY_BUFFER, floats(dyn, n), n * 4, GL.STREAM_DRAW);
        bindVertexArrays(0);
        gl.drawElements(GL.TRIANGLES, n / (Mesher.FLOATS * 4) * 6, GL.UNSIGNED_SHORT, 0);
        gl.disable(GL.SCISSOR_TEST);
    }

    /** Chamar quando a superficie OpenGL for (re)criada: recursos antigos foram perdidos. */
    public void initGL(int[] atlasArgb) {
        int vs = gl.createShader(GL.VERTEX_SHADER, VS);
        int fs = gl.createShader(GL.FRAGMENT_SHADER, FS);
        prog = gl.createProgram(vs, fs, new String[]{"aPos", "aUv", "aShade", "aLight"});
        uVP = gl.getUniformLocation(prog, "uVP");
        uOffset = gl.getUniformLocation(prog, "uOffset");
        uDay = gl.getUniformLocation(prog, "uDay");
        uMinLight = gl.getUniformLocation(prog, "uMinLight");
        uFogStart = gl.getUniformLocation(prog, "uFogStart");
        uFogEnd = gl.getUniformLocation(prog, "uFogEnd");
        uFogColor = gl.getUniformLocation(prog, "uFogColor");
        uAlpha = gl.getUniformLocation(prog, "uAlpha");
        uTex = gl.getUniformLocation(prog, "uTex");
        uTime = gl.getUniformLocation(prog, "uTime");
        uWave = gl.getUniformLocation(prog, "uWave");
        uCam = gl.getUniformLocation(prog, "uCam");
        uWind = gl.getUniformLocation(prog, "uWind");
        uFlick = gl.getUniformLocation(prog, "uFlick");
        uTint = gl.getUniformLocation(prog, "uTint");
        uShim = gl.getUniformLocation(prog, "uShim");
        uCaust = gl.getUniformLocation(prog, "uCaust");
        uRefl = gl.getUniformLocation(prog, "uRefl");
        uWat = gl.getUniformLocation(prog, "uWat");
        uSunDir = gl.getUniformLocation(prog, "uSunDir");
        uSunCol = gl.getUniformLocation(prog, "uSunCol");
        uCloud = gl.getUniformLocation(prog, "uCloud");

        tex = gl.genTexture();
        gl.activeTexture(GL.TEXTURE0);
        gl.bindTexture(GL.TEXTURE_2D, tex);
        // mipmaps: blocos distantes sem cintilar (cada nivel reduz bloco a bloco)
        gl.texParameteri(GL.TEXTURE_2D, GL.TEXTURE_MIN_FILTER, GL.NEAREST_MIPMAP_LINEAR);
        gl.texParameteri(GL.TEXTURE_2D, GL.TEXTURE_MAG_FILTER, GL.NEAREST);
        gl.texParameteri(GL.TEXTURE_2D, GL.TEXTURE_WRAP_S, GL.CLAMP_TO_EDGE);
        gl.texParameteri(GL.TEXTURE_2D, GL.TEXTURE_WRAP_T, GL.CLAMP_TO_EDGE);
        strip = gl.genTexture();
        gl.bindTexture(GL.TEXTURE_2D, strip);
        gl.texParameteri(GL.TEXTURE_2D, GL.TEXTURE_MIN_FILTER, GL.NEAREST_MIPMAP_LINEAR);
        gl.texParameteri(GL.TEXTURE_2D, GL.TEXTURE_MAG_FILTER, GL.NEAREST);
        gl.texParameteri(GL.TEXTURE_2D, GL.TEXTURE_WRAP_S, GL.REPEAT);
        gl.texParameteri(GL.TEXTURE_2D, GL.TEXTURE_WRAP_T, GL.CLAMP_TO_EDGE);
        atlas = atlasArgb;
        looksDirty = true;
        uploadAtlas();

        // indices compartilhados: quad q -> 4q,4q+1,4q+2, 4q,4q+2,4q+3
        ByteBuffer ib = ByteBuffer.allocateDirect(MAX_QUADS * 6 * 2).order(ByteOrder.nativeOrder());
        for (int q = 0; q < MAX_QUADS; q++) {
            int v = q * 4;
            ib.putShort((short) v).putShort((short) (v + 1)).putShort((short) (v + 2))
                    .putShort((short) v).putShort((short) (v + 2)).putShort((short) (v + 3));
        }
        ib.position(0);
        ibo = gl.genBuffer();
        gl.bindBuffer(GL.ELEMENT_ARRAY_BUFFER, ibo);
        gl.bufferData(GL.ELEMENT_ARRAY_BUFFER, ib, MAX_QUADS * 6 * 2, GL.STATIC_DRAW);
        dynVbo = gl.genBuffer();

        // tudo o que estava na GPU se perdeu junto com o contexto
        for (int i = 0; i < onGpu.size(); i++) {
            Chunk c = onGpu.get(i);
            c.vbo = c.wvbo = c.svbo = 0;
            c.quads = c.wquads = c.squads = 0;
            c.gpu = false;
            c.meshDirty = true;
        }
        onGpu.clear();
        if (last != null) for (Chunk c : last.world.chunks()) {
            c.gpu = false;
            c.vbo = c.wvbo = c.svbo = 0;
            c.meshDirty = true;
        }
        glReady = true;
    }

    private void freeChunk(Chunk c) {
        if (c.vbo != 0) gl.deleteBuffer(c.vbo);
        if (c.wvbo != 0) gl.deleteBuffer(c.wvbo);
        if (c.svbo != 0) gl.deleteBuffer(c.svbo);
        c.vbo = c.wvbo = c.svbo = 0;
        c.quads = c.wquads = c.squads = 0;
        c.gpu = false;
        c.meshDirty = true;
    }

    private volatile boolean remesh;

    /** Refaz todas as malhas (mudou o modo de iluminacao). Seguro de chamar fora da thread do OpenGL. */
    public void requestRemesh() { remesh = true; }

    private void freeAll() {
        for (int i = 0; i < onGpu.size(); i++) freeChunk(onGpu.get(i));
        onGpu.clear();
    }

    private int[][] offsets(int r) {
        if (offsetsFor == r) return offsets;
        ArrayList<int[]> list = new ArrayList<int[]>();
        for (int dz = -r; dz <= r; dz++)
            for (int dx = -r; dx <= r; dx++) list.add(new int[]{dx, dz});
        int[][] arr = list.toArray(new int[0][]);
        Arrays.sort(arr, new Comparator<int[]>() {
            public int compare(int[] a, int[] b) {
                return (a[0] * a[0] + a[1] * a[1]) - (b[0] * b[0] + b[1] * b[1]);
            }
        });
        offsets = arr;
        offsetsFor = r;
        return arr;
    }

    private ByteBuffer floats(float[] a, int n) {
        int bytes = n * 4;
        if (scratch.capacity() < bytes) scratch = ByteBuffer.allocateDirect(bytes * 2).order(ByteOrder.nativeOrder());
        scratch.clear();
        scratch.asFloatBuffer().put(a, 0, n);
        scratch.position(0);
        scratch.limit(bytes);
        return scratch;
    }

    private void upload(Chunk c) {
        mesher.build(last.world, c);
        if (c.vbo == 0 && mesher.opN > 0) c.vbo = gl.genBuffer();
        if (c.vbo != 0) {
            gl.bindBuffer(GL.ARRAY_BUFFER, c.vbo);
            gl.bufferData(GL.ARRAY_BUFFER, floats(mesher.op, mesher.opN), mesher.opN * 4, GL.STATIC_DRAW);
        }
        c.quads = mesher.opN / (Mesher.FLOATS * 4);
        if (c.wvbo == 0 && mesher.waN > 0) c.wvbo = gl.genBuffer();
        if (c.wvbo != 0) {
            gl.bindBuffer(GL.ARRAY_BUFFER, c.wvbo);
            gl.bufferData(GL.ARRAY_BUFFER, floats(mesher.wa, mesher.waN), mesher.waN * 4, GL.STATIC_DRAW);
        }
        c.wquads = mesher.waN / (Mesher.FLOATS * 4);
        if (c.svbo == 0 && mesher.stN > 0) c.svbo = gl.genBuffer();
        if (c.svbo != 0) {
            gl.bindBuffer(GL.ARRAY_BUFFER, c.svbo);
            gl.bufferData(GL.ARRAY_BUFFER, floats(mesher.st, mesher.stN), mesher.stN * 4, GL.STATIC_DRAW);
        }
        c.squads = mesher.stN / (Mesher.FLOATS * 4);
        c.meshDirty = false;
        if (!c.gpu) {
            c.gpu = true;
            onGpu.add(c);
        }
    }

    private final int[] ucx = new int[2], ucz = new int[2];

    /** Carrega e monta chunks perto do jogador dentro de um orcamento de tempo. */
    private void manageChunks(Game g, long budgetNs) {
        World w = g.world;
        int pcx = (int) Math.floor(g.p.x) >> 4, pcz = (int) Math.floor(g.p.z) >> 4;
        long t0 = System.nanoTime();
        int[][] off = offsets(radius + 1);
        boolean didWork = false;
        for (int i = 0; i < off.length; i++) {
            int cx = pcx + off[i][0], cz = pcz + off[i][1];
            if (w.chunk(cx, cz) == null) {
                w.load(cx, cz);
                didWork = true;
                if (System.nanoTime() - t0 > budgetNs) break;
            }
        }
        int need = 0, ready = 0;
        int nearR = Math.min(radius, 2);
        for (int i = 0; i < off.length; i++) {
            int dx = off[i][0], dz = off[i][1];
            if (Math.abs(dx) > radius || Math.abs(dz) > radius) continue;
            int cx = pcx + dx, cz = pcz + dz;
            Chunk c = w.chunk(cx, cz);
            boolean near = Math.abs(dx) <= nearR && Math.abs(dz) <= nearR;
            if (near) need++;
            if (c == null) continue;
            if (c.meshDirty) {
                boolean neighbors = true;
                for (int nz = -1; nz <= 1 && neighbors; nz++)
                    for (int nx = -1; nx <= 1; nx++)
                        if (w.chunk(cx + nx, cz + nz) == null) {
                            neighbors = false;
                            break;
                        }
                // chunks proximos sempre; os demais so se ainda houver tempo
                if (neighbors && (!didWork || near || System.nanoTime() - t0 < budgetNs)) {
                    upload(c);
                    didWork = true;
                }
            }
            if (near && !c.meshDirty) ready++;
        }
        // sombra que acompanha o sol: refaz um chunk de cada vez, so quando nao ha outro trabalho
        if (!didWork && Mesher.shadows == 2 && fancy && frameNo % 8 == 0)
            for (int i = 0; i < onGpu.size(); i++) {
                Chunk c = onGpu.get(i);
                if (c.sunPhase != Mesher.sunPhase && !c.meshDirty) {
                    c.meshDirty = true;
                    break;
                }
            }
        progress = need == 0 ? 1 : ready / (float) need;

        if (++frameNo % 90 == 0) {
            // nao descarrega o que esta perto de nenhum dos jogadores
            int np = Math.min(g.players, ucx.length);
            for (int i = 0; i < np; i++) {
                Entity e = g.playerEntity(i);
                ucx[i] = (int) Math.floor(e.x) >> 4;
                ucz[i] = (int) Math.floor(e.z) >> 4;
            }
            ArrayList<Chunk> gone = w.unloadFar(ucx, ucz, np, radius + 3);
            for (int i = 0; i < gone.size(); i++) {
                Chunk c = gone.get(i);
                if (c.gpu) {
                    freeChunk(c);
                    onGpu.remove(c);
                }
            }
        }
    }

    private void bindVertexArrays(int byteOffset) {
        gl.vertexAttribPointer(0, 3, GL.FLOAT, false, STRIDE, byteOffset);
        gl.vertexAttribPointer(1, 2, GL.FLOAT, false, STRIDE, byteOffset + 12);
        gl.vertexAttribPointer(2, 1, GL.FLOAT, false, STRIDE, byteOffset + 20);
        gl.vertexAttribPointer(3, 1, GL.FLOAT, false, STRIDE, byteOffset + 24);
    }

    private void drawQuads(int vbo, int quads) {
        gl.bindBuffer(GL.ARRAY_BUFFER, vbo);
        for (int s = 0; s < quads; s += MAX_QUADS) {
            int n = Math.min(MAX_QUADS, quads - s);
            bindVertexArrays(s * 4 * STRIDE);
            gl.drawElements(GL.TRIANGLES, n * 6, GL.UNSIGNED_SHORT, 0);
        }
    }

    /**
     * Desenha um quadro. loading=true usa orcamento maior para gerar o mundo rapido.
     */
    public void frame(Game g, int w, int h, boolean loading) {
        frame(g, 0, 0, w, h, loading, 1);
    }

    /**
     * Desenha a visao do jogador ligado no retangulo (vx, vy, w, h) da tela (origem embaixo).
     * views = quantas visoes por quadro (divide o tempo de montar chunks).
     */
    public void frame(Game g, int vx, int vy, int w, int h, boolean loading, int views) {
        gl.viewport(vx, vy, w, h);
        gl.scissor(vx, vy, w, h);
        gl.enable(GL.SCISSOR_TEST);
        try {
            frameView(g, w, h, loading, views);
        } finally {
            gl.disable(GL.SCISSOR_TEST);
        }
    }

    private void frameView(Game g, int w, int h, boolean loading, int views) {
        refreshLooks();
        if (remesh) {
            // refaz aos poucos: a malha antiga fica na tela ate a nova ficar pronta
            remesh = false;
            for (int i = 0; i < onGpu.size(); i++) onGpu.get(i).meshDirty = true;
        }
        if (g != last) {
            freeAll();
            last = g;
            progress = 0;
        }
        if (g == null) {
            gl.clearColor(0.08f, 0.10f, 0.18f, 1);
            gl.clear(GL.COLOR_BUFFER_BIT | GL.DEPTH_BUFFER_BIT);
            return;
        }
        Mesher.setSun(sunAngle(g));
        manageChunks(g, (loading ? 45_000_000L : 5_000_000L) / Math.max(1, views));

        float day = g.daylight();
        boolean soft = softSky && fancy;
        if (soft && !g.inAbyss()) { // a luz sobe e desce em curva, sem tranco no comeco e no fim
            float k = Math.max(0f, Math.min(1f, (day - 0.25f) / 0.75f));
            day = 0.25f + 0.75f * k * k * (3 - 2 * k);
        }
        boolean under = g.headInWater();
        skyR = lerp(0.02f, 0.45f, (day - 0.25f) / 0.75f);
        skyG = lerp(0.03f, 0.72f, (day - 0.25f) / 0.75f);
        skyB = lerp(0.09f, 1.00f, (day - 0.25f) / 0.75f);
        if (g.rainLevel > 0) {
            float k = g.rainLevel * 0.45f, gray = (skyR + skyG + skyB) / 3 * 0.85f;
            skyR += (gray - skyR) * k;
            skyG += (gray - skyG) * k;
            skyB += (gray - skyB) * k;
        }
        glow = under ? 0f : g.sunsetGlow();
        if (glow > 0) {
            float k = glow * 0.75f;
            skyR += (1.00f - skyR) * k;
            skyG += (0.55f - skyG) * k;
            skyB += (0.30f - skyB) * k;
        }
        if (under) {
            // claro perto da superficie, escuro no fundo
            float deep = (float) Math.max(0, Math.min(1, (WorldGen.SEA + 1 - g.eyeY()) / 16.0));
            skyR = lerp(0.14f, 0.04f, deep) * day;
            skyG = lerp(0.42f, 0.17f, deep) * day;
            skyB = lerp(0.72f, 0.42f, deep) * day;
        }
        // 3.5: Abismo de Brasa: ceu vermelho escuro, sem sol, chuva nem nuvens
        boolean abyss = g.inAbyss();
        if (abyss && !under) {
            skyR = 0.34f;
            skyG = 0.09f;
            skyB = 0.05f;
            glow = 0;
        }
        // 3.3: neblina por bioma (pantano esverdeado e denso, neve azulada) e clarao do raio
        int bio = g.world.gen.biome((int) Math.floor(g.p.x), (int) Math.floor(g.p.z));
        swampK += ((bio == WorldGen.SWAMP && !under ? 1f : 0f) - swampK) * 0.02f;
        snowK += ((bio == WorldGen.SNOWY && !under ? 1f : 0f) - snowK) * 0.02f;
        if (swampK > 0.01f) {
            float k = swampK * 0.55f * Math.min(1f, day * 1.4f);
            skyR += (0.42f * day - skyR) * k;
            skyG += (0.52f * day - skyG) * k;
            skyB += (0.38f * day - skyB) * k;
        }
        if (snowK > 0.01f) {
            float k = snowK * 0.35f * Math.min(1f, day * 1.4f);
            skyR += (0.80f * day - skyR) * k;
            skyG += (0.88f * day - skyG) * k;
            skyB += (1.00f * day - skyB) * k;
        }
        if (g.flash > 0 && !under) {
            float k = Math.min(1f, g.flash);
            skyR += (0.9f - skyR) * k;
            skyG += (0.92f - skyG) * k;
            skyB += (1.0f - skyB) * k;
        }
        gl.clearColor(skyR, skyG, skyB, 1);
        gl.clear(GL.COLOR_BUFFER_BIT | GL.DEPTH_BUFFER_BIT);
        if (loading) return;

        float far = radius * 16 + 8;
        clock = (float) (g.time % 10000.0);
        // camera: olho do jogador, ou atras dele na terceira pessoa (sem atravessar blocos)
        double cx = g.p.x, cy = g.eyeY(), cz = g.p.z;
        // morrendo: o personagem tomba de lado e a camera desce ate o chao
        float fall = g.dead ? Math.min(1f, g.deathTime / 0.55f) : 0f;
        fall = fall * fall * (3 - 2 * fall);
        cy -= fall * 1.35;
        if (g.p.downT > 0 && !g.outside()) cy -= 1.0; // caido: visao rente ao chao
        if (g.outside() && !g.playerDead(g.cur)) {
            double lx = g.lookX(), ly = g.lookY(), lz = g.lookZ(), dist = 4.0;
            for (double d = 0.3; d <= 4.0; d += 0.1) {
                double tx = cx - lx * d, ty = cy - ly * d, tz = cz - lz * d;
                if (Blocks.OPAQUE[g.world.get((int) Math.floor(tx), (int) Math.floor(ty), (int) Math.floor(tz))]) {
                    dist = Math.max(0.3, d - 0.3);
                    break;
                }
            }
            cx -= lx * dist;
            cy -= ly * dist;
            cz -= lz * dist;
        }
        Mat4.perspective(proj, (float) Math.toRadians(fovY + (fovKick ? 9f * g.p.fovK : 0f)), w / (float) h, 0.08f, far + 16);
        Mat4.rotX(rx, -g.pitch);
        Mat4.rotY(ry, -g.p.yaw);
        Mat4.mul(view, rx, ry);
        if (fall > 0) {
            Mat4.rotZ(rz, fall * 1.45f);
            Mat4.mul(view, rz, view);
        }
        Mat4.mul(vp, proj, view);
        System.arraycopy(vp, 0, viewVp[g.cur], 0, 16);
        viewCam[g.cur][0] = cx;
        viewCam[g.cur][1] = cy;
        viewCam[g.cur][2] = cz;

        gl.useProgram(prog);
        gl.uniformMatrix4fv(uVP, vp);
        gl.uniform1f(uDay, day);
        gl.uniform1f(uMinLight, g.p.nightVision > 0 ? 0.7f : 0.05f);
        float fogS = far * (0.62f - 0.45f * swampK - 0.2f * snowK), fogE = far * (1f - 0.35f * swampK - 0.12f * snowK);
        if (abyss) {
            fogS = far * 0.3f;
            fogE = far * 0.85f;
        }
        curFogS = under ? 2 : fogS;
        boolean mask = under && g.wears(Items.MASK);
        curFogE = under ? Math.min(far, mask ? 62 : 30) : fogE;
        if (mask) gl.uniform1f(uMinLight, g.p.nightVision > 0 ? 0.7f : 0.22f);
        gl.uniform1f(uFogStart, curFogS);
        gl.uniform1f(uFogEnd, curFogE);
        gl.uniform3f(uFogColor, skyR, skyG, skyB);
        gl.uniform1f(uAlpha, 1f);
        gl.uniform1i(uTex, 0);
        gl.uniform1f(uTime, clock);
        gl.uniform1f(uWave, 0f);
        gl.uniform3f(uCam, (float) cx, (float) cy, (float) cz);
        gl.uniform4f(uWat, (float) cx, (float) cy, (float) cz, clock);
        gl.uniform1f(uWind, fancy ? 1f : 0f);
        gl.uniform1f(uShim, fancy ? 0.13f : 0.09f);
        gl.uniform1f(uRefl, 0f);
        gl.uniform1f(uCaust, under && fancy ? 0.34f * day : 0f);
        if (fancy) {
            if (Math.abs(flick - flickTarget) < 0.01f) flickTarget = 0.88f + (float) Math.random() * 0.12f;
            flick += (flickTarget - flick) * 0.25f;
        } else flick = 1f;
        gl.uniform1f(uFlick, flick);
        float fl = 1f + g.flash * 1.6f;
        if (abyss) gl.uniform3f(uTint, 1.12f, 0.9f, 0.82f);
        else gl.uniform3f(uTint, fl, fl * (1f - 0.16f * glow), fl * (1f - 0.32f * glow));
        cloudK = fancy && !under && day > 0.5f && !abyss ? 0.24f * (1f - g.rainLevel) : 0f;
        gl.uniform2f(uCloud, (float) ((g.time * 0.8) % 100000.0), cloudK);
        gl.activeTexture(GL.TEXTURE0);
        gl.bindTexture(GL.TEXTURE_2D, tex);
        gl.enable(GL.DEPTH_TEST);
        gl.enable(GL.CULL_FACE);
        gl.cullFace(GL.BACK);
        gl.disable(GL.BLEND);
        gl.depthMask(true);
        gl.enableVertexAttribArray(0);
        gl.enableVertexAttribArray(1);
        gl.enableVertexAttribArray(2);
        gl.enableVertexAttribArray(3);
        gl.bindBuffer(GL.ELEMENT_ARRAY_BUFFER, ibo);

        if (!under && !g.inAbyss()) drawSky(g, day, far, cx, cy, cz);

        float fx = (float) -Math.sin(g.p.yaw), fz = (float) -Math.cos(g.p.yaw);
        boolean steep = Math.abs(g.pitch) > 0.9f;
        float maxD = far + 24;

        for (int pass = 0; pass < 2; pass++) {
        gl.bindTexture(GL.TEXTURE_2D, pass == 0 ? strip : tex);
        for (int i = 0; i < onGpu.size(); i++) {
            Chunk c = onGpu.get(i);
            if ((pass == 0 ? c.squads : c.quads) == 0) continue;
            float ox = (float) (c.cx * 16 - cx), oz = (float) (c.cz * 16 - cz);
            float mx = ox + 8, mz = oz + 8;
            if (mx * mx + mz * mz > maxD * maxD) continue;
            if (!steep && mx * fx + mz * fz < -24) continue;
            gl.uniform3f(uOffset, ox, (float) -cy, oz);
            if (pass == 0) drawQuads(c.svbo, c.squads);
            else drawQuads(c.vbo, c.quads);
        }
        }

        // criaturas
        int n = 0;
        int per = 6 * 4 * Mesher.FLOATS;
        for (int i = 0; i < g.mobs.size(); i++) {
            n = ensureDyn(n, per * 26);
            n = mobMesh(g, g.mobs.get(i), n, cx, cy, cz);
            n = ensureDyn(n, per * 6);
            n = dress(g, g.mobs.get(i), n, cx, cy, cz);
            Mob pm = g.mobs.get(i);
            if (pm.carry != null) {
                // item na boca (ou nas patas do papagaio)
                n = ensureDyn(n, 8 * Mesher.FLOATS);
                double fr = pm.type == Mob.PARROT ? 0 : pm.w * 0.5 + 0.35;
                n = Mesher.sprite(dyn, n, pm.x - Math.sin(pm.yaw) * fr - cx, pm.y + (pm.type == Mob.PARROT ? -0.25 : 0.4) - cy,
                        pm.z - Math.cos(pm.yaw) * fr - cz, pm.yaw, 0.34f, Items.icon(pm.carry.item), lightAt(g, pm.x, pm.y + 0.6, pm.z));
            }
        }
        // tampa do bau aberto: levanta girando na dobradica de tras
        for (int j = 0; j < g.players; j++) {
            Container ct = g.playerContainer(j);
            boolean open = ct != null && ct.type == Blocks.CHEST && g.world.get(ct.x, ct.y, ct.z) == Blocks.CHEST;
            lidT[j] = open ? Math.min(1f, lidT[j] + 0.12f) : 0f;
            if (!open) continue;
            n = ensureDyn(n, per * 3);
            float t = lidT[j];
            t = t * t * (3 - 2 * t);
            int[] fd = Mesher.DIR[Mesher.FRONT_FACE[g.world.meta(ct.x, ct.y, ct.z) & 3]];
            float lt = lightAt(g, ct.x + 0.5, ct.y + 1.1, ct.z + 0.5);
            double bx = ct.x + 0.5 - cx, by = ct.y + 1.0 - cy, bz = ct.z + 0.5 - cz;
            // fundo escuro aparecendo
            n = Mesher.box(dyn, n, bx, by, bz, 0, -0.43f, 0.002f, -0.43f, 0.43f, 0.006f, 0.43f, Tex.C_BLACK, Tex.C_BLACK, 0.5f, lt);
            int start = n;
            n = Mesher.box(dyn, n, bx, by, bz, 0, -0.5f, 0.004f, -0.5f, 0.5f, 0.16f, 0.5f, Tex.CHEST_SIDE, Tex.CHEST_SIDE, 1f, lt);
            double a = t * Math.toRadians(80), ca = Math.cos(a), sa = Math.sin(a);
            double hx = bx - fd[0] * 0.5, hz = bz - fd[2] * 0.5; // dobradica atras
            for (int k = start; k < n; k += Mesher.FLOATS) {
                double rx = dyn[k] - hx, ry = dyn[k + 1] - by, rz = dyn[k + 2] - hz;
                double s = rx * fd[0] + rz * fd[2];          // distancia da dobradica para a frente
                double ns = s * ca - ry * sa, nu = s * sa + ry * ca;
                dyn[k] = (float) (hx + rx + (ns - s) * fd[0]);
                dyn[k + 1] = (float) (by + nu);
                dyn[k + 2] = (float) (hz + rz + (ns - s) * fd[2]);
            }
        }
        // 3.6: molduras com item e suportes de armadura
        for (Container ct : g.containers.values()) {
            if (ct.type != Blocks.ITEM_FRAME && ct.type != Blocks.ARMOR_STAND) continue;
            double fx0 = ct.x + 0.5 - cx, fy0 = ct.y - cy, fz0 = ct.z + 0.5 - cz;
            if (fx0 * fx0 + fz0 * fz0 > 32 * 32 || g.world.get(ct.x, ct.y, ct.z) != ct.type) continue;
            int f = g.world.meta(ct.x, ct.y, ct.z) & 3;
            float lt = lightAt(g, ct.x + 0.5, ct.y + 0.5, ct.z + 0.5);
            if (ct.type == Blocks.ITEM_FRAME) {
                if (ct.inv.id[0] == 0) continue;
                double off = 0.42;
                int[] ox = {0, -1, 0, 1}, oz = {-1, 0, 1, 0};
                n = ensureDyn(n, 8 * Mesher.FLOATS);
                n = Mesher.sprite(dyn, n, fx0 + ox[f] * off, fy0 + 0.25, fz0 + oz[f] * off, f * (float) Math.PI / 2, 0.5f, Items.icon(ct.inv.id[0]), lt);
            } else {
                float yw = f * (float) Math.PI / 2;
                n = ensureDyn(n, per * 18);
                n = Mesher.box(dyn, n, fx0, fy0, fz0, yw, -0.06f, 0.9f, -0.06f, 0.06f, 1.7f, 0.06f, Tex.PLANKS, Tex.PLANKS, 1f, lt);
                n = Mesher.box(dyn, n, fx0, fy0, fz0, yw, -0.36f, 1.24f, -0.05f, 0.36f, 1.34f, 0.05f, Tex.PLANKS, Tex.PLANKS, 1f, lt);
                for (int k = 0; k < 4; k++) worn[k] = ct.inv.id[k];
                n = Skins.armor(dyn, n, fx0, fy0 + 0.04, fz0, yw, STAND_LOOK, worn, 0, 0, lt);
            }
        }
        // mortas: tombam de lado (gira em volta do eixo frente-tras)
        for (int i = 0; i < g.dyingMobs.size(); i++) {
            Mob m = g.dyingMobs.get(i);
            n = ensureDyn(n, per * 26);
            int start = n;
            float wa = m.walkAnim;
            n = mobMesh(g, m, n, cx, cy, cz);
            m.walkAnim = wa;
            float t = Math.min(1f, m.deathAnim / 0.45f);
            t = t * t * (3 - 2 * t);
            double a = t * Math.PI / 2, ca = Math.cos(a), sa = Math.sin(a);
            double ox = m.x - cx, oy = m.y - cy, oz = m.z - cz;
            double rxv = Math.cos(m.yaw), rzv = -Math.sin(m.yaw);
            for (int k = start; k < n; k += Mesher.FLOATS) {
                double px = dyn[k] - ox, py = dyn[k + 1] - oy, pz = dyn[k + 2] - oz;
                double side = px * rxv + pz * rzv;
                double ns = side * ca + py * sa, ny = -side * sa + py * ca;
                dyn[k] = (float) (ox + px + (ns - side) * rxv);
                dyn[k + 1] = (float) (oy + ny + t * m.w * 0.5);
                dyn[k + 2] = (float) (oz + pz + (ns - side) * rzv);
            }
        }
        for (int j = 0; j < g.players; j++) {
            n = gliderMesh(g, j, n, cx, cy, cz);
            if (j == g.cur && !g.outside()) continue;
            n = ensureDyn(n, per * 8);
            n = playerMesh(g, j, n, cx, cy, cz);
        }
        for (int i = 0; i < g.drops.size(); i++) {
            n = ensureDyn(n, per);
            n = dropMesh(g, g.drops.get(i), n, cx, cy, cz);
        }
        n = bobberMesh(g, n, cx, cy, cz);
        n = boltMesh(g, n, cx, cy, cz);
        for (int i = 0; i < g.arrows.size(); i++) {
            n = ensureDyn(n, per);
            Arrow a = g.arrows.get(i);
            float lt = lightAt(g, a.x, a.y, a.z);
            if (a.kind == 3) { // lanca: cabo comprido e ponta clara
                n = ensureDyn(n, per * 2);
                n = Mesher.box(dyn, n, a.x - cx, a.y - cy, a.z - cz, a.yaw, -0.035f, -0.035f, -0.6f, 0.035f, 0.035f, 0.7f, Tex.LOG_SIDE, Tex.LOG_SIDE, 1f, lt);
                int tip = a.color == 0 ? Tex.C_WHITE : Tex.DIAMOND_BLOCK;
                n = Mesher.box(dyn, n, a.x - cx, a.y - cy, a.z - cz, a.yaw, -0.06f, -0.06f, -0.95f, 0.06f, 0.06f, -0.6f, tip, tip, 1f, lt);
                continue;
            }
            if (a.kind == 4) {
                n = Mesher.box(dyn, n, a.x - cx, a.y - cy, a.z - cz, 0, -0.07f, -0.25f, -0.07f, 0.07f, 0.25f, 0.07f, Tex.C_RED, Tex.C_RED, 1.6f, 15);
                continue;
            }
            if (a.kind == 6) { // bola de fogo
                n = ensureDyn(n, per * 2);
                n = Mesher.box(dyn, n, a.x - cx, a.y - cy, a.z - cz, (float) clock * 5, -0.18f, -0.18f, -0.18f, 0.18f, 0.18f, 0.18f, Tex.LAVA, Tex.LAVA, 2.2f, 15 * 16);
                n = Mesher.box(dyn, n, a.x - cx, a.y - cy, a.z - cz, (float) clock * -7, -0.1f, -0.26f, -0.1f, 0.1f, 0.26f, 0.1f, Tex.C_YELLOW, Tex.C_YELLOW, 2.2f, 15 * 16);
                continue;
            }
            if (a.kind == 5) { // bola de areia da serpente
                n = Mesher.box(dyn, n, a.x - cx, a.y - cy, a.z - cz, (float) clock * 6, -0.2f, -0.2f, -0.2f, 0.2f, 0.2f, 0.2f, Tex.SAND, Tex.SAND, 1.1f, lt);
                continue;
            }
            if (a.kind > 0) {
                n = Mesher.particle(dyn, n, a.x - cx, a.y - cy, a.z - cz, g.p.yaw, 0.28f, a.kind == 1 ? Tex.I_SNOWBALL : Tex.I_EGG, 0, 0, true, 1f, lt);
                continue;
            }
            n = Mesher.box(dyn, n, a.x - cx, a.y - cy, a.z - cz, a.yaw, -0.03f, -0.03f, -0.4f, 0.03f, 0.03f, 0.4f,
                    Tex.LOG_SIDE, Tex.C_WHITE, 1f, lt);
        }
        n = extras40(g, n, cx, cy, cz);
        {
            for (int i = 0; i < g.particles.size(); i++) {
                Game.Particle q = g.particles.get(i);
                if (q.kind == 4) { // fogos aparecem ate nos graficos leves
                    n = ensureDyn(n, 8 * Mesher.FLOATS);
                    n = Mesher.particle(dyn, n, q.x - cx, q.y - cy, q.z - cz, g.p.yaw, q.size * Math.min(1, q.life * 2), q.tile, q.su, q.sv, false, 1.7f, 15);
                    continue;
                }
                if (!fancy) continue;
                n = ensureDyn(n, 8 * Mesher.FLOATS);
                float lt = lightAt(g, q.x, q.y, q.z);
                n = Mesher.particle(dyn, n, q.x - cx, q.y - cy, q.z - cz, g.p.yaw, q.size, q.tile, q.su, q.sv, q.smoke || q.kind > 0,
                        q.kind == 2 ? 1.2f + 0.8f * (float) Math.sin(q.phase * 4) : q.smoke ? 0.9f : 0.85f, q.kind == 2 ? 15 : lt);
            }
        }
        if (g.hasHit && g.breakProgress > 0) {
            n = ensureDyn(n, per);
            int st = Math.min(3, (int) (g.breakProgress * 4));
            float e = 0.003f;
            n = Mesher.box(dyn, n, g.hit.x - cx + 0.5, g.hit.y - cy, g.hit.z - cz + 0.5, 0, -0.5f - e, -e, -0.5f - e,
                    0.5f + e, 1 + e, 0.5f + e, Tex.BREAK0 + st, Tex.BREAK0 + st, 0.6f, 15 * 16);
        }
        // contorno do bloco mirado
        int lineStart = n;
        if (g.pasting && g.pasteAt != null && !photo) {
            int[] a = g.pasteAt;
            n = frame(n, (float) (a[0] - cx), (float) (a[1] - cy), (float) (a[2] - cz), (float) (a[0] + g.clipX - cx),
                    (float) (a[1] + g.clipY - cy), (float) (a[2] + g.clipZ - cz), Tex.C_GREEN);
        }
        if (g.creative && !photo) n = selection(g, n, cx, cy, cz);
        if (g.hasHit && !photo) {
            n = ensureDyn(n, 24 * 4 * Mesher.FLOATS);
            n = outline(g, n, cx, cy, cz);
        }
        n = fishingLines(g, n, cx, cy, cz);
        if (n > 0) {
            gl.uniform3f(uOffset, 0, 0, 0);
            gl.bindBuffer(GL.ARRAY_BUFFER, dynVbo);
            gl.bufferData(GL.ARRAY_BUFFER, floats(dyn, n), n * 4, GL.STREAM_DRAW);
            int mobQuads = lineStart / (Mesher.FLOATS * 4);
            if (mobQuads > 0) {
                bindVertexArrays(0);
                gl.drawElements(GL.TRIANGLES, mobQuads * 6, GL.UNSIGNED_SHORT, 0);
            }
            int lineVerts = (n - lineStart) / Mesher.FLOATS;
            if (lineVerts > 0) {
                bindVertexArrays(0);
                gl.drawArrays(GL.LINES, lineStart / Mesher.FLOATS, lineVerts);
            }
        }

        // agua (transparente) e nuvens por ultimo
        gl.enable(GL.BLEND);
        gl.blendFunc(GL.SRC_ALPHA, GL.ONE_MINUS_SRC_ALPHA);
        gl.depthMask(false);
        gl.disable(GL.CULL_FACE);
        drawBlobs(g, cx, cy, cz);
        if (fancy && !under && !g.inAbyss()) {
            gl.uniform2f(uCloud, 0f, 0f);
            drawClouds(g, far, cx, cy, cz);
            gl.uniform2f(uCloud, (float) ((g.time * 0.8) % 100000.0), cloudK);
        }
        gl.uniform1f(uAlpha, fancy ? 0.62f : 0.72f);
        gl.uniform1f(uWave, fancy ? 1f : 0f);
        if (fancy && !under && !abyss) {
            double th = sunAngle(g);
            boolean moon = Math.sin(th) < -0.05;
            double sgn = moon ? -1 : 1, sl = Math.sqrt(1 + 0.22 * 0.22);
            float k = (moon ? 0.35f : 0.9f) * (1f - g.rainLevel);
            gl.uniform3f(uSunDir, (float) (Math.cos(th) * sgn / sl), (float) (Math.sin(th) * sgn / sl), (float) (0.22 * sgn / sl));
            if (moon) gl.uniform3f(uSunCol, 0.7f * k, 0.8f * k, k);
            else gl.uniform3f(uSunCol, k, k * (0.95f - 0.5f * glow), k * (0.8f - 0.72f * glow));
            gl.uniform1f(uRefl, 1f);
        }
        for (int i = 0; i < onGpu.size(); i++) {
            Chunk c = onGpu.get(i);
            if (c.wquads == 0) continue;
            float ox = (float) (c.cx * 16 - cx), oz = (float) (c.cz * 16 - cz);
            float mx = ox + 8, mz = oz + 8;
            if (mx * mx + mz * mz > maxD * maxD) continue;
            if (!steep && mx * fx + mz * fz < -24) continue;
            gl.uniform3f(uOffset, ox, (float) -cy, oz);
            drawQuads(c.wvbo, c.wquads);
        }
        gl.uniform1f(uWave, 0f);
        gl.uniform1f(uRefl, 0f);
        if (g.rainLevel > 0.02f && !under && !g.inAbyss()) {
            int rn = rainMesh(g, 0, cx, cy, cz);
            if (rn > 0) {
                gl.uniform1f(uAlpha, 0.55f);
                gl.uniform3f(uOffset, 0, 0, 0);
                gl.bindBuffer(GL.ARRAY_BUFFER, dynVbo);
                gl.bufferData(GL.ARRAY_BUFFER, floats(dyn, rn), rn * 4, GL.STREAM_DRAW);
                bindVertexArrays(0);
                gl.drawElements(GL.TRIANGLES, rn / (Mesher.FLOATS * 4) * 6, GL.UNSIGNED_SHORT, 0);
            }
        }
        gl.depthMask(true);
        gl.disable(GL.BLEND);
        if (!g.outside() && !g.playerDead(g.cur) && !photo && g.p.downT <= 0) drawHand(g, far);
    }

    private final float[] handM = new float[16], handVP = new float[16];
    private float handBob;

    /** Braco e item na mao (primeira pessoa), desenhados por cima do mundo. */
    private void drawHand(Game g, float far) {
        float speed = (float) Math.sqrt(g.p.vx * g.p.vx + g.p.vz * g.p.vz);
        if (g.p.onGround && speed > 0.5f && bobOn) handBob += speed * 0.016f;
        float bobX = (float) Math.sin(handBob * 2.2f) * 0.025f, bobY = -Math.abs((float) Math.cos(handBob * 2.2f)) * 0.02f;
        float sw = g.swingT < 0.3f ? (float) Math.sin(g.swingT / 0.3f * Math.PI) : 0f;
        float lt = lightAt(g, g.p.x, g.eyeY(), g.p.z);
        int held = g.selectedItem();
        int sb = Skins.base(g.cur), shirt = sb + Skins.TORSO_S, hand = sb + Skins.SKINP;
        // posicao da mao no espaco da camera (x direita, y cima, z para tras)
        float hx = 0.5f + bobX - sw * 0.1f, hy = -0.34f + bobY + sw * 0.04f, hz = -0.82f - sw * 0.1f;
        if (g.eatTime > 0) {
            // comendo: a mao leva a comida ate a boca e balanca a cada mordida
            float up = Math.min(1f, g.eatTime / 0.18f);
            float chew = (float) Math.abs(Math.sin(g.eatTime * Math.PI / 0.27f)) * 0.035f;
            hx -= 0.32f * up;
            hy += 0.17f * up - chew;
            hz += 0.18f * up;
        }
        boolean guard = g.blocking && (held == Items.SHIELD || g.offhandGuard());
        if (guard) held = Items.SHIELD; // escudo da mao esquerda aparece levantado
        if (guard) {
            // defendendo: escudo levantado na frente do corpo
            hx -= 0.36f;
            hy -= 0.02f;
            hz += 0.06f;
        }
        int n = 0;
        n = ensureDyn(n, 8 * 6 * 4 * Mesher.FLOATS);
        float yaw = 0.25f + sw * 0.35f;
        // manga e mao
        if (looks[g.cur].top != 1) shirt = hand; // manga curta: so o braco aparece
        int chestT = Skins.armorTile(g.inv.id[Inventory.ARMOR0 + 1]);
        if (chestT >= 0) shirt = chestT; // peitoral vestido aparece na manga
        n = Mesher.box(dyn, n, hx, hy, hz, yaw, -0.07f, -0.3f, -0.07f, 0.07f, -0.06f, 0.07f, shirt, shirt, 1f, lt);
        n = Mesher.box(dyn, n, hx, hy, hz, yaw, -0.065f, -0.06f, -0.065f, 0.065f, 0.06f, 0.065f, hand, hand, 1f, lt);
        if (held > 0) {
            if (Items.isBlock(held) && Blocks.SHAPE[held] == Blocks.S_CUBE) {
                float s = 0.075f;
                n = Mesher.box(dyn, n, hx - 0.02f, hy + 0.06f, hz - 0.06f, yaw + 0.6f, -s, 0, -s, s, 2 * s, s,
                        Blocks.SIDE[held], Blocks.FRONT[held] >= 0 ? Blocks.FRONT[held] : Blocks.SIDE[held], 1f, lt);
            } else {
                // item com espessura: camadas do icone empilhadas (efeito 3D)
                float a = guard ? 0f : yaw - 0.9f, nxs = (float) Math.sin(a) * 0.006f, nzs = (float) Math.cos(a) * 0.006f;
                float isz = guard ? 0.36f : 0.3f;
                float glint = g.inv.ench(g.selected) > 0 ? 1f + 0.35f * (float) Math.sin(g.time * 5) : 1f;
                for (int k = 0; k < 6; k++) {
                    float sh = (k == 0 || k == 5 ? 1f : 0.72f) * glint;
                    n = Mesher.particle(dyn, n, hx - 0.02f + nxs * (k - 2.5f), hy + 0.15f + (guard ? 0.08f : 0f), hz - 0.04f + nzs * (k - 2.5f), a, isz,
                            Items.icon(held), 0, 0, true, sh, lt);
                }
            }
        }
        Mat4.rotX(handM, -0.08f - sw * 0.3f);
        Mat4.mul(handVP, proj, handM);
        gl.clear(GL.DEPTH_BUFFER_BIT);
        gl.disable(GL.CULL_FACE);
        gl.uniformMatrix4fv(uVP, handVP);
        gl.uniform3f(uOffset, 0, 0, 0);
        gl.uniform1f(uFogStart, 1e6f);
        gl.uniform1f(uFogEnd, 2e6f);
        gl.uniform1f(uAlpha, 1f);
        gl.bindBuffer(GL.ARRAY_BUFFER, dynVbo);
        gl.bufferData(GL.ARRAY_BUFFER, floats(dyn, n), n * 4, GL.STREAM_DRAW);
        bindVertexArrays(0);
        gl.drawElements(GL.TRIANGLES, n / (Mesher.FLOATS * 4) * 6, GL.UNSIGNED_SHORT, 0);
        gl.uniformMatrix4fv(uVP, vp);
        gl.uniform1f(uFogStart, curFogS);
        gl.uniform1f(uFogEnd, curFogE);
        gl.enable(GL.CULL_FACE);
    }

    // ---------------------------------------------------------------- ceu
    private float[] starDir;
    private final float[] pts = new float[12];

    /** Angulo do sol: nasce perto de t=0.97, se poe em t=0.65 (mesmo relogio de daylight). */
    private static double sunAngle(Game g) {
        double t = ((g.time % Game.DAY_LENGTH) / Game.DAY_LENGTH + 0.03) % 1.0;
        if (g.parkour) t = 0.25;
        return t < 0.68 ? Math.PI * t / 0.68 : Math.PI + Math.PI * (t - 0.68) / 0.32;
    }

    /** Quadrado no ceu na direcao (dx,dy,dz) (unitaria), a distancia d, com lado s. */
    private int skyQuad(int n, float dx, float dy, float dz, float d, float s, int tile, float sh) {
        // base perpendicular a direcao
        float ax = 0, ay = 0, az = 1;
        if (Math.abs(dz) > 0.9f) { ax = 1; az = 0; }
        float ux = dy * az - dz * ay, uy = dz * ax - dx * az, uz = dx * ay - dy * ax;
        float ul = (float) Math.sqrt(ux * ux + uy * uy + uz * uz);
        ux /= ul; uy /= ul; uz /= ul;
        float vx = uy * dz - uz * dy, vy = uz * dx - ux * dz, vz = ux * dy - uy * dx;
        float h = s / 2, cxx = dx * d, cyy = dy * d, czz = dz * d;
        float[] sg = {-1, -1, -1, 1, 1, 1, 1, -1};
        for (int k = 0; k < 4; k++) {
            pts[k * 3] = cxx + (ux * sg[k * 2] + vx * sg[k * 2 + 1]) * h;
            pts[k * 3 + 1] = cyy + (uy * sg[k * 2] + vy * sg[k * 2 + 1]) * h;
            pts[k * 3 + 2] = czz + (uz * sg[k * 2] + vz * sg[k * 2 + 1]) * h;
        }
        float tu = (tile % Tex.PER_ROW) * Tex.INV, tv = (tile / Tex.PER_ROW) * Tex.INV, e = Mesher.EPS;
        return Mesher.quadPts(dyn, n, pts, tu + e, tv + e, tu + 1 * Tex.INV - e, tv + 1 * Tex.INV - e, sh, 15 * 16);
    }

    /** 4.3: ceu em degrade e clarao suave em volta do sol. */
    public static boolean softSky = true;
    private static final int DOME = 20, HALO = 12, SEG = 16;

    /** Faixa do ceu entre os angulos a0 e a1 (radianos) em volta da direcao (x,y,z). */
    private int skyRing(int n, float x, float y, float z, float a0, float a1, float d, int tile) {
        float ax = Math.abs(y) > 0.9f ? 1 : 0, ay = ax == 0 ? 1 : 0;
        float ux = -z * ay, uy = z * ax, uz = x * ay - y * ax, ul = (float) Math.sqrt(ux * ux + uy * uy + uz * uz);
        ux /= ul; uy /= ul; uz /= ul;
        float vx = y * uz - z * uy, vy = z * ux - x * uz, vz = x * uy - y * ux;
        float c0 = (float) Math.cos(a0) * d, s0 = (float) Math.sin(a0) * d, c1 = (float) Math.cos(a1) * d, s1 = (float) Math.sin(a1) * d;
        float tu = (tile % Tex.PER_ROW + 0.5f) * Tex.INV, tv = (tile / Tex.PER_ROW + 0.5f) * Tex.INV;
        for (int i = 0; i < SEG; i++) {
            for (int k = 0; k < 4; k++) {
                double t = (i + (k == 1 || k == 2 ? 1 : 0)) * 2 * Math.PI / SEG;
                float c = k < 2 ? c0 : c1, s = k < 2 ? s0 : s1, p = (float) Math.cos(t) * s, q = (float) Math.sin(t) * s;
                pts[k * 3] = x * c + ux * p + vx * q;
                pts[k * 3 + 1] = y * c + uy * p + vy * q;
                pts[k * 3 + 2] = z * c + uz * p + vz * q;
            }
            n = Mesher.quadPts(dyn, n, pts, tu, tv, tu, tv, 2f, 15 * 16);
        }
        return n;
    }

    private void drawSky(Game g, float day, float far, double cx, double cy, double cz) {
        double th = sunAngle(g);
        float sx = (float) Math.cos(th), sy = (float) Math.sin(th), sz = 0.22f;
        float sl = (float) Math.sqrt(sx * sx + sy * sy + sz * sz);
        sx /= sl; sy /= sl; sz /= sl;
        float d = far * 0.8f;
        int n = 0;
        boolean soft = softSky && fancy;
        if (soft) {
            n = ensureDyn(n, (DOME + HALO) * SEG * 4 * Mesher.FLOATS);
            // do alto (azul forte) ate perto do horizonte, onde o ceu fica da cor da neblina
            for (int i = 0; i < DOME; i++) n = skyRing(n, 0, 1, 0, i * 1.36f / DOME, (i + 1) * 1.36f / DOME, d, Tex.SKY_DEEP);
            for (int i = 0; i < HALO; i++) n = skyRing(n, sx, sy, sz, i * 0.75f / HALO, (i + 1) * 0.75f / HALO, d, Tex.SKY_WARM);
        }
        int softEnd = n;
        // estrelas: cobrem a esfera toda, porque giram com o ceu
        float starA = Math.max(0f, Math.min(1f, (0.62f - day) / 0.3f));
        int starsEnd = softEnd;
        if (starA > 0.01f) {
            if (starDir == null) {
                java.util.Random r = new java.util.Random(99);
                starDir = new float[520 * 3];
                for (int i = 0; i < 520; i++) {
                    float x, y, z, l;
                    do { x = r.nextFloat() * 2 - 1; y = r.nextFloat() * 2 - 1; z = r.nextFloat() * 2 - 1; l = x * x + y * y + z * z; }
                    while (l > 1 || l < 0.05f);
                    l = (float) Math.sqrt(l);
                    starDir[i * 3] = x / l; starDir[i * 3 + 1] = y / l; starDir[i * 3 + 2] = z / l;
                }
            }
            float c = (float) Math.cos(th * 0.5), s = (float) Math.sin(th * 0.5);
            n = ensureDyn(n, 520 * 4 * Mesher.FLOATS);
            for (int i = 0; i < 520; i++) {
                float x = starDir[i * 3], y = starDir[i * 3 + 1], z = starDir[i * 3 + 2];
                float rx = x * c - y * s, ry = x * s + y * c;
                if (ry < -0.05f) continue;
                n = skyQuad(n, rx, ry, z, d, d * (i % 7 == 0 ? 0.011f : 0.007f), Tex.WHITE, 2f);
            }
            // 3.3: estrela cadente de vez em quando (a cada ~6 s, metade das vezes)
            float every = g.starNight() ? 1.3f : 6f;
            int slot = (int) Math.floor(clock / every);
            float ph = (clock - slot * every) / 0.9f;
            float hs = cloudHash(slot, 77);
            if (fancy && starA > 0.3f && hs < (every < 2 ? 0.9f : 0.5f) && ph < 1f) {
                float a0 = cloudHash(slot, 3) * 6.283f, el = 0.45f + cloudHash(slot, 5) * 0.35f;
                float bx = (float) Math.cos(a0), bz = (float) Math.sin(a0);
                n = ensureDyn(n, 8 * 4 * Mesher.FLOATS);
                for (int k = 0; k < 8; k++) {
                    float tpos = ph - k * 0.035f;
                    if (tpos < 0) break;
                    float yy = el - tpos * 0.35f, xx = bx + (-bz) * tpos * 0.6f, zz = bz + bx * tpos * 0.6f;
                    float l = (float) Math.sqrt(xx * xx + yy * yy + zz * zz);
                    n = skyQuad(n, xx / l, yy / l, zz / l, d, d * 0.009f * (1f - k / 9f), Tex.WHITE, 2f);
                }
            }
            starsEnd = n;
        }
        n = ensureDyn(n, 8 * Mesher.FLOATS);
        if (sy > -0.25f) n = skyQuad(n, sx, sy, sz, d, d * 0.16f * (1f + 0.5f * glow), Tex.SUN, 2f);
        if (-sy > -0.25f) n = skyQuad(n, -sx, -sy, -sz, d, d * 0.12f, Tex.MOON_PH + ((g.day() - 1) % 8 + 8) % 8, 2f);
        // 3.6: aurora nos biomas frios: cortinas ondulando, mais fortes na base
        int skyEnd = n;
        float aur = fancy ? starA * snowK : 0f;
        if (aur > 0.03f) {
            n = ensureDyn(n, 2 * 4 * 36 * 4 * Mesher.FLOATS);
            for (int c = 0; c < 2; c++)
                for (int l = 0; l < 4; l++)
                    for (int k = 0; k < 36; k++) {
                        for (int e = 0; e < 2; e++) {
                            float a = -2.7f + c * 0.5f + (k + e) * 0.06f;
                            float wv = (float) Math.sin(a * 5 + clock * 0.35f + c * 2) * 0.05f + (float) Math.sin(a * 11 - clock * 0.5f) * 0.025f;
                            float y0 = 0.38f + c * 0.22f + wv, y1 = y0 + 0.08f + l * 0.1f * (1 + 0.4f * (float) Math.sin(a * 9 + clock * 0.7f));
                            float x = (float) Math.cos(a) * d, z = (float) Math.sin(a) * d;
                            int lo = e == 0 ? 0 : 9, hi = e == 0 ? 3 : 6;
                            pts[lo] = x; pts[lo + 1] = y0 * d; pts[lo + 2] = z;
                            pts[hi] = x; pts[hi + 1] = y1 * d; pts[hi + 2] = z;
                        }
                        int tile = l == 3 ? Tex.AURORA_V : Tex.AURORA_G;
                        float tu = (tile % Tex.PER_ROW) * Tex.INV, tv = (tile / Tex.PER_ROW) * Tex.INV, eps = Mesher.EPS * 8;
                        n = Mesher.quadPts(dyn, n, pts, tu + eps, tv + eps, tu + Tex.INV - eps, tv + Tex.INV - eps, 2f, 15 * 16);
                    }
        }
        // 4.6: arco-iris do lado oposto ao sol, depois da chuva
        int bowStart = n;
        float bow = Math.min(1f, g.rainbowT / 12f) * (1f - g.rainLevel) * Math.max(0f, Math.min(1f, (day - 0.45f) * 3));
        if (bow > 0.02f) {
            n = ensureDyn(n, 7 * 28 * 4 * Mesher.FLOATS);
            float side = sx > 0 ? -1 : 1;
            for (int b = 0; b < 7; b++) {
                float r0 = 0.72f - b * 0.019f, r1 = r0 - 0.019f, tu = (Tex.SKY_BAND + b) % Tex.PER_ROW, tv = (Tex.SKY_BAND + b) / Tex.PER_ROW;
                tu = (tu + 0.5f) * Tex.INV; tv = (tv + 0.5f) * Tex.INV;
                for (int k = 0; k < 28; k++) {
                    for (int q = 0; q < 4; q++) {
                        double a = Math.PI * (k + (q == 1 || q == 2 ? 1 : 0)) / 28;
                        float r = q < 2 ? r0 : r1;
                        pts[q * 3] = side * d * 0.72f;
                        pts[q * 3 + 1] = ((float) Math.sin(a) * r - 0.06f) * d;
                        pts[q * 3 + 2] = (float) Math.cos(a) * r * d - 0.16f * d;
                    }
                    n = Mesher.quadPts(dyn, n, pts, tu, tv, tu, tv, 2f, 15 * 16);
                }
            }
        }
        if (n == 0) return;
        gl.disable(GL.DEPTH_TEST);
        gl.disable(GL.CULL_FACE);
        gl.depthMask(false);
        gl.enable(GL.BLEND);
        gl.blendFunc(GL.SRC_ALPHA, GL.ONE_MINUS_SRC_ALPHA);
        gl.uniform1f(uFogStart, 1e6f);
        gl.uniform1f(uFogEnd, 2e6f);
        gl.uniform3f(uOffset, 0, 0, 0);
        gl.bindBuffer(GL.ARRAY_BUFFER, dynVbo);
        gl.bufferData(GL.ARRAY_BUFFER, floats(dyn, n), n * 4, GL.STREAM_DRAW);
        bindVertexArrays(0);
        if (soft) {
            float clear = (1f - 0.7f * g.rainLevel) * Math.max(0f, (day - 0.25f) / 0.75f);
            for (int i = 0; i < DOME; i++) {
                float k = 1f - i / (float) DOME;
                gl.uniform1f(uAlpha, 0.62f * clear * k);
                if (clear > 0.02f) gl.drawElements(GL.TRIANGLES, SEG * 6, GL.UNSIGNED_SHORT, i * SEG * 6 * 2);
            }
            float sunK = (0.16f + 0.6f * glow) * (1f - g.rainLevel) * Math.max(0f, Math.min(1f, (sy + 0.22f) * 4));
            for (int i = 0; i < HALO; i++) {
                float k = 1f - i / (float) HALO;
                gl.uniform1f(uAlpha, sunK * k * k);
                if (sunK > 0.02f) gl.drawElements(GL.TRIANGLES, SEG * 6, GL.UNSIGNED_SHORT, (DOME + i) * SEG * 6 * 2);
            }
        }
        int base = softEnd / (Mesher.FLOATS * 4), starQuads = starsEnd / (Mesher.FLOATS * 4) - base, all = skyEnd / (Mesher.FLOATS * 4), aurQuads = (bowStart - skyEnd) / (Mesher.FLOATS * 4), bowBase = bowStart / (Mesher.FLOATS * 4);
        if (starQuads > 0) {
            gl.uniform1f(uAlpha, starA * 0.9f);
            gl.drawElements(GL.TRIANGLES, starQuads * 6, GL.UNSIGNED_SHORT, base * 6 * 2);
        }
        if (aurQuads > 0) {
            gl.uniform1f(uAlpha, 0.13f * aur);
            gl.drawElements(GL.TRIANGLES, aurQuads * 6, GL.UNSIGNED_SHORT, all * 6 * 2);
        }
        if (n > bowStart) {
            gl.uniform1f(uAlpha, 0.42f * bow);
            gl.drawElements(GL.TRIANGLES, (n / (Mesher.FLOATS * 4) - bowBase) * 6, GL.UNSIGNED_SHORT, bowBase * 6 * 2);
        }
        if (all > base + starQuads) {
            gl.uniform1f(uAlpha, 1f);
            gl.drawElements(GL.TRIANGLES, (all - base - starQuads) * 6, GL.UNSIGNED_SHORT, (base + starQuads) * 6 * 2);
        }
        gl.uniform1f(uAlpha, 1f);
        gl.uniform1f(uFogStart, curFogS);
        gl.uniform1f(uFogEnd, curFogE);
        gl.disable(GL.BLEND);
        gl.depthMask(true);
        gl.enable(GL.DEPTH_TEST);
        gl.enable(GL.CULL_FACE);
    }

    private static final int CLOUD_Y = 84, CLOUD_CELL = 8;

    private static float cloudHash(int x, int z) {
        int h = x * 374761393 + z * 668265263;
        h = (h ^ (h >>> 13)) * 1274126177;
        return ((h ^ (h >>> 16)) & 0xFFFF) / 65535f;
    }

    /** Nuvem na celula (i,j)? Ruido suave em grupos de 4 celulas, para formar nuvens grandes. */
    private static boolean cloudAt(int i, int j) {
        int gi = (i >> 2), gj = (j >> 2);
        float fx = (i - gi * 4) / 4f, fz = (j - gj * 4) / 4f;
        float a = cloudHash(gi, gj), b = cloudHash(gi + 1, gj), c = cloudHash(gi, gj + 1), d = cloudHash(gi + 1, gj + 1);
        float v = (a + (b - a) * fx) * (1 - fz) + (c + (d - c) * fx) * fz;
        return v + cloudHash(i, j) * 0.18f > 0.66f;
    }

    private void drawClouds(Game g, float far, double cx, double cy, double cz) {
        double drift = (g.time * 0.8) % 100000.0;
        int r = (int) (far / CLOUD_CELL) + 1;
        double wx0 = cx + drift;
        int ci = (int) Math.floor(wx0 / CLOUD_CELL), cj = (int) Math.floor(cz / CLOUD_CELL);
        float y0 = (float) (CLOUD_Y - cy), y1 = y0 + 3;
        float tu = (Tex.WHITE % Tex.PER_ROW) * Tex.INV + 0.01f, tv = (Tex.WHITE / Tex.PER_ROW) * Tex.INV + 0.01f;
        int n = 0;
        for (int j = cj - r; j <= cj + r; j++)
            for (int i = ci - r; i <= ci + r; i++) {
                if (!cloudAt(i, j)) continue;
                float x0 = (float) (i * CLOUD_CELL - drift - cx), z0 = (float) (j * CLOUD_CELL - cz);
                float x1 = x0 + CLOUD_CELL, z1 = z0 + CLOUD_CELL;
                if ((x0 + 4) * (x0 + 4) + (z0 + 4) * (z0 + 4) > far * far) continue;
                n = ensureDyn(n, 6 * 4 * Mesher.FLOATS);
                // baixo e cima
                n = cq(n, x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1, tu, tv, 0.78f);
                n = cq(n, x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0, tu, tv, 1f);
                // laterais so na borda da nuvem
                if (!cloudAt(i - 1, j)) n = cq(n, x0, y0, z0, x0, y1, z0, x0, y1, z1, x0, y0, z1, tu, tv, 0.88f);
                if (!cloudAt(i + 1, j)) n = cq(n, x1, y0, z0, x1, y1, z0, x1, y1, z1, x1, y0, z1, tu, tv, 0.88f);
                if (!cloudAt(i, j - 1)) n = cq(n, x0, y0, z0, x0, y1, z0, x1, y1, z0, x1, y0, z0, tu, tv, 0.84f);
                if (!cloudAt(i, j + 1)) n = cq(n, x0, y0, z1, x0, y1, z1, x1, y1, z1, x1, y0, z1, tu, tv, 0.84f);
            }
        if (n == 0) return;
        gl.uniform3f(uOffset, 0, 0, 0);
        gl.uniform1f(uAlpha, 0.82f);
        gl.bindBuffer(GL.ARRAY_BUFFER, dynVbo);
        gl.bufferData(GL.ARRAY_BUFFER, floats(dyn, n), n * 4, GL.STREAM_DRAW);
        int q = n / (Mesher.FLOATS * 4);
        for (int s = 0; s < q; s += MAX_QUADS) {
            bindVertexArrays(s * 4 * STRIDE);
            gl.drawElements(GL.TRIANGLES, Math.min(MAX_QUADS, q - s) * 6, GL.UNSIGNED_SHORT, 0);
        }
    }

    private int cq(int n, float ax, float ay, float az, float bx, float by, float bz, float cx, float cy, float cz,
                   float dx, float dy, float dz, float tu, float tv, float sh) {
        pts[0] = ax; pts[1] = ay; pts[2] = az; pts[3] = bx; pts[4] = by; pts[5] = bz;
        pts[6] = cx; pts[7] = cy; pts[8] = cz; pts[9] = dx; pts[10] = dy; pts[11] = dz;
        return Mesher.quadPts(dyn, n, pts, tu, tv, tu + 0.002f, tv + 0.002f, sh, 15 * 16);
    }

    private int ensureDyn(int n, int more) {
        if (n + more > dyn.length) {
            float[] nd = new float[(n + more) * 2];
            System.arraycopy(dyn, 0, nd, 0, n);
            dyn = nd;
        }
        return n;
    }

    private static float lightAt(Game g, double x, double y, double z) {
        return g.world.light((int) Math.floor(x), (int) Math.floor(y), (int) Math.floor(z));
    }

    private int dropMesh(Game g, Drop d, int n, double cx, double cy, double cz) {
        float lt = lightAt(g, d.x, d.y + 0.2, d.z);
        // flutua acima do chao, subindo e descendo devagar
        double bob = 0.28 + Math.sin(d.age * 2.2) * 0.09;
        double ox = d.x - cx, oy = d.y - cy + bob, oz = d.z - cz;
        int it = d.item;
        // pilha: mostra 2 ou 3 copias levemente deslocadas, como um montinho
        int copies = d.count >= 16 ? 3 : d.count > 1 ? 2 : 1;
        for (int c = 0; c < copies; c++) {
            double sx = c * 0.07 * Math.cos(d.spin + c), sz = c * 0.07 * Math.sin(d.spin + c), sy = c * 0.05;
            if (Items.isBlock(it) && Blocks.SHAPE[it] == Blocks.S_CUBE) {
                float s = 0.14f;
                n = Mesher.box(dyn, n, ox + sx, oy + sy, oz + sz, d.spin + c * 0.4f, -s, 0, -s, s, 2 * s, s, Blocks.SIDE[it],
                        Blocks.FRONT[it] >= 0 ? Blocks.FRONT[it] : Blocks.SIDE[it], 1f, lt);
            } else {
                // icone gira devagar em volta de si (dois lados)
                n = Mesher.sprite(dyn, n, ox + sx, oy + sy, oz + sz, d.spin + c * 0.4f, 0.38f, Items.icon(it), lt);
            }
        }
        return n;
    }

    private float ms = 1;
    private final float[] blobPts = new float[12];

    /** Sombra redonda no chao embaixo das criaturas e dos jogadores. */
    private void drawBlobs(Game g, double cx, double cy, double cz) {
        int n = 0;
        int total = g.mobs.size() + g.players;
        for (int i = 0; i < total; i++) {
            double x, y, z;
            float w;
            if (i < g.mobs.size()) {
                Mob m = g.mobs.get(i);
                if (m.type == Mob.BOAT || m.type == Mob.BALLOON || m.type == Mob.SUBMARINE || m.aquatic() || m.inWater) continue;
                x = m.x; y = m.y; z = m.z;
                w = m.w * (m.baby ? 0.7f : 1.1f) + 0.2f;
            } else {
                int j = i - g.mobs.size();
                if ((j == g.cur && !g.outside()) || g.playerDead(j)) continue;
                Entity e = g.playerEntity(j);
                x = e.x; y = e.y; z = e.z;
                w = 0.8f;
            }
            double dx = x - cx, dz = z - cz;
            if (dx * dx + dz * dz > 40 * 40) continue;
            int bx = (int) Math.floor(x), bz = (int) Math.floor(z), by = (int) Math.floor(y + 0.01);
            int gy = -1;
            for (int k = 0; k < 5; k++) {
                int b = g.world.get(bx, by - k, bz);
                if (Blocks.SOLID[b] && Blocks.SHAPE[b] == Blocks.S_CUBE) {
                    gy = by - k + 1;
                    break;
                }
            }
            if (gy < 0) continue;
            float hgt = (float) (y - gy);
            float s = w * 0.5f * Math.max(0.4f, 1f - hgt * 0.2f);
            float px = (float) dx, py = (float) (gy - cy) + 0.015f, pz = (float) dz;
            blobPts[0] = px - s; blobPts[1] = py; blobPts[2] = pz - s;
            blobPts[3] = px - s; blobPts[4] = py; blobPts[5] = pz + s;
            blobPts[6] = px + s; blobPts[7] = py; blobPts[8] = pz + s;
            blobPts[9] = px + s; blobPts[10] = py; blobPts[11] = pz - s;
            n = ensureDyn(n, 4 * Mesher.FLOATS);
            int t = Tex.BLOB;
            float tu = (t % Tex.PER_ROW) * Tex.INV, tv = (t / Tex.PER_ROW) * Tex.INV, e = Mesher.EPS;
            n = Mesher.quadPts(dyn, n, blobPts, tu + e, tv + e, tu + Tex.INV - e, tv + Tex.INV - e, 1f, 15 * 16);
        }
        // pegadas na areia e na neve
        for (int i = 0; fancy && i < g.prints.size(); i++) {
            double[] q = g.prints.get(i);
            double dx = q[0] - cx, dz = q[2] - cz;
            if (dx * dx + dz * dz > 24 * 24 || !Blocks.SOLID[g.world.get((int) Math.floor(q[0]), (int) q[1] - 1, (int) Math.floor(q[2]))]) continue;
            float s = q[4] > 11 ? 0.24f * (float) (14 - q[4]) / 3f : 0.24f;
            float c = (float) Math.cos(q[3]) * s, sn = (float) Math.sin(q[3]) * s;
            float px = (float) dx, py = (float) (q[1] - cy) + 0.012f, pz = (float) dz;
            // cantos (-1,+1) (-1,-1) (+1,-1) (+1,+1) girados pela direcao do passo
            float[] lx = {-1, -1, 1, 1}, lz = {1, -1, -1, 1};
            for (int k = 0; k < 4; k++) {
                blobPts[k * 3] = px + lx[k] * c + lz[k] * sn;
                blobPts[k * 3 + 1] = py;
                blobPts[k * 3 + 2] = pz - lx[k] * sn + lz[k] * c;
            }
            n = ensureDyn(n, 4 * Mesher.FLOATS);
            int t = Tex.FOOTPRINT;
            float tu = (t % Tex.PER_ROW) * Tex.INV, tv = (t / Tex.PER_ROW) * Tex.INV, e = Mesher.EPS;
            n = Mesher.quadPts(dyn, n, blobPts, tu + e, tv + e, tu + Tex.INV - e, tv + Tex.INV - e, 1f, 15 * 16);
        }
        if (n == 0) return;
        gl.uniform1f(uAlpha, 0.32f);
        gl.uniform3f(uOffset, 0, 0, 0);
        gl.bindBuffer(GL.ARRAY_BUFFER, dynVbo);
        gl.bufferData(GL.ARRAY_BUFFER, floats(dyn, n), n * 4, GL.STREAM_DRAW);
        bindVertexArrays(0);
        gl.drawElements(GL.TRIANGLES, n / (Mesher.FLOATS * 4) * 6, GL.UNSIGNED_SHORT, 0);
    }

    /** Caixa de criatura com a escala atual (filhotes menores). */
    private int mbox(int n, double ox, double oy, double oz, float yaw, float x0, float y0, float z0,
                     float x1, float y1, float z1, int tile, int front, float bright, float lt) {
        return Mesher.box(dyn, n, ox, oy, oz, yaw, x0 * ms, y0 * ms, z0 * ms, x1 * ms, y1 * ms, z1 * ms, tile, front, bright, lt);
    }

    /** Garante um minimo de luz propria (formato ceu*16 + bloco). */
    private static float glowLt(float lt, int min) {
        float sky = (float) Math.floor(lt / 16f + 0.001f) * 16;
        return sky + Math.max(lt - sky, min);
    }

    /** Quatro pernas de bloco: meia-largura do corpo hw, grossura t, frente z0, tras z1, altura hgt. */
    private int legs4(int n, double ox, double oy, double oz, float y, float hw, float t, float z0, float z1, float hgt,
                      int tile, float leg, float light, float lt) {
        n = mbox(n, ox, oy, oz, y, -hw, 0f, z0 + leg, -hw + 2 * t, hgt, z0 + 2 * t + leg, tile, tile, light, lt);
        n = mbox(n, ox, oy, oz, y, hw - 2 * t, 0f, z0 - leg, hw, hgt, z0 + 2 * t - leg, tile, tile, light, lt);
        n = mbox(n, ox, oy, oz, y, -hw, 0f, z1 - 2 * t - leg, -hw + 2 * t, hgt, z1 - leg, tile, tile, light, lt);
        n = mbox(n, ox, oy, oz, y, hw - 2 * t, 0f, z1 - 2 * t + leg, hw, hgt, z1 + leg, tile, tile, light, lt);
        return n;
    }

    /** Camera de cada jogador no ultimo quadro (para os nomes dos bichos). */
    final float[][] viewVp = new float[2][16];
    final double[][] viewCam = new double[2][3];

    /** 4.1: medidas para vestir: meia largura, y0, y1, z0, z1 da cabeca; meia largura, topo, z0, z1 do corpo. */
    static float[] HEAD(int type) {
        switch (type) {
            case Mob.CAPY: return new float[]{.25f, .45f, .95f, -.9f, -.4f, .31f, .8f, -.42f, .5f};
            case Mob.CHICKEN: return new float[]{.13f, .56f, .94f, -.38f, -.17f, .25f, .66f, -.22f, .28f};
            case Mob.DOG: return new float[]{.2f, .46f, .86f, -.76f, -.38f, .19f, .72f, -.4f, .4f};
            case Mob.SHEEP: return new float[]{.22f, .72f, 1.16f, -.82f, -.42f, .34f, 1.02f, -.52f, .57f};
            case Mob.COW: return new float[]{.26f, .8f, 1.32f, -.98f, -.46f, .32f, 1.15f, -.5f, .55f};
            case Mob.PIG: return new float[]{.24f, .4f, .88f, -.88f, -.42f, .28f, .85f, -.45f, .45f};
            case Mob.HORSE: return new float[]{.17f, 1.48f, 1.86f, -1.22f, -.62f, .3f, 1.32f, -.62f, .62f};
            case Mob.CAT: return new float[]{.17f, .36f, .68f, -.66f, -.32f, .13f, .5f, -.36f, .36f};
            case Mob.FOX: return new float[]{.2f, .3f, .66f, -.64f, -.28f, .15f, .55f, -.32f, .36f};
            case Mob.RABBIT: return new float[]{.13f, .22f, .47f, -.4f, -.14f, .13f, .38f, -.2f, .22f};
            case Mob.GOAT: return new float[]{.2f, .85f, 1.25f, -.82f, -.42f, .26f, 1.05f, -.45f, .45f};
            case Mob.LLAMA: return new float[]{.19f, 1.58f, 1.96f, -1f, -.62f, .3f, 1.3f, -.52f, .52f};
            case Mob.PANDA: return new float[]{.3f, .55f, 1.05f, -1f, -.58f, .47f, 1.17f, -.6f, .6f};
            case Mob.POLAR: return new float[]{.3f, .65f, 1.15f, -1.15f, -.68f, .45f, 1.25f, -.7f, .75f};
            case Mob.PARROT: return new float[]{.12f, .55f, .8f, -.18f, .08f, .13f, .55f, -.13f, .15f};
            case Mob.CAMEL: return new float[]{.17f, 1.95f, 2.3f, -1.45f, -.95f, .4f, 2.05f, -.75f, .75f};
            case Mob.DONKEY: return new float[]{.15f, 1.22f, 1.56f, -1.05f, -.55f, .28f, 1.15f, -.55f, .55f};
            case Mob.GIRAFFE: return new float[]{.15f, 2.86f, 3.22f, -1.12f, -.56f, .34f, 1.95f, -.6f, .6f};
            case Mob.ELEPHANT: return new float[]{.45f, 1.35f, 2.2f, -1.3f, -.8f, .7f, 2f, -.85f, .85f};
        }
        return null;
    }

    /** Laco, chapeu, capa e coleira por cima do modelo. */
    private int dress(Game g, Mob m, int n, double cx, double cy, double cz) {
        float[] h = HEAD(m.type);
        if (h == null || m.outfit == 0 && m.collar == 0) return n;
        double ox = m.x - cx, oy = m.y - cy, oz = m.z - cz;
        float lt = lightAt(g, m.x, m.y + m.h * 0.6, m.z), y = m.yaw, w = h[0], top = h[2], zm = (h[3] + h[4]) / 2;
        ms = m.baby ? 0.55f : 1f;
        if (m.collar > 0 && m.type != Mob.DOG) {
            int t = Tex.WOOL0 + m.collar - 1;
            n = mbox(n, ox, oy, oz, y, -w - 0.015f, h[1] - 0.03f, h[4] - 0.05f, w + 0.015f, h[1] + 0.08f, h[4] + 0.03f, t, t, 1f, lt);
        }
        if (m.outfit == 1) {
            int r = Tex.WOOL0 + 1;
            n = mbox(n, ox, oy, oz, y, -0.19f, top, zm - 0.05f, -0.04f, top + 0.16f, zm + 0.05f, r, r, 1.15f, lt);
            n = mbox(n, ox, oy, oz, y, 0.04f, top, zm - 0.05f, 0.19f, top + 0.16f, zm + 0.05f, r, r, 1.15f, lt);
            n = mbox(n, ox, oy, oz, y, -0.05f, top + 0.03f, zm - 0.07f, 0.05f, top + 0.13f, zm + 0.07f, Tex.C_YELLOW, Tex.C_YELLOW, 1.1f, lt);
        } else if (m.outfit == 2) {
            float k = Math.max(0.13f, w * 0.8f);
            int b = Tex.WOOL0 + 7, r = Tex.WOOL0 + 1;
            n = mbox(n, ox, oy, oz, y, -k - 0.08f, top, zm - k - 0.08f, k + 0.08f, top + 0.04f, zm + k + 0.08f, b, b, 1.3f, lt);
            n = mbox(n, ox, oy, oz, y, -k + 0.02f, top + 0.04f, zm - k + 0.02f, k - 0.02f, top + 0.1f, zm + k - 0.02f, r, r, 1.1f, lt);
            n = mbox(n, ox, oy, oz, y, -k + 0.03f, top + 0.1f, zm - k + 0.03f, k - 0.03f, top + 0.1f + k * 1.3f, zm + k - 0.03f, b, b, 1.3f, lt);
        } else if (m.outfit == 3) {
            int r = Tex.WOOL0 + 1;
            float bw = h[5] + 0.03f, by = h[6], wave = (float) Math.sin(clock * 3 + m.walkAnim) * 0.03f;
            n = mbox(n, ox, oy, oz, y, -bw, by + 0.01f, h[7] + 0.05f, bw, by + 0.05f, h[8] + 0.05f, r, r, 1f, lt);
            n = mbox(n, ox, oy, oz, y, -bw, by * 0.45f, h[8] + 0.02f + wave, bw, by + 0.05f, h[8] + 0.06f + wave, r, r, 1f, lt);
            n = mbox(n, ox, oy, oz, y, -bw - 0.01f, by, h[7] + 0.02f, bw + 0.01f, by + 0.07f, h[7] + 0.1f, Tex.C_YELLOW, Tex.C_YELLOW, 1f, lt);
        }
        return n;
    }

    private int mobMesh(Game g, Mob m, int n, double cx, double cy, double cz) {
        double ox = m.x - cx, oy = m.y - cy, oz = m.z - cz;
        float lt = lightAt(g, m.x, m.y + m.h * 0.6, m.z);
        if (m.type == Mob.MAGMA) lt = Math.max(lt, 0.9f); // ele mesmo brilha
        float light = m.hurtTime > 0 ? 2f : 1f;
        float leg = (float) Math.sin(m.walkAnim) * 0.08f;
        ms = m.baby ? 0.55f : 1f;
        float y = m.yaw + (m.trickT > 0 && m.trick == 1 ? m.trickT / 1.2f * 12.566f : 0);
        switch (m.type) {
            case Mob.CAPY: {
                // corpo de bloco comprido e cabeca cubica grande, como nos jogos de blocos
                int fur = Tex.CAPY_FUR;
                n = mbox(n, ox, oy, oz, y, -0.31f, 0.3f, -0.42f, 0.31f, 0.8f, 0.5f, fur, fur, light, lt);
                n = mbox(n, ox, oy, oz, y, -0.25f, 0.45f, -0.9f, 0.25f, 0.95f, -0.4f, fur, Tex.CAPY_FACE, light, lt);
                n = mbox(n, ox, oy, oz, y, -0.25f, 0.95f, -0.5f, -0.13f, 1.05f, -0.42f, fur, fur, light, lt);
                n = mbox(n, ox, oy, oz, y, 0.13f, 0.95f, -0.5f, 0.25f, 1.05f, -0.42f, fur, fur, light, lt);
                n = mbox(n, ox, oy, oz, y, -0.31f, 0f, -0.42f + leg, -0.11f, 0.3f, -0.22f + leg, fur, fur, light, lt);
                n = mbox(n, ox, oy, oz, y, 0.11f, 0f, -0.42f - leg, 0.31f, 0.3f, -0.22f - leg, fur, fur, light, lt);
                n = mbox(n, ox, oy, oz, y, -0.31f, 0f, 0.3f - leg, -0.11f, 0.3f, 0.5f - leg, fur, fur, light, lt);
                n = mbox(n, ox, oy, oz, y, 0.11f, 0f, 0.3f + leg, 0.31f, 0.3f, 0.5f + leg, fur, fur, light, lt);
                break;
            }
            case Mob.CHICKEN: {
                int b = Tex.CHICKEN_BODY, yl = Tex.C_YELLOW;
                float flap = m.onGround ? 0 : (float) Math.abs(Math.sin(clock * 20)) * 0.12f;
                n = mbox(n, ox, oy, oz, y, -0.19f, 0.28f, -0.22f, 0.19f, 0.66f, 0.28f, b, b, light, lt);
                // cabeca alta e quadrada na frente do corpo
                n = mbox(n, ox, oy, oz, y, -0.13f, 0.56f, -0.38f, 0.13f, 0.94f, -0.17f, b, Tex.CHICKEN_FACE, light, lt);
                n = mbox(n, ox, oy, oz, y, -0.13f, 0.72f, -0.5f, 0.13f, 0.84f, -0.38f, yl, yl, light, lt);
                n = mbox(n, ox, oy, oz, y, -0.06f, 0.6f, -0.46f, 0.06f, 0.72f, -0.38f, Tex.C_RED, Tex.C_RED, light, lt);
                n = mbox(n, ox, oy, oz, y, -0.25f, 0.36f + flap, -0.16f, -0.19f, 0.62f + flap, 0.2f, b, b, light, lt);
                n = mbox(n, ox, oy, oz, y, 0.19f, 0.36f + flap, -0.16f, 0.25f, 0.62f + flap, 0.2f, b, b, light, lt);
                n = mbox(n, ox, oy, oz, y, -0.12f, 0f, -0.03f + leg, -0.05f, 0.28f, 0.04f + leg, yl, yl, light, lt);
                n = mbox(n, ox, oy, oz, y, 0.05f, 0f, -0.03f - leg, 0.12f, 0.28f, 0.04f - leg, yl, yl, light, lt);
                break;
            }
            case Mob.ARCHER: {
                // Esqueleto arqueiro: ossos brancos finos, costelas abertas, olhos ambar e cachecol
                int b = Tex.BONE, f = Tex.RIBS;
                n = mbox(n, ox, oy, oz, y, -0.045f, 0.72f, -0.045f, 0.045f, 1.47f, 0.045f, b, b, light, lt); // coluna
                for (int k = 0; k < 4; k++) {
                    float yy = 0.98f + k * 0.115f, w = k == 0 ? 0.15f : 0.21f;
                    n = mbox(n, ox, oy, oz, y, -w, yy, -0.13f, w, yy + 0.055f, 0.1f, b, b, light, lt);
                }
                n = mbox(n, ox, oy, oz, y, -0.18f, 0.7f, -0.09f, 0.18f, 0.82f, 0.09f, b, b, light, lt);     // bacia
                n = mbox(n, ox, oy, oz, y, -0.3f, 1.4f, -0.06f, 0.3f, 1.48f, 0.06f, b, b, light, lt);       // ombros
                n = mbox(n, ox, oy, oz, y, -0.25f, 1.5f, -0.25f, 0.25f, 1.98f, 0.25f, b, Tex.SKULL, light, lt);
                n = mbox(n, ox, oy, oz, y, -0.15f, 1.7f, -0.258f, -0.07f, 1.77f, -0.252f, Tex.GLOW_ORANGE, Tex.GLOW_ORANGE, 2f, lt);
                n = mbox(n, ox, oy, oz, y, 0.07f, 1.7f, -0.258f, 0.15f, 1.77f, -0.252f, Tex.GLOW_ORANGE, Tex.GLOW_ORANGE, 2f, lt);
                n = mbox(n, ox, oy, oz, y, -0.2f, 1.44f, -0.17f, 0.2f, 1.54f, 0.17f, f, f, light, lt);      // cachecol
                n = mbox(n, ox, oy, oz, y, 0.08f, 1.1f, 0.14f, 0.18f, 1.48f, 0.18f, f, f, light, lt);
                for (int sd = -1; sd <= 1; sd += 2) {
                    float c = sd * 0.11f, st = sd < 0 ? leg : -leg;
                    n = mbox(n, ox, oy, oz, y, c - 0.045f, 0.05f, -0.045f + st, c + 0.045f, 0.72f, 0.045f + st, b, b, light, lt);
                    n = mbox(n, ox, oy, oz, y, c - 0.065f, 0.34f, -0.065f + st, c + 0.065f, 0.44f, 0.065f + st, b, b, light, lt); // joelho
                    n = mbox(n, ox, oy, oz, y, c - 0.07f, 0f, -0.16f + st, c + 0.07f, 0.06f, 0.06f + st, b, b, light, lt);
                    float ax = sd * 0.29f;
                    n = mbox(n, ox, oy, oz, y, ax - 0.045f, 1.27f, -0.62f, ax + 0.045f, 1.36f, 0f, b, b, light, lt);
                    n = mbox(n, ox, oy, oz, y, ax - 0.06f, 1.255f, -0.34f, ax + 0.06f, 1.375f, -0.24f, b, b, light, lt); // cotovelo
                }
                n = mbox(n, ox, oy, oz, y, -0.04f, 0.95f, -0.7f, 0.04f, 1.65f, -0.62f, Tex.LOG_SIDE, Tex.LOG_SIDE, light, lt);
                n = mbox(n, ox, oy, oz, y, -0.3f, 1.25f, -0.68f, -0.04f, 1.31f, -0.64f, b, b, light, lt);
                n = mbox(n, ox, oy, oz, y, 0.04f, 1.25f, -0.68f, 0.3f, 1.31f, -0.64f, b, b, light, lt);
                break;
            }
            case Mob.BOOMER: {
                int b = Tex.BOOMER_BODY, lg = Tex.BOOMER_LEG;
                float sw = 1 + m.fuse * 0.12f;
                if (m.fuse > 0 && ((int) (m.fuse * 8) & 1) == 0) light = 2f;
                // corpo alto e estreito, cabeca quadrada da mesma largura e 4 perninhas curtas
                n = mbox(n, ox, oy, oz, y, -0.25f * sw, 0.38f, -0.15f * sw, 0.25f * sw, 1.2f * sw, 0.15f * sw, b, b, light, lt);
                n = mbox(n, ox, oy, oz, y, -0.25f * sw, 1.2f * sw, -0.25f * sw, 0.25f * sw, 1.7f * sw, 0.25f * sw, b, Tex.BOOMER_FACE, light, lt);
                // tufo de folhas no alto da cabeca
                n = mbox(n, ox, oy, oz, y, -0.1f, 1.7f * sw, -0.06f, 0.1f, 1.76f * sw, 0.1f, Tex.LEAVES, Tex.LEAVES, light, lt);
                float lf = leg * 0.6f;
                n = mbox(n, ox, oy, oz, y, -0.25f, 0f, -0.4f + lf, -0.01f, 0.38f, -0.15f + lf, lg, lg, light, lt);
                n = mbox(n, ox, oy, oz, y, 0.01f, 0f, -0.4f - lf, 0.25f, 0.38f, -0.15f - lf, lg, lg, light, lt);
                n = mbox(n, ox, oy, oz, y, -0.25f, 0f, 0.15f - lf, -0.01f, 0.38f, 0.4f - lf, lg, lg, light, lt);
                n = mbox(n, ox, oy, oz, y, 0.01f, 0f, 0.15f + lf, 0.25f, 0.38f, 0.4f + lf, lg, lg, light, lt);
                break;
            }
            case Mob.DOG: {
                int f = Tex.DOG_FUR;
                float sit = m.sitting ? 0.2f : 0;
                float wag = (float) Math.sin(clock * (m.tamed ? 14 : 5)) * 0.12f;
                // corpo de bloco; sentado, a traseira abaixa
                n = mbox(n, ox, oy, oz, y, -0.19f, 0.34f - sit, -0.4f, 0.19f, 0.72f - sit * 0.4f, 0.4f, f, f, light, lt);
                // cabeca cubica do tamanho da altura do corpo, focinho e orelhas quadradas
                n = mbox(n, ox, oy, oz, y, -0.2f, 0.46f, -0.76f, 0.2f, 0.86f, -0.38f, f, Tex.DOG_FACE, light, lt);
                n = mbox(n, ox, oy, oz, y, -0.1f, 0.48f, -0.92f, 0.1f, 0.66f, -0.76f, f, f, light, lt);
                n = mbox(n, ox, oy, oz, y, -0.2f, 0.86f, -0.56f, -0.08f, 1.0f, -0.48f, f, f, light, lt);
                n = mbox(n, ox, oy, oz, y, 0.08f, 0.86f, -0.56f, 0.2f, 1.0f, -0.48f, f, f, light, lt);
                if (m.tamed) n = mbox(n, ox, oy, oz, y, -0.21f, 0.44f, -0.42f, 0.21f, 0.54f, -0.36f, m.collar > 0 ? Tex.WOOL0 + m.collar - 1 : Tex.C_RED,
                        m.collar > 0 ? Tex.WOOL0 + m.collar - 1 : Tex.C_RED, light, lt);
                n = mbox(n, ox, oy, oz, y, -0.06f + wag, 0.54f - sit, 0.38f, 0.06f + wag, 0.66f - sit, 0.72f, f, f, light, lt);
                if (m.trickT > 0 && m.trick == 2) {
                    // da a pata
                    float up = (float) Math.sin(clock * 9) * 0.05f;
                    n = mbox(n, ox, oy, oz, y, -0.19f, 0f, -0.38f, -0.06f, 0.36f, -0.25f, f, f, light, lt);
                    n = mbox(n, ox, oy, oz, y, 0.07f, 0.3f + up, -0.74f, 0.2f, 0.43f + up, -0.3f, f, f, light, lt);
                } else if (!m.sitting) {
                    n = mbox(n, ox, oy, oz, y, -0.19f, 0f, -0.38f + leg, -0.06f, 0.34f, -0.25f + leg, f, f, light, lt);
                    n = mbox(n, ox, oy, oz, y, 0.06f, 0f, -0.38f - leg, 0.19f, 0.34f, -0.25f - leg, f, f, light, lt);
                } else {
                    n = mbox(n, ox, oy, oz, y, -0.19f, 0f, -0.38f, -0.06f, 0.4f, -0.25f, f, f, light, lt);
                    n = mbox(n, ox, oy, oz, y, 0.06f, 0f, -0.38f, 0.19f, 0.4f, -0.25f, f, f, light, lt);
                }
                n = mbox(n, ox, oy, oz, y, -0.19f, 0f, 0.25f - leg, -0.06f, 0.34f - sit, 0.38f - leg, f, f, light, lt);
                n = mbox(n, ox, oy, oz, y, 0.06f, 0f, 0.25f + leg, 0.19f, 0.34f - sit, 0.38f + leg, f, f, light, lt);
                break;
            }
            case Mob.SHEEP: {
                int wool = m.sheared ? Tex.SHEEP_SKIN : Tex.WOOL0 + Math.max(0, Math.min(7, m.color));
                float pad = m.sheared ? 0 : 0.07f;
                n = mbox(n, ox, oy, oz, y, -0.27f - pad, 0.5f - pad, -0.45f - pad, 0.27f + pad, 0.95f + pad, 0.5f + pad, wool, wool, light, lt);
                // cabeca quadrada grande, com la no alto
                n = mbox(n, ox, oy, oz, y, -0.2f, 0.72f, -0.82f, 0.2f, 1.12f, -0.42f, Tex.SHEEP_SKIN, Tex.SHEEP_FACE, light, lt);
                if (!m.sheared)
                    n = mbox(n, ox, oy, oz, y, -0.22f, 1.04f, -0.74f, 0.22f, 1.16f, -0.42f, wool, wool, light, lt);
                int lg = Tex.SHEEP_SKIN;
                n = mbox(n, ox, oy, oz, y, -0.26f, 0f, -0.4f + leg, -0.08f, 0.5f, -0.22f + leg, lg, lg, light, lt);
                n = mbox(n, ox, oy, oz, y, 0.08f, 0f, -0.4f - leg, 0.26f, 0.5f, -0.22f - leg, lg, lg, light, lt);
                n = mbox(n, ox, oy, oz, y, -0.26f, 0f, 0.27f - leg, -0.08f, 0.5f, 0.45f - leg, lg, lg, light, lt);
                n = mbox(n, ox, oy, oz, y, 0.08f, 0f, 0.27f + leg, 0.26f, 0.5f, 0.45f + leg, lg, lg, light, lt);
                break;
            }
            case Mob.VILLAGER: {
                int b = Tex.VILLAGER_BODY;
                // tunica marrom para todos; a profissao aparece no avental da frente
                int[] aprons = {Tex.C_GREEN, Tex.C_BLACK, Tex.C_BLUE, Tex.WOOL0 + 2, Tex.WOOL0 + 6, Tex.WOOL0};
                int apron = aprons[Math.max(0, Math.min(aprons.length - 1, m.job))];
                int robe = Tex.VILLAGER_ROBE, pants = Tex.VILLAGER_PANTS;
                if (m.sleeping) {
                    // deitado, de barriga para cima
                    n = mbox(n, ox, oy, oz, y, -0.26f, 0.05f, -0.35f, 0.26f, 0.37f, 0.5f, robe, robe, light, lt);
                    n = mbox(n, ox, oy, oz, y, -0.18f, 0.37f, -0.2f, 0.18f, 0.385f, 0.3f, apron, apron, light, lt);
                    n = mbox(n, ox, oy, oz, y, -0.25f, 0.05f, -0.86f, 0.25f, 0.5f, -0.36f, Tex.VILLAGER_HEAD, Tex.VILLAGER_FACE, light, lt);
                    n = mbox(n, ox, oy, oz, y, -0.22f, 0.05f, 0.5f, 0.22f, 0.3f, 1.05f, b, b, light, lt);
                    break;
                }
                if (m.job == 3) {
                    n = mbox(n, ox, oy, oz, y, -0.36f, 1.96f, -0.36f, 0.36f, 2.02f, 0.36f, Tex.C_YELLOW, Tex.C_YELLOW, light, lt);
                    n = mbox(n, ox, oy, oz, y, -0.2f, 2.02f, -0.2f, 0.2f, 2.14f, 0.2f, Tex.C_YELLOW, Tex.C_YELLOW, light, lt);
                } else if (m.job == 4) {
                    n = mbox(n, ox, oy, oz, y, -0.15f, 1.02f, -0.44f, 0.15f, 1.28f, -0.3f, Tex.C_RED, Tex.BOOKSHELF, light, lt);
                } else if (m.job == 5) {
                    n = mbox(n, ox, oy, oz, y, -0.28f, 1.38f, -0.18f, 0.28f, 1.5f, 0.18f, Tex.WOOL0 + 7, Tex.WOOL0 + 7, light, lt);
                }
                n = mbox(n, ox, oy, oz, y, -0.26f, 0.5f, -0.16f, 0.26f, 1.45f, 0.16f, robe, robe, light, lt);
                // avental com a cor da profissao
                n = mbox(n, ox, oy, oz, y, -0.18f, 0.52f, -0.175f, 0.18f, 0.98f, -0.16f, apron, apron, light, lt);
                n = mbox(n, ox, oy, oz, y, -0.25f, 1.45f, -0.25f, 0.25f, 1.98f, 0.25f, Tex.VILLAGER_HEAD, Tex.VILLAGER_FACE, light, lt);
                n = mbox(n, ox, oy, oz, y, -0.05f, 1.55f, -0.34f, 0.05f, 1.75f, -0.25f, Tex.VILLAGER_NOSE, Tex.VILLAGER_NOSE, light, lt);
                // bracos cruzados: ombros descendo para a frente, mangas juntas e as maos no meio
                n = mbox(n, ox, oy, oz, y, -0.36f, 1.08f, -0.2f, -0.26f, 1.44f, 0.04f, robe, robe, light, lt);
                n = mbox(n, ox, oy, oz, y, 0.26f, 1.08f, -0.2f, 0.36f, 1.44f, 0.04f, robe, robe, light, lt);
                n = mbox(n, ox, oy, oz, y, -0.36f, 0.98f, -0.36f, 0.36f, 1.18f, -0.16f, robe, robe, light, lt);
                n = mbox(n, ox, oy, oz, y, -0.12f, 1.0f, -0.38f, 0.12f, 1.16f, -0.35f, b, b, light, lt);
                n = mbox(n, ox, oy, oz, y, -0.18f, 0f, -0.08f + leg, -0.04f, 0.5f, 0.08f + leg, pants, pants, light, lt);
                n = mbox(n, ox, oy, oz, y, 0.04f, 0f, -0.08f - leg, 0.18f, 0.5f, 0.08f - leg, pants, pants, light, lt);
                break;
            }
            case Mob.MINECART: {
                int w = Tex.CART_SIDE, k = Tex.BLACK_NOSE;
                n = mbox(n, ox, oy, oz, y, -0.45f, 0.12f, -0.6f, 0.45f, 0.2f, 0.6f, w, w, light, lt);
                n = mbox(n, ox, oy, oz, y, -0.5f, 0.12f, -0.62f, -0.42f, 0.62f, 0.62f, w, w, light, lt);
                n = mbox(n, ox, oy, oz, y, 0.42f, 0.12f, -0.62f, 0.5f, 0.62f, 0.62f, w, w, light, lt);
                n = mbox(n, ox, oy, oz, y, -0.42f, 0.12f, -0.62f, 0.42f, 0.62f, -0.54f, w, w, light, lt);
                n = mbox(n, ox, oy, oz, y, -0.42f, 0.12f, 0.54f, 0.42f, 0.62f, 0.62f, w, w, light, lt);
                for (int q = 0; q < 4; q++) {
                    float wx = q < 2 ? -0.5f : 0.4f, wz = (q & 1) == 0 ? -0.42f : 0.28f;
                    n = mbox(n, ox, oy, oz, y, wx, 0f, wz, wx + 0.1f, 0.16f, wz + 0.14f, k, k, light, lt);
                }
                break;
            }
            case Mob.SUBMARINE: {
                int h = Tex.SUB_HULL, w = Tex.SUB_PORT, k = Tex.C_BLACK, a = Tex.C_YELLOW;
                // casco baixo; a cupula e so uma armacao, para o piloto enxergar
                n = mbox(n, ox, oy, oz, y, -0.62f, 0f, -1.1f, 0.62f, 0.12f, 1.05f, h, h, light, lt);
                n = mbox(n, ox, oy, oz, y, -0.75f, 0.1f, -1.05f, -0.6f, 0.72f, 1.0f, w, h, light, lt);
                n = mbox(n, ox, oy, oz, y, 0.6f, 0.1f, -1.05f, 0.75f, 0.72f, 1.0f, w, h, light, lt);
                n = mbox(n, ox, oy, oz, y, -0.6f, 0.1f, -1.3f, 0.6f, 0.62f, -0.95f, h, h, light, lt);
                n = mbox(n, ox, oy, oz, y, -0.6f, 0.1f, 0.95f, 0.6f, 0.72f, 1.35f, h, h, light, lt);
                n = mbox(n, ox, oy, oz, y, -0.2f, 0.25f, 1.35f, 0.2f, 0.55f, 1.55f, k, k, light, lt);
                float q = (float) Math.sin(m.walking ? clock * 16 : 0.7f) * 0.38f;
                n = mbox(n, ox, oy, oz, y, -0.06f - Math.abs(q), 0.34f, 1.55f, 0.06f + Math.abs(q), 0.46f, 1.61f, a, a, light, lt);
                n = mbox(n, ox, oy, oz, y, -0.06f, 0.02f + Math.abs(q) * 0.8f, 1.55f, 0.06f, 0.78f - Math.abs(q) * 0.8f, 1.61f, a, a, light, lt);
                n = mbox(n, ox, oy, oz, y, -0.05f, 0.72f, 0.95f, 0.05f, 1.15f, 1.3f, h, h, light, lt);
                for (int i = 0; i < 2; i++) {
                    float sx = i == 0 ? -0.72f : 0.66f;
                    n = mbox(n, ox, oy, oz, y, sx, 0.72f, 0.9f, sx + 0.06f, 1.75f, 0.96f, a, a, light, lt);
                    n = mbox(n, ox, oy, oz, y, sx, 1.7f, -0.75f, sx + 0.06f, 1.76f, 0.96f, a, a, light, lt);
                    n = mbox(n, ox, oy, oz, y, sx, 0.72f, -0.8f, sx + 0.06f, 1.76f, -0.74f, a, a, light, lt);
                    n = mbox(n, ox, oy, oz, y, i == 0 ? -0.5f : 0.3f, 0.3f, -1.36f, i == 0 ? -0.3f : 0.5f, 0.5f, -1.28f, a, a, 2f, 15 * 16);
                }
                n = mbox(n, ox, oy, oz, y, -0.66f, 1.7f, 0.9f, 0.66f, 1.76f, 0.96f, a, a, light, lt);
                break;
            }
            case Mob.SKYLING: {
                // nuvenzinha de orelhas compridas que balanca no ar
                int b = Tex.SKYL_BODY, f = Tex.SKYL_FACE;
                float bob = (float) Math.sin(clock * 2.2f + m.homeX) * 0.05f, w = (float) Math.sin(clock * 5 + m.homeZ) * 0.06f;
                n = mbox(n, ox, oy, oz, y, -0.3f, 0.12f + bob, -0.3f, 0.3f, 0.6f + bob, 0.28f, b, f, Math.max(light, 1.15f), lt);
                n = mbox(n, ox, oy, oz, y, -0.42f, 0.2f + bob, -0.16f, 0.42f, 0.45f + bob, 0.2f, b, b, light, lt);
                n = mbox(n, ox, oy, oz, y, -0.2f, 0.04f + bob, -0.2f, 0.2f, 0.14f + bob, 0.24f, b, b, light, lt);
                n = mbox(n, ox, oy, oz, y, -0.12f, 0.24f + bob, 0.28f, 0.12f, 0.46f + bob, 0.46f, b, b, light, lt);
                n = mbox(n, ox, oy, oz, y, -0.26f - w, 0.58f + bob, -0.06f, -0.14f - w, 0.95f + bob, 0.06f, b, b, light, lt);
                n = mbox(n, ox, oy, oz, y, 0.14f + w, 0.58f + bob, -0.06f, 0.26f + w, 0.95f + bob, 0.06f, b, b, light, lt);
                break;
            }
            case Mob.MAGMA: {
                // rocha quente: quando esfria fica cinza e curvado (e a hora de bater)
                boolean cool = m.rise > 0;
                int k = cool ? Tex.MAGMA_COOL : Tex.MAGMA_SKIN, f = cool ? Tex.MAGMA_COOL : Tex.MAGMA_FACE;
                float low = cool ? -0.45f : 0, up = m.phase == 1 ? 1.2f : 0, fw = m.phase == 2 ? 0.7f : 0, sw = leg * 1.8f;
                float gl = cool ? light : Math.max(light, 1.35f + (float) Math.sin(clock * 4) * 0.2f), q = cool ? lt : 15 * 16;
                n = mbox(n, ox, oy, oz, y, -0.75f, 0f, -0.35f + sw, -0.15f, 1.1f + low, 0.35f + sw, k, k, gl, q);
                n = mbox(n, ox, oy, oz, y, 0.15f, 0f, -0.35f - sw, 0.75f, 1.1f + low, 0.35f - sw, k, k, gl, q);
                n = mbox(n, ox, oy, oz, y, -1.0f, 1.05f + low, -0.6f, 1.0f, 2.5f + low, 0.6f, k, k, gl, q);
                n = mbox(n, ox, oy, oz, y, -0.5f, 2.3f + low, -0.75f, 0.5f, 3.1f + low, 0.1f, k, f, gl, q);
                n = mbox(n, ox, oy, oz, y, -1.5f, 0.5f + up + low, -0.35f - fw, -1.0f, 2.3f + up + low, 0.35f - fw, k, k, gl, q);
                n = mbox(n, ox, oy, oz, y, 1.0f, 0.5f + up + low, -0.35f - fw, 1.5f, 2.3f + up + low, 0.35f - fw, k, k, gl, q);
                for (int i = 0; i < 3; i++) n = mbox(n, ox, oy, oz, y, -0.6f + i * 0.45f, 2.5f + low, 0.15f, -0.3f + i * 0.45f, 2.75f + (i == 1 ? 0.25f : 0) + low, 0.5f, k, k, gl, q);
                break;
            }
            case Mob.BALLOON: {
                int w = Tex.WICKER, r = Tex.C_RED, a = Tex.C_YELLOW, k = Tex.ROPE;
                n = mbox(n, ox, oy, oz, y, -0.7f, 0f, -0.7f, 0.7f, 0.1f, 0.7f, w, w, light, lt);
                n = mbox(n, ox, oy, oz, y, -0.75f, 0f, -0.75f, -0.66f, 0.75f, 0.75f, w, w, light, lt);
                n = mbox(n, ox, oy, oz, y, 0.66f, 0f, -0.75f, 0.75f, 0.75f, 0.75f, w, w, light, lt);
                n = mbox(n, ox, oy, oz, y, -0.66f, 0f, -0.75f, 0.66f, 0.75f, -0.66f, w, w, light, lt);
                n = mbox(n, ox, oy, oz, y, -0.66f, 0f, 0.66f, 0.66f, 0.75f, 0.75f, w, w, light, lt);
                for (int q = 0; q < 4; q++) {
                    float wx = q < 2 ? -0.7f : 0.66f, wz = (q & 1) == 0 ? -0.7f : 0.66f;
                    n = mbox(n, ox, oy, oz, y, wx, 0.75f, wz, wx + 0.05f, 3.1f, wz + 0.05f, k, k, light, lt);
                }
                float b = (float) Math.sin(clock * 1.3f) * 0.03f;
                n = mbox(n, ox, oy, oz, y, -0.9f, 3.0f + b, -0.9f, 0.9f, 3.5f + b, 0.9f, a, a, light, lt);
                n = mbox(n, ox, oy, oz, y, -1.4f, 3.5f + b, -1.4f, 1.4f, 4.2f + b, 1.4f, r, r, light, lt);
                n = mbox(n, ox, oy, oz, y, -1.6f, 4.2f + b, -1.6f, 1.6f, 5.0f + b, 1.6f, a, a, light, lt);
                n = mbox(n, ox, oy, oz, y, -1.4f, 5.0f + b, -1.4f, 1.4f, 5.7f + b, 1.4f, r, r, light, lt);
                n = mbox(n, ox, oy, oz, y, -0.8f, 5.7f + b, -0.8f, 0.8f, 6.0f + b, 0.8f, a, a, light, lt);
                if (m.fuse > 0) n = mbox(n, ox, oy, oz, y, -0.18f, 2.6f, -0.18f, 0.18f, 3.0f + (float) Math.sin(clock * 30) * 0.08f, 0.18f, Tex.C_YELLOW, Tex.C_YELLOW, 2.5f, lt);
                break;
            }
            case Mob.CAR: {
                int r = Tex.C_RED, k = Tex.C_BLACK, w = Tex.WHEEL, s = Tex.C_WHITE, a = Tex.C_YELLOW, st = Tex.C_WHITE;
                n = mbox(n, ox, oy, oz, y, -0.55f, 0.18f, -0.95f, 0.55f, 0.32f, 0.95f, r, r, light, lt);
                n = mbox(n, ox, oy, oz, y, -0.55f, 0.32f, -0.95f, 0.55f, 0.62f, -0.35f, r, r, light, lt);
                n = mbox(n, ox, oy, oz, y, -0.55f, 0.32f, 0.72f, 0.55f, 0.7f, 0.95f, r, r, light, lt);
                n = mbox(n, ox, oy, oz, y, -0.55f, 0.32f, -0.35f, -0.45f, 0.55f, 0.72f, r, r, light, lt);
                n = mbox(n, ox, oy, oz, y, 0.45f, 0.32f, -0.35f, 0.55f, 0.55f, 0.72f, r, r, light, lt);
                n = mbox(n, ox, oy, oz, y, -0.4f, 0.32f, 0.02f, 0.4f, 0.38f, 0.7f, k, k, light, lt);
                n = mbox(n, ox, oy, oz, y, -0.16f, 0.62f, -0.4f, 0.16f, 0.84f, -0.35f, k, k, light, lt);
                n = mbox(n, ox, oy, oz, y, -0.45f, 0.4f, -0.98f, -0.25f, 0.55f, -0.94f, a, a, 1.8f, lt);
                n = mbox(n, ox, oy, oz, y, 0.25f, 0.4f, -0.98f, 0.45f, 0.55f, -0.94f, a, a, 1.8f, lt);
                n = mbox(n, ox, oy, oz, y, -0.5f, 0.2f, -1.02f, 0.5f, 0.32f, -0.94f, st, st, light, lt);
                for (int q = 0; q < 4; q++) {
                    float wx = q < 2 ? -0.68f : 0.52f, wz = (q & 1) == 0 ? -0.75f : 0.4f;
                    n = mbox(n, ox, oy, oz, y, wx, 0f, wz, wx + 0.16f, 0.36f, wz + 0.36f, w, w, light, lt);
                }
                break;
            }
            case Mob.BOAT: {
                int w = Tex.PLANKS;
                n = mbox(n, ox, oy, oz, y, -0.55f, 0f, -0.75f, 0.55f, 0.12f, 0.75f, w, w, light, lt);
                n = mbox(n, ox, oy, oz, y, -0.62f, 0.05f, -0.8f, -0.5f, 0.45f, 0.8f, w, w, light, lt);
                n = mbox(n, ox, oy, oz, y, 0.5f, 0.05f, -0.8f, 0.62f, 0.45f, 0.8f, w, w, light, lt);
                n = mbox(n, ox, oy, oz, y, -0.5f, 0.05f, -0.86f, 0.5f, 0.45f, -0.74f, w, w, light, lt);
                n = mbox(n, ox, oy, oz, y, -0.5f, 0.05f, 0.74f, 0.5f, 0.45f, 0.86f, w, w, light, lt);
                break;
            }
            case Mob.BOSS: {
                ms = 1.85f;
                int b = Tex.BOSS_BODY, gb = Tex.GOLD_BLOCK;
                float arm = (float) Math.sin(clock * 3) * 0.1f + (m.attackCd > 0.9f ? -0.3f : 0);
                n = mbox(n, ox, oy, oz, y, -0.34f, 0.75f, -0.2f, 0.34f, 1.5f, 0.2f, b, b, light, lt);
                n = mbox(n, ox, oy, oz, y, -0.3f, 1.5f, -0.3f, 0.3f, 2.05f, 0.3f, b, Tex.BOSS_FACE, 2f, lt);
                // coroa
                n = mbox(n, ox, oy, oz, y, -0.3f, 2.05f, -0.3f, 0.3f, 2.14f, 0.3f, gb, gb, 1.6f, lt);
                n = mbox(n, ox, oy, oz, y, -0.3f, 2.14f, -0.3f, -0.2f, 2.3f, -0.2f, gb, gb, 1.6f, lt);
                n = mbox(n, ox, oy, oz, y, 0.2f, 2.14f, -0.3f, 0.3f, 2.3f, -0.2f, gb, gb, 1.6f, lt);
                n = mbox(n, ox, oy, oz, y, -0.05f, 2.14f, -0.3f, 0.05f, 2.34f, -0.2f, gb, gb, 1.6f, lt);
                n = mbox(n, ox, oy, oz, y, -0.3f, 0f, -0.12f + leg, -0.05f, 0.75f, 0.12f + leg, b, b, light, lt);
                n = mbox(n, ox, oy, oz, y, 0.05f, 0f, -0.12f - leg, 0.3f, 0.75f, 0.12f - leg, b, b, light, lt);
                n = mbox(n, ox, oy, oz, y, -0.52f, 0.7f, -0.14f + arm, -0.34f, 1.45f, 0.14f + arm, b, b, light, lt);
                n = mbox(n, ox, oy, oz, y, 0.34f, 0.7f, -0.14f + arm, 0.52f, 1.45f, 0.14f + arm, b, b, light, lt);
                break;
            }
            case Mob.COLOSSUS: {
                // pedra clara: anda pesado, ergue os bracos antes da pancada e descansa curvado
                int k = Tex.COLOSSUS, cr = Tex.WIND_CRYSTAL;
                boolean rest = m.phase == 2;
                float up = m.phase == 1 ? 1.1f : 0, low = rest ? -0.25f : 0, sw = leg * 1.6f;
                float glow = 1.3f + (float) Math.sin(clock * 5) * 0.4f;
                n = mbox(n, ox, oy, oz, y, -0.85f, 1.2f + low, -0.5f, 0.85f, 2.85f + low, 0.5f, k, k, light, lt);
                n = mbox(n, ox, oy, oz, y, -0.45f, 2.85f + low, -0.55f, 0.45f, 3.65f + low, 0.3f, k, rest ? Tex.COLOSSUS_REST : Tex.COLOSSUS_FACE, light, lt);
                n = mbox(n, ox, oy, oz, y, -0.7f, 0f, -0.3f + sw, -0.12f, 1.25f + low, 0.3f + sw, k, k, light, lt);
                n = mbox(n, ox, oy, oz, y, 0.12f, 0f, -0.3f - sw, 0.7f, 1.25f + low, 0.3f - sw, k, k, light, lt);
                n = mbox(n, ox, oy, oz, y, -1.35f, 0.7f + up + low, -0.35f - up * 0.4f, -0.85f, 2.7f + up * 0.8f + low, 0.3f - up * 0.4f, k, k, light, lt);
                n = mbox(n, ox, oy, oz, y, 0.85f, 0.7f + up + low, -0.35f - up * 0.4f, 1.35f, 2.7f + up * 0.8f + low, 0.3f - up * 0.4f, k, k, light, lt);
                // o cristal das costas e o ponto fraco
                n = mbox(n, ox, oy, oz, y, -0.35f, 1.7f + low, 0.5f, 0.35f, 2.5f + low, 0.72f, cr, cr, Math.max(light, glow), 15 * 16);
                n = mbox(n, ox, oy, oz, y, -0.18f, 1.9f + low, 0.7f, 0.18f, 2.75f + low, 0.88f, cr, cr, Math.max(light, glow), 15 * 16);
                break;
            }
            case Mob.SERPENT: {
                if (m.rise < 0.04f && m.deathAnim == 0) break;
                int k = Tex.SERP_SKIN, bl = Tex.SERP_BELLY;
                boolean open = m.phase == 3;
                float r = m.deathAnim > 0 ? 1 : m.rise, off = (r - 1) * 3.4f;
                for (int i = 0; i < 4; i++) {
                    float q = 0.6f - i * 0.05f, sx = (float) Math.sin(clock * 2.2 + i * 0.8) * 0.09f * i, y0 = i * 0.62f + off;
                    if (y0 + 0.66f < -0.4f) continue;
                    n = mbox(n, ox, oy, oz, y, -q + sx, y0, -q, q + sx, y0 + 0.66f, q, k, bl, light, lt);
                }
                float sx = (float) Math.sin(clock * 2.2 + 3.2) * 0.3f, hy = 2.4f + off;
                n = mbox(n, ox, oy, oz, y, -0.55f + sx, hy, -1.15f, 0.55f + sx, hy + 0.8f, 0.4f, k, open ? Tex.SERP_OPEN : Tex.SERP_FACE, light, lt);
                if (open) n = mbox(n, ox, oy, oz, y, -0.45f + sx, hy - 0.28f, -1.05f, 0.45f + sx, hy - 0.05f, 0.1f, bl, bl, light, lt);
                // crista
                for (int i = 0; i < 3; i++)
                    n = mbox(n, ox, oy, oz, y, -0.06f + sx, hy + 0.8f, -0.7f + i * 0.4f, 0.06f + sx, hy + 1.05f - i * 0.05f, -0.45f + i * 0.4f, Tex.WOOL0 + 5, Tex.WOOL0 + 5, light, lt);
                break;
            }
            case Mob.COW: {
                int h = Tex.COW_HIDE, hd = Tex.BLACK_NOSE;
                n = mbox(n, ox, oy, oz, y, -0.32f, 0.55f, -0.5f, 0.32f, 1.15f, 0.55f, h, h, light, lt);
                // cabeca cubica grande, chifres e ubere
                n = mbox(n, ox, oy, oz, y, -0.26f, 0.8f, -0.98f, 0.26f, 1.32f, -0.46f, hd, Tex.COW_FACE, light, lt);
                n = mbox(n, ox, oy, oz, y, -0.36f, 1.22f, -0.8f, -0.26f, 1.4f, -0.7f, Tex.HORN, Tex.HORN, light, lt);
                n = mbox(n, ox, oy, oz, y, 0.26f, 1.22f, -0.8f, 0.36f, 1.4f, -0.7f, Tex.HORN, Tex.HORN, light, lt);
                n = mbox(n, ox, oy, oz, y, -0.12f, 0.45f, 0.1f, 0.12f, 0.55f, 0.35f, Tex.PINK, Tex.PINK, light, lt);
                n = legs4(n, ox, oy, oz, y, 0.32f, 0.12f, -0.5f, 0.55f, 0.55f, h, leg, light, lt);
                break;
            }
            case Mob.PIG: {
                int sk = Tex.PIG_SKIN;
                n = mbox(n, ox, oy, oz, y, -0.28f, 0.35f, -0.45f, 0.28f, 0.85f, 0.45f, sk, sk, light, lt);
                n = mbox(n, ox, oy, oz, y, -0.24f, 0.4f, -0.88f, 0.24f, 0.88f, -0.42f, sk, Tex.PIG_FACE, light, lt);
                n = mbox(n, ox, oy, oz, y, -0.12f, 0.5f, -0.95f, 0.12f, 0.66f, -0.88f, Tex.PINK, Tex.PINK, light, lt);
                n = legs4(n, ox, oy, oz, y, 0.28f, 0.1f, -0.45f, 0.45f, 0.35f, sk, leg, light, lt);
                break;
            }
            case Mob.HORSE: {
                int h = Tex.HORSE_HIDE + Math.max(0, Math.min(2, m.color)), mane = Tex.HORSE_MANE;
                float bob = m.rider >= 0 && m.walking ? (float) Math.abs(Math.sin(m.walkAnim)) * 0.05f : 0;
                n = mbox(n, ox, oy, oz, y, -0.3f, 0.75f + bob, -0.62f, 0.3f, 1.32f + bob, 0.62f, h, h, light, lt);
                n = mbox(n, ox, oy, oz, y, -0.16f, 1.1f + bob, -0.82f, 0.16f, 1.78f + bob, -0.48f, h, h, light, lt);
                n = mbox(n, ox, oy, oz, y, -0.17f, 1.48f + bob, -1.22f, 0.17f, 1.86f + bob, -0.62f, h, Tex.HORSE_FACE, light, lt);
                n = mbox(n, ox, oy, oz, y, -0.15f, 1.86f + bob, -0.72f, -0.06f, 1.98f + bob, -0.64f, h, h, light, lt);
                n = mbox(n, ox, oy, oz, y, 0.06f, 1.86f + bob, -0.72f, 0.15f, 1.98f + bob, -0.64f, h, h, light, lt);
                n = mbox(n, ox, oy, oz, y, -0.06f, 1.3f + bob, -0.5f, 0.06f, 1.92f + bob, -0.36f, mane, mane, light, lt);
                float sw = (float) Math.sin(clock * 3 + m.x) * 0.05f;
                n = mbox(n, ox, oy, oz, y, -0.07f + sw, 0.7f + bob, 0.6f, 0.07f + sw, 1.28f + bob, 0.76f, mane, mane, light, lt);
                if (m.saddled) {
                    int sl = Tex.SADDLE_LEATHER;
                    n = mbox(n, ox, oy, oz, y, -0.32f, 1.28f + bob, -0.25f, 0.32f, 1.4f + bob, 0.25f, sl, sl, light, lt);
                    n = mbox(n, ox, oy, oz, y, -0.34f, 0.95f + bob, -0.04f, -0.3f, 1.3f + bob, 0.04f, sl, sl, light, lt);
                    n = mbox(n, ox, oy, oz, y, 0.3f, 0.95f + bob, -0.04f, 0.34f, 1.3f + bob, 0.04f, sl, sl, light, lt);
                }
                float lg = m.rider >= 0 ? leg * 2.2f : leg * 1.4f;
                n = legs4(n, ox, oy, oz, y, 0.3f, 0.09f, -0.62f, 0.62f, 0.75f, h, lg, light, lt);
                break;
            }
            case Mob.LLAMA: {
                int f = Tex.LLAMA_FUR;
                n = mbox(n, ox, oy, oz, y, -0.3f, 0.75f, -0.52f, 0.3f, 1.3f, 0.52f, f, f, light, lt);
                n = mbox(n, ox, oy, oz, y, -0.16f, 1.2f, -0.7f, 0.16f, 1.95f, -0.36f, f, f, light, lt);
                n = mbox(n, ox, oy, oz, y, -0.19f, 1.58f, -1.0f, 0.19f, 1.96f, -0.62f, f, Tex.LLAMA_FACE, light, lt);
                n = mbox(n, ox, oy, oz, y, -0.17f, 1.96f, -0.72f, -0.08f, 2.12f, -0.64f, f, f, light, lt);
                n = mbox(n, ox, oy, oz, y, 0.08f, 1.96f, -0.72f, 0.17f, 2.12f, -0.64f, f, f, light, lt);
                if (m.saddled) n = mbox(n, ox, oy, oz, y, -0.32f, 1.28f, -0.45f, 0.32f, 1.34f, 0.4f, Tex.C_RED, Tex.C_RED, light, lt);
                if (m.box != null) {
                    n = mbox(n, ox, oy, oz, y, -0.46f, 0.85f, -0.1f, -0.3f, 1.15f, 0.26f, Tex.CHEST_SIDE, Tex.CHEST_SIDE, light, lt);
                    n = mbox(n, ox, oy, oz, y, 0.3f, 0.85f, -0.1f, 0.46f, 1.15f, 0.26f, Tex.CHEST_SIDE, Tex.CHEST_SIDE, light, lt);
                }
                n = legs4(n, ox, oy, oz, y, 0.3f, 0.09f, -0.52f, 0.52f, 0.75f, f, leg * 1.2f, light, lt);
                break;
            }
            case Mob.CAT: {
                int f = Tex.CAT_FUR;
                float sit = m.sitting ? 0.12f : 0;
                n = mbox(n, ox, oy, oz, y, -0.13f, 0.25f - sit * 0.5f, -0.36f, 0.13f, 0.5f, 0.36f - sit, f, f, light, lt);
                n = mbox(n, ox, oy, oz, y, -0.17f, 0.36f, -0.66f, 0.17f, 0.68f, -0.32f, f, Tex.CAT_FACE, light, lt);
                n = mbox(n, ox, oy, oz, y, -0.16f, 0.68f, -0.5f, -0.07f, 0.78f, -0.42f, f, f, light, lt);
                n = mbox(n, ox, oy, oz, y, 0.07f, 0.68f, -0.5f, 0.16f, 0.78f, -0.42f, f, f, light, lt);
                if (m.tamed) n = mbox(n, ox, oy, oz, y, -0.18f, 0.34f, -0.36f, 0.18f, 0.4f, -0.3f, Tex.C_RED, Tex.C_RED, light, lt);
                float tw = (float) Math.sin(clock * 4 + m.x) * 0.06f;
                n = mbox(n, ox, oy, oz, y, -0.04f + tw, 0.32f - sit, 0.34f - sit, 0.04f + tw, 0.42f - sit, 0.8f - sit, f, f, light, lt);
                n = legs4(n, ox, oy, oz, y, 0.13f, 0.08f, -0.36f, 0.36f, m.sitting ? 0.2f : 0.25f, f, leg, light, lt);
                break;
            }
            case Mob.FOX: {
                int f = Tex.FOX_FUR;
                n = mbox(n, ox, oy, oz, y, -0.15f, 0.25f, -0.32f, 0.15f, 0.55f, 0.36f, f, f, light, lt);
                n = mbox(n, ox, oy, oz, y, -0.2f, 0.3f, -0.64f, 0.2f, 0.66f, -0.28f, f, Tex.FOX_FACE, light, lt);
                n = mbox(n, ox, oy, oz, y, -0.08f, 0.32f, -0.74f, 0.08f, 0.44f, -0.64f, Tex.C_WHITE, Tex.C_WHITE, light, lt);
                n = mbox(n, ox, oy, oz, y, -0.2f, 0.66f, -0.46f, -0.1f, 0.8f, -0.38f, f, f, light, lt);
                n = mbox(n, ox, oy, oz, y, 0.1f, 0.66f, -0.46f, 0.2f, 0.8f, -0.38f, f, f, light, lt);
                float tw = (float) Math.sin(clock * 3 + m.z) * 0.05f;
                n = mbox(n, ox, oy, oz, y, -0.1f + tw, 0.28f, 0.34f, 0.1f + tw, 0.5f, 0.86f, f, f, light, lt);
                n = mbox(n, ox, oy, oz, y, -0.1f + tw, 0.28f, 0.86f, 0.1f + tw, 0.5f, 0.96f, Tex.C_WHITE, Tex.C_WHITE, light, lt);
                n = legs4(n, ox, oy, oz, y, 0.15f, 0.08f, -0.32f, 0.36f, 0.25f, Tex.BLACK_NOSE, leg, light, lt);
                break;
            }
            case Mob.RABBIT: {
                int f = Tex.RABBIT_FUR;
                n = mbox(n, ox, oy, oz, y, -0.13f, 0.1f, -0.2f, 0.13f, 0.38f, 0.22f, f, f, light, lt);
                n = mbox(n, ox, oy, oz, y, -0.13f, 0.22f, -0.4f, 0.13f, 0.47f, -0.14f, f, Tex.RABBIT_FACE, light, lt);
                n = mbox(n, ox, oy, oz, y, -0.1f, 0.47f, -0.3f, -0.03f, 0.74f, -0.25f, f, f, light, lt);
                n = mbox(n, ox, oy, oz, y, 0.03f, 0.47f, -0.3f, 0.1f, 0.74f, -0.25f, f, f, light, lt);
                n = mbox(n, ox, oy, oz, y, -0.05f, 0.2f, 0.22f, 0.05f, 0.3f, 0.3f, Tex.C_WHITE, Tex.C_WHITE, light, lt);
                n = mbox(n, ox, oy, oz, y, -0.13f, 0f, 0.02f, -0.04f, 0.12f, 0.24f, f, f, light, lt);
                n = mbox(n, ox, oy, oz, y, 0.04f, 0f, 0.02f, 0.13f, 0.12f, 0.24f, f, f, light, lt);
                n = mbox(n, ox, oy, oz, y, -0.1f, 0f, -0.2f, -0.04f, 0.12f, -0.12f, f, f, light, lt);
                n = mbox(n, ox, oy, oz, y, 0.04f, 0f, -0.2f, 0.1f, 0.12f, -0.12f, f, f, light, lt);
                break;
            }
            case Mob.GOAT: {
                int f = Tex.GOAT_FUR;
                n = mbox(n, ox, oy, oz, y, -0.26f, 0.55f, -0.45f, 0.26f, 1.05f, 0.45f, f, f, light, lt);
                n = mbox(n, ox, oy, oz, y, -0.2f, 0.85f, -0.82f, 0.2f, 1.25f, -0.42f, f, Tex.GOAT_FACE, light, lt);
                n = mbox(n, ox, oy, oz, y, -0.15f, 1.25f, -0.6f, -0.08f, 1.52f, -0.52f, Tex.HORN, Tex.HORN, light, lt);
                n = mbox(n, ox, oy, oz, y, 0.08f, 1.25f, -0.6f, 0.15f, 1.52f, -0.52f, Tex.HORN, Tex.HORN, light, lt);
                n = mbox(n, ox, oy, oz, y, -0.06f, 0.7f, -0.82f, 0.06f, 0.85f, -0.72f, f, f, light, lt);
                n = legs4(n, ox, oy, oz, y, 0.26f, 0.08f, -0.45f, 0.45f, 0.55f, f, leg, light, lt);
                break;
            }
            case Mob.TURTLE: {
                int sk = Tex.TURTLE_SKIN, sh = Tex.TURTLE_SHELL;
                float fl = (float) Math.sin(m.walkAnim * 1.5f) * 0.06f;
                n = mbox(n, ox, oy, oz, y, -0.42f, 0.12f, -0.45f, 0.42f, 0.42f, 0.45f, sh, sh, light, lt);
                n = mbox(n, ox, oy, oz, y, -0.13f, 0.1f, -0.72f, 0.13f, 0.34f, -0.45f, sk, Tex.TURTLE_FACE, light, lt);
                n = mbox(n, ox, oy, oz, y, -0.62f, 0.08f, -0.35f + fl, -0.42f, 0.16f, -0.12f + fl, sk, sk, light, lt);
                n = mbox(n, ox, oy, oz, y, 0.42f, 0.08f, -0.35f - fl, 0.62f, 0.16f, -0.12f - fl, sk, sk, light, lt);
                n = mbox(n, ox, oy, oz, y, -0.55f, 0.06f, 0.18f - fl, -0.42f, 0.14f, 0.38f - fl, sk, sk, light, lt);
                n = mbox(n, ox, oy, oz, y, 0.42f, 0.06f, 0.18f + fl, 0.55f, 0.14f, 0.38f + fl, sk, sk, light, lt);
                break;
            }
            case Mob.BEE: {
                int b = Tex.BEE_BODY, wg = Tex.BEE_WING;
                float fl = (float) Math.sin(clock * 40) * 0.05f;
                n = mbox(n, ox, oy, oz, y, -0.16f, 0.12f, -0.24f, 0.16f, 0.44f, 0.26f, b, Tex.BEE_FACE, m.angry ? 1.5f : light, lt);
                n = mbox(n, ox, oy, oz, y, -0.03f, 0.24f, 0.26f, 0.03f, 0.3f, 0.34f, Tex.C_BLACK, Tex.C_BLACK, light, lt);
                n = mbox(n, ox, oy, oz, y, -0.36f, 0.44f + fl, -0.08f, -0.04f, 0.46f + fl, 0.16f, wg, wg, 1.4f, lt);
                n = mbox(n, ox, oy, oz, y, 0.04f, 0.44f - fl, -0.08f, 0.36f, 0.46f - fl, 0.16f, wg, wg, 1.4f, lt);
                n = mbox(n, ox, oy, oz, y, -0.09f, 0.44f, -0.26f, -0.06f, 0.58f, -0.23f, Tex.C_BLACK, Tex.C_BLACK, light, lt);
                n = mbox(n, ox, oy, oz, y, 0.06f, 0.44f, -0.26f, 0.09f, 0.58f, -0.23f, Tex.C_BLACK, Tex.C_BLACK, light, lt);
                break;
            }
            case Mob.FISH: {
                int f = m.color >= 3 ? Tex.REEF0 + Math.min(Tex.REEF_COLORS - 1, m.color - 3) : Tex.FISH_COD + Math.max(0, m.color);
                float tw = (float) Math.sin(clock * 10 + m.x) * 0.05f;
                if (m.color >= 3) lt = glowLt(lt, 10); // cores vivas mesmo no fundo
                n = mbox(n, ox, oy, oz, y, -0.07f, 0.06f, -0.26f, 0.07f, 0.3f, 0.2f, f, f, light, lt);
                n = mbox(n, ox, oy, oz, y, -0.02f + tw, 0.02f, 0.2f, 0.02f + tw, 0.34f, 0.34f, f, f, light, lt);
                n = mbox(n, ox, oy, oz, y, -0.02f, 0.3f, -0.1f, 0.02f, 0.38f, 0.1f, f, f, light, lt);
                n = mbox(n, ox, oy, oz, y, -0.075f, 0.18f, -0.22f, 0.075f, 0.23f, -0.18f, Tex.C_BLACK, Tex.C_BLACK, light, lt);
                break;
            }
            case Mob.BIGFISH: {
                int f = Tex.BIG0 + Math.max(0, Math.min(Tex.BIG_COLORS - 1, m.color)), k = Tex.C_BLACK;
                float tw = (float) Math.sin(clock * 5 + m.maxHealth) * 0.1f;
                lt = glowLt(lt, 9);
                n = mbox(n, ox, oy, oz, y, -0.17f, 0.1f, -0.6f, 0.17f, 0.66f, 0.35f, f, f, light, lt);
                n = mbox(n, ox, oy, oz, y, -0.13f, 0.18f, -0.78f, 0.13f, 0.5f, -0.6f, f, f, light, lt);
                n = mbox(n, ox, oy, oz, y, -0.1f + tw * 0.4f, 0.22f, 0.35f, 0.1f + tw * 0.4f, 0.54f, 0.62f, f, f, light, lt);
                n = mbox(n, ox, oy, oz, y, -0.03f + tw, 0.06f, 0.62f, 0.03f + tw, 0.72f, 0.88f, f, f, light, lt);
                n = mbox(n, ox, oy, oz, y, -0.03f, 0.66f, -0.3f, 0.03f, 0.84f, 0.25f, f, f, light, lt);
                for (int i = -1; i <= 1; i += 2) {
                    n = mbox(n, ox, oy, oz, y, i * 0.18f - 0.02f, 0.42f, -0.5f, i * 0.18f + 0.02f, 0.53f, -0.4f, k, k, light, lt);
                    n = mbox(n, ox, oy, oz, y, i < 0 ? -0.34f : 0.17f, 0.22f + tw * 0.5f, -0.25f, i < 0 ? -0.17f : 0.34f, 0.27f + tw * 0.5f, 0.02f, f, f, light, lt);
                }
                break;
            }
            case Mob.WHALE: {
                // cerca de 7 blocos: cabeca larga, corpo que afina e cauda deitada que sobe e desce
                int s = Tex.WHALE_BACK, v = Tex.WHALE_BELLY;
                float t = (float) Math.sin(clock * 1.3f) * 0.16f, e = (float) Math.sin(clock * 1.3f + 1) * 0.3f;
                lt = glowLt(lt, 13);
                n = mbox(n, ox, oy, oz, y, -1.05f, 0.55f, -2.9f, 1.05f, 1.8f, -0.9f, s, Tex.WHALE_FACE, light, lt);
                n = mbox(n, ox, oy, oz, y, -0.98f, 0.1f, -2.8f, 0.98f, 0.56f, -0.9f, v, v, light, lt);
                n = mbox(n, ox, oy, oz, y, -1.15f, 0.5f, -0.9f, 1.15f, 1.9f, 1.1f, s, s, light, lt);
                n = mbox(n, ox, oy, oz, y, -1.05f, 0.1f, -0.9f, 1.05f, 0.5f, 0.9f, v, v, light, lt);
                n = mbox(n, ox, oy, oz, y, -0.8f, 0.55f + t * 0.4f, 1.1f, 0.8f, 1.65f + t * 0.4f, 2.4f, s, s, light, lt);
                n = mbox(n, ox, oy, oz, y, -0.42f, 0.75f + t, 2.4f, 0.42f, 1.35f + t, 3.5f, s, s, light, lt);
                n = mbox(n, ox, oy, oz, y, -1.35f, 0.95f + t + e, 3.4f, -0.05f, 1.12f + t + e, 4.2f, s, s, light, lt);
                n = mbox(n, ox, oy, oz, y, 0.05f, 0.95f + t + e, 3.4f, 1.35f, 1.12f + t + e, 4.2f, s, s, light, lt);
                n = mbox(n, ox, oy, oz, y, -0.07f, 1.9f, 0.5f, 0.07f, 2.2f, 1.0f, s, s, light, lt);
                for (int i = -1; i <= 1; i += 2) {
                    n = mbox(n, ox, oy, oz, y, i < 0 ? -2.1f : 1.1f, 0.35f + t, -0.8f, i < 0 ? -1.1f : 2.1f, 0.5f + t, -0.1f, s, s, light, lt);
                    n = mbox(n, ox, oy, oz, y, i * 1.06f - 0.03f, 0.85f, -2.3f, i * 1.06f + 0.03f, 1.05f, -2.1f, Tex.C_BLACK, Tex.C_BLACK, light, lt);
                    n = mbox(n, ox, oy, oz, y, i * 1.08f - 0.03f, 0.97f, -2.26f, i * 1.08f + 0.03f, 1.03f, -2.2f, Tex.C_WHITE, Tex.C_WHITE, 1.3f, lt);
                }
                break;
            }
            case Mob.RAY: {
                int s = Tex.RAY_SKIN;
                float fl = (float) Math.sin(clock * 3 + m.x) * 0.1f;
                n = mbox(n, ox, oy, oz, y, -0.24f, 0.08f, -0.42f, 0.24f, 0.24f, 0.34f, s, Tex.RAY_FACE, light, lt);
                for (int k = -1; k <= 1; k += 2) {
                    n = mbox(n, ox, oy, oz, y, k < 0 ? -0.52f : 0.24f, 0.11f + fl * 0.5f, -0.3f, k < 0 ? -0.24f : 0.52f, 0.2f + fl * 0.5f, 0.28f, s, s, light, lt);
                    n = mbox(n, ox, oy, oz, y, k < 0 ? -0.78f : 0.52f, 0.12f + fl, -0.14f, k < 0 ? -0.52f : 0.78f, 0.18f + fl, 0.2f, s, s, light, lt);
                }
                n = mbox(n, ox, oy, oz, y, -0.03f, 0.13f, 0.34f, 0.03f, 0.18f, 1.0f, s, s, light * 0.8f, lt);
                break;
            }
            case Mob.JELLY: {
                lt = glowLt(lt, 13);
                float pu = (float) Math.sin(clock * 2.4f + m.homeX) * 0.04f;
                n = mbox(n, ox, oy, oz, y, -0.26f - pu, 0.42f, -0.26f - pu, 0.26f + pu, 0.66f, 0.26f + pu, Tex.JELLY, Tex.JELLY, light, lt);
                n = mbox(n, ox, oy, oz, y, -0.17f, 0.66f, -0.17f, 0.17f, 0.78f, 0.17f, Tex.JELLY, Tex.JELLY, light, lt);
                for (int k = 0; k < 4; k++) {
                    float jx = (k & 1) == 0 ? -0.14f : 0.14f, jz = k < 2 ? -0.14f : 0.14f, sw = (float) Math.sin(clock * 2 + k * 1.7f) * 0.05f;
                    n = mbox(n, ox, oy, oz, y, jx - 0.03f + sw, -0.1f - (k % 3) * 0.08f, jz - 0.03f, jx + 0.03f + sw, 0.42f, jz + 0.03f, Tex.JELLY_ARM, Tex.JELLY_ARM, light, lt);
                }
                break;
            }
            case Mob.CRAB: {
                float cy2 = y + (float) Math.PI / 2; // anda de lado
                int s = Tex.CRAB;
                n = mbox(n, ox, oy, oz, cy2, -0.22f, 0.12f, -0.15f, 0.22f, 0.3f, 0.15f, s, Tex.CRAB_FACE, light, lt);
                for (int k = -1; k <= 1; k += 2) {
                    for (int j = 0; j < 3; j++) {
                        float st = m.walking ? (float) Math.sin(clock * 14 + j * 2 + k) * 0.04f : 0;
                        n = mbox(n, ox, oy, oz, cy2, k < 0 ? -0.34f : 0.22f, Math.max(0, st), -0.12f + j * 0.1f, k < 0 ? -0.22f : 0.34f, 0.16f, -0.07f + j * 0.1f, s, s, light * 0.85f, lt);
                    }
                    n = mbox(n, ox, oy, oz, cy2, k * 0.28f - 0.08f, 0.16f, -0.36f, k * 0.28f + 0.08f, 0.32f, -0.15f, s, s, light, lt);
                    n = mbox(n, ox, oy, oz, cy2, k * 0.09f - 0.03f, 0.3f, -0.15f, k * 0.09f + 0.03f, 0.4f, -0.09f, Tex.C_BLACK, Tex.C_BLACK, light, lt);
                }
                break;
            }
            case Mob.SQUID: {
                int sk = Tex.SQUID_SKIN;
                n = mbox(n, ox, oy, oz, y, -0.3f, 0.36f, -0.3f, 0.3f, 1.02f, 0.3f, sk, Tex.SQUID_FACE, light, lt);
                for (int k = 0; k < 8; k++) {
                    double a = k * Math.PI / 4;
                    float tx = (float) Math.sin(a) * 0.22f, tz = (float) Math.cos(a) * 0.22f;
                    float wv = (float) Math.sin(clock * 3 + k) * 0.05f;
                    n = mbox(n, ox, oy, oz, y, tx - 0.05f + wv, 0f, tz - 0.05f, tx + 0.05f + wv, 0.38f, tz + 0.05f, sk, sk, light, lt);
                }
                break;
            }
            case Mob.CAVE_SPIDER:
                ms *= 0.58f;
            case Mob.SPIDER: {
                boolean cave = m.type == Mob.CAVE_SPIDER;
                int b = cave ? Tex.CSPIDER_BODY : Tex.SPIDER_BODY, lg = cave ? Tex.CSPIDER_BODY : Tex.SPIDER_LEG;
                n = mbox(n, ox, oy, oz, y, -0.36f, 0.3f, 0f, 0.36f, 0.8f, 0.72f, b, b, light, lt);
                n = mbox(n, ox, oy, oz, y, -0.22f, 0.36f, -0.26f, 0.22f, 0.66f, 0f, lg, lg, light, lt);
                n = mbox(n, ox, oy, oz, y, -0.28f, 0.3f, -0.66f, 0.28f, 0.74f, -0.26f, b, cave ? Tex.CSPIDER_FACE : Tex.SPIDER_FACE, light, lt);
                if (!cave) n = mbox(n, ox, oy, oz, y, -0.28f, 0.53f, -0.666f, 0.28f, 0.6f, -0.66f, Tex.GLOW_ORANGE, Tex.GLOW_ORANGE, 2f, lt);
                for (int k = 0; k < 4; k++) {
                    float z0 = -0.3f + k * 0.17f, sw = (k & 1) == 0 ? leg : -leg;
                    for (int sd = -1; sd <= 1; sd += 2) {
                        float s0 = sd * 0.22f, s1 = sd * 0.78f;
                        n = mbox(n, ox, oy, oz, y, Math.min(s0, s1), 0.5f, z0 + sw, Math.max(s0, s1), 0.58f, z0 + 0.07f + sw, lg, lg, light, lt);
                        float e0 = sd * 0.72f, e1 = sd * 0.8f;
                        n = mbox(n, ox, oy, oz, y, Math.min(e0, e1), 0f, z0 + sw, Math.max(e0, e1), 0.58f, z0 + 0.07f + sw, lg, lg, light, lt);
                    }
                }
                break;
            }
            case Mob.WOLF: {
                int f = Tex.WOLF_FUR;
                float tail = m.angry ? 0.1f : -0.08f;
                n = mbox(n, ox, oy, oz, y, -0.2f, 0.36f, -0.42f, 0.2f, 0.74f, 0.4f, f, f, light, lt);
                n = mbox(n, ox, oy, oz, y, -0.24f, 0.5f, -0.5f, 0.24f, 0.86f, -0.16f, f, f, light, lt);
                n = mbox(n, ox, oy, oz, y, -0.2f, 0.48f, -0.8f, 0.2f, 0.88f, -0.42f, f, Tex.WOLF_FACE, m.angry ? 1.3f : light, lt);
                n = mbox(n, ox, oy, oz, y, -0.1f, 0.5f, -0.96f, 0.1f, 0.68f, -0.8f, f, f, light, lt);
                n = mbox(n, ox, oy, oz, y, -0.2f, 0.88f, -0.58f, -0.08f, 1.04f, -0.5f, f, f, light, lt);
                n = mbox(n, ox, oy, oz, y, 0.08f, 0.88f, -0.58f, 0.2f, 1.04f, -0.5f, f, f, light, lt);
                n = mbox(n, ox, oy, oz, y, -0.06f, 0.52f + tail, 0.38f, 0.06f, 0.66f + tail, 0.78f, f, f, light, lt);
                n = legs4(n, ox, oy, oz, y, 0.2f, 0.07f, -0.42f, 0.4f, 0.36f, f, leg, light, lt);
                break;
            }
            case Mob.POLAR: {
                int f = Tex.POLAR_FUR;
                n = mbox(n, ox, oy, oz, y, -0.45f, 0.5f, -0.7f, 0.45f, 1.25f, 0.75f, f, f, light, lt);
                n = mbox(n, ox, oy, oz, y, -0.3f, 0.65f, -1.15f, 0.3f, 1.15f, -0.68f, f, Tex.POLAR_FACE, light, lt);
                n = mbox(n, ox, oy, oz, y, -0.15f, 0.66f, -1.3f, 0.15f, 0.86f, -1.15f, f, f, light, lt);
                n = mbox(n, ox, oy, oz, y, -0.3f, 1.15f, -0.85f, -0.18f, 1.27f, -0.75f, f, f, light, lt);
                n = mbox(n, ox, oy, oz, y, 0.18f, 1.15f, -0.85f, 0.3f, 1.27f, -0.75f, f, f, light, lt);
                n = legs4(n, ox, oy, oz, y, 0.45f, 0.13f, -0.7f, 0.75f, 0.5f, f, leg, light, lt);
                break;
            }
            case Mob.PANDA: {
                int w = Tex.PANDA_W, k = Tex.PANDA_B;
                float sit = m.sitting ? 0.3f : 0;
                n = mbox(n, ox, oy, oz, y, -0.45f, 0.45f - sit, -0.6f, 0.45f, 1.15f - sit * 0.5f, 0.6f, w, w, light, lt);
                n = mbox(n, ox, oy, oz, y, -0.47f, 0.7f - sit, -0.3f, 0.47f, 1.17f - sit * 0.5f, 0.02f, k, k, light, lt);
                n = mbox(n, ox, oy, oz, y, -0.3f, 0.55f, -1.0f, 0.3f, 1.05f, -0.58f, w, Tex.PANDA_FACE, light, lt);
                n = mbox(n, ox, oy, oz, y, -0.32f, 1.02f, -0.82f, -0.18f, 1.16f, -0.72f, k, k, light, lt);
                n = mbox(n, ox, oy, oz, y, 0.18f, 1.02f, -0.82f, 0.32f, 1.16f, -0.72f, k, k, light, lt);
                n = mbox(n, ox, oy, oz, y, -0.12f, 0.55f, -1.08f, 0.12f, 0.72f, -1.0f, w, w, light, lt);
                n = legs4(n, ox, oy, oz, y, 0.45f, 0.13f, -0.6f, 0.6f, m.sitting ? 0.18f : 0.45f, k, leg, light, lt);
                break;
            }
            case Mob.PARROT: {
                int c = m.color == 1 ? Tex.PARROT_B : m.color == 2 ? Tex.PARROT_G : Tex.PARROT_R;
                float fl = m.onGround ? 0 : (float) Math.sin(clock * 24) * 0.1f;
                n = mbox(n, ox, oy, oz, y, -0.13f, 0.2f, -0.13f, 0.13f, 0.55f, 0.15f, c, c, light, lt);
                n = mbox(n, ox, oy, oz, y, -0.12f, 0.55f, -0.18f, 0.12f, 0.8f, 0.08f, c, Tex.PARROT_FACE, light, lt);
                n = mbox(n, ox, oy, oz, y, -0.04f, 0.6f, -0.27f, 0.04f, 0.74f, -0.18f, Tex.BEAK, Tex.BEAK, light, lt);
                n = mbox(n, ox, oy, oz, y, -0.04f, 0.78f, -0.08f, 0.04f, 0.9f, 0.04f, c, c, light, lt);
                n = mbox(n, ox, oy, oz, y, -0.2f, 0.28f + fl, -0.1f, -0.13f, 0.52f + fl, 0.12f, c, c, light, lt);
                n = mbox(n, ox, oy, oz, y, 0.13f, 0.28f - fl, -0.1f, 0.2f, 0.52f - fl, 0.12f, c, c, light, lt);
                n = mbox(n, ox, oy, oz, y, -0.06f, 0.05f, 0.12f, 0.06f, 0.3f, 0.22f, c, c, light, lt);
                n = mbox(n, ox, oy, oz, y, -0.08f, 0f, -0.02f, -0.03f, 0.2f, 0.03f, Tex.BEAK, Tex.BEAK, light, lt);
                n = mbox(n, ox, oy, oz, y, 0.03f, 0f, -0.02f, 0.08f, 0.2f, 0.03f, Tex.BEAK, Tex.BEAK, light, lt);
                break;
            }
            case Mob.DOLPHIN: {
                int s = Tex.DOLPHIN_SKIN;
                float tw = (float) Math.sin(clock * 6 + m.x) * 0.06f;
                n = mbox(n, ox, oy, oz, y, -0.22f, 0.05f, -0.55f, 0.22f, 0.48f, 0.4f, s, s, light, lt);
                n = mbox(n, ox, oy, oz, y, -0.2f, 0.08f, -0.78f, 0.2f, 0.44f, -0.55f, s, Tex.DOLPHIN_FACE, light, lt);
                n = mbox(n, ox, oy, oz, y, -0.08f, 0.1f, -0.98f, 0.08f, 0.24f, -0.78f, s, s, light, lt);
                n = mbox(n, ox, oy, oz, y, -0.03f, 0.48f, -0.15f, 0.03f, 0.74f, 0.1f, s, s, light, lt);
                n = mbox(n, ox, oy, oz, y, -0.07f, 0.18f + tw, 0.4f, 0.07f, 0.36f + tw, 0.68f, s, s, light, lt);
                n = mbox(n, ox, oy, oz, y, -0.32f, 0.23f + tw, 0.62f, 0.32f, 0.31f + tw, 0.8f, s, s, light, lt);
                n = mbox(n, ox, oy, oz, y, -0.4f, 0.12f, -0.35f, -0.22f, 0.18f, -0.15f, s, s, light, lt);
                n = mbox(n, ox, oy, oz, y, 0.22f, 0.12f, -0.35f, 0.4f, 0.18f, -0.15f, s, s, light, lt);
                break;
            }
            case Mob.FROG: {
                int s = Tex.FROG_SKIN;
                float hop = m.onGround ? 0 : 0.08f;
                n = mbox(n, ox, oy, oz, y, -0.2f, 0.05f, -0.2f, 0.2f, 0.33f, 0.25f, s, s, light, lt);
                n = mbox(n, ox, oy, oz, y, -0.22f, 0.18f, -0.42f, 0.22f, 0.42f, -0.15f, s, Tex.FROG_FACE, light, lt);
                n = mbox(n, ox, oy, oz, y, -0.2f, 0.42f, -0.36f, -0.08f, 0.52f, -0.24f, s, s, light, lt);
                n = mbox(n, ox, oy, oz, y, 0.08f, 0.42f, -0.36f, 0.2f, 0.52f, -0.24f, s, s, light, lt);
                n = mbox(n, ox, oy, oz, y, -0.3f, 0f, 0.0f + hop, -0.18f, 0.14f, 0.32f + hop, s, s, light, lt);
                n = mbox(n, ox, oy, oz, y, 0.18f, 0f, 0.0f + hop, 0.3f, 0.14f, 0.32f + hop, s, s, light, lt);
                n = mbox(n, ox, oy, oz, y, -0.2f, 0f, -0.28f, -0.12f, 0.12f, -0.18f, s, s, light, lt);
                n = mbox(n, ox, oy, oz, y, 0.12f, 0f, -0.28f, 0.2f, 0.12f, -0.18f, s, s, light, lt);
                break;
            }
            case Mob.ARMADILLO: {
                int sh = Tex.ARMA_SHELL, sk = Tex.PINK;
                if (m.rolled > 0) {
                    n = mbox(n, ox, oy, oz, y, -0.25f, 0f, -0.25f, 0.25f, 0.48f, 0.25f, sh, sh, light, lt);
                    break;
                }
                n = mbox(n, ox, oy, oz, y, -0.22f, 0.14f, -0.3f, 0.22f, 0.5f, 0.3f, sh, sh, light, lt);
                n = mbox(n, ox, oy, oz, y, -0.11f, 0.12f, -0.5f, 0.11f, 0.32f, -0.3f, sk, Tex.ARMA_FACE, light, lt);
                n = mbox(n, ox, oy, oz, y, -0.1f, 0.32f, -0.4f, -0.04f, 0.44f, -0.35f, sk, sk, light, lt);
                n = mbox(n, ox, oy, oz, y, 0.04f, 0.32f, -0.4f, 0.1f, 0.44f, -0.35f, sk, sk, light, lt);
                n = mbox(n, ox, oy, oz, y, -0.04f, 0.15f, 0.3f, 0.04f, 0.23f, 0.55f, sh, sh, light, lt);
                n = legs4(n, ox, oy, oz, y, 0.2f, 0.05f, -0.28f, 0.28f, 0.14f, sk, leg, light, lt);
                break;
            }
            case Mob.CAMEL: {
                int f = Tex.CAMEL_FUR;
                n = mbox(n, ox, oy, oz, y, -0.4f, 1.1f, -0.75f, 0.4f, 1.7f, 0.75f, f, f, light, lt);
                n = mbox(n, ox, oy, oz, y, -0.26f, 1.7f, -0.15f, 0.26f, 2.05f, 0.35f, f, f, light, lt);
                n = mbox(n, ox, oy, oz, y, -0.15f, 1.4f, -1.05f, 0.15f, 2.1f, -0.75f, f, f, light, lt);
                n = mbox(n, ox, oy, oz, y, -0.17f, 1.95f, -1.45f, 0.17f, 2.3f, -0.95f, f, Tex.CAMEL_FACE, light, lt);
                n = mbox(n, ox, oy, oz, y, -0.04f, 1.0f, 0.73f, 0.04f, 1.55f, 0.82f, f, f, light, lt);
                if (m.saddled) {
                    n = mbox(n, ox, oy, oz, y, -0.42f, 1.7f, -0.7f, 0.42f, 1.8f, -0.18f, Tex.C_RED, Tex.C_RED, light, lt);
                    n = mbox(n, ox, oy, oz, y, -0.44f, 1.3f, -0.48f, -0.4f, 1.72f, -0.4f, Tex.SADDLE_LEATHER, Tex.SADDLE_LEATHER, light, lt);
                    n = mbox(n, ox, oy, oz, y, 0.4f, 1.3f, -0.48f, 0.44f, 1.72f, -0.4f, Tex.SADDLE_LEATHER, Tex.SADDLE_LEATHER, light, lt);
                }
                n = legs4(n, ox, oy, oz, y, 0.4f, 0.1f, -0.75f, 0.75f, 1.1f, f, leg * 1.3f, light, lt);
                break;
            }
            case Mob.GIRAFFE: {
                int f = Tex.GIRAFFE_FUR;
                n = mbox(n, ox, oy, oz, y, -0.34f, 1.3f, -0.6f, 0.34f, 1.95f, 0.6f, f, f, light, lt);
                n = mbox(n, ox, oy, oz, y, -0.13f, 1.75f, -0.78f, 0.13f, 3.0f, -0.46f, f, f, light, lt);
                n = mbox(n, ox, oy, oz, y, -0.15f, 2.86f, -1.12f, 0.15f, 3.22f, -0.56f, f, Tex.GIRAFFE_FACE, light, lt);
                n = mbox(n, ox, oy, oz, y, -0.11f, 3.22f, -0.7f, -0.05f, 3.38f, -0.64f, Tex.ARMA_SHELL, Tex.ARMA_SHELL, light, lt);
                n = mbox(n, ox, oy, oz, y, 0.05f, 3.22f, -0.7f, 0.11f, 3.38f, -0.64f, Tex.ARMA_SHELL, Tex.ARMA_SHELL, light, lt);
                n = mbox(n, ox, oy, oz, y, -0.03f, 1.2f, 0.58f, 0.03f, 1.75f, 0.64f, f, f, light, lt);
                n = legs4(n, ox, oy, oz, y, 0.25f, 0.08f, -0.5f, 0.5f, 1.3f, f, leg * 1.2f, light, lt);
                break;
            }
            case Mob.ELEPHANT: {
                int f = Tex.ELEPHANT_SKIN;
                n = mbox(n, ox, oy, oz, y, -0.7f, 0.85f, -0.85f, 0.7f, 2.0f, 0.85f, f, f, light, lt);
                n = mbox(n, ox, oy, oz, y, -0.45f, 1.35f, -1.3f, 0.45f, 2.2f, -0.8f, f, Tex.ELEPHANT_FACE, light, lt);
                // orelhas grandes e achatadas
                n = mbox(n, ox, oy, oz, y, -0.82f, 1.35f, -1.02f, -0.45f, 2.15f, -0.94f, f, f, light, lt);
                n = mbox(n, ox, oy, oz, y, 0.45f, 1.35f, -1.02f, 0.82f, 2.15f, -0.94f, f, f, light, lt);
                // tromba e presas
                n = mbox(n, ox, oy, oz, y, -0.1f, 0.55f, -1.44f, 0.1f, 1.5f, -1.28f, f, f, light, lt);
                n = mbox(n, ox, oy, oz, y, -0.28f, 1.2f, -1.5f, -0.2f, 1.3f, -1.25f, Tex.C_WHITE, Tex.C_WHITE, light, lt);
                n = mbox(n, ox, oy, oz, y, 0.2f, 1.2f, -1.5f, 0.28f, 1.3f, -1.25f, Tex.C_WHITE, Tex.C_WHITE, light, lt);
                n = mbox(n, ox, oy, oz, y, -0.04f, 1.2f, 0.83f, 0.04f, 1.8f, 0.9f, f, f, light, lt);
                n = legs4(n, ox, oy, oz, y, 0.45f, 0.2f, -0.6f, 0.6f, 0.85f, f, leg * 0.8f, light, lt);
                break;
            }
            case Mob.SHROOMLING: {
                int st = Tex.MUSH_STEM;
                n = mbox(n, ox, oy, oz, y, -0.16f, 0.12f, -0.16f, 0.16f, 0.48f, 0.16f, st, Tex.SHROOM_FACE, light, lt);
                n = mbox(n, ox, oy, oz, y, -0.32f, 0.46f, -0.32f, 0.32f, 0.72f, 0.32f, Tex.MUSH_CAP, Tex.MUSH_CAP, light, lt);
                n = mbox(n, ox, oy, oz, y, -0.22f, 0.72f, -0.22f, 0.22f, 0.78f, 0.22f, Tex.MUSH_CAP, Tex.MUSH_CAP, light, lt);
                n = legs4(n, ox, oy, oz, y, 0.09f, 0.05f, -0.06f, 0.06f, 0.12f, st, leg * 1.6f, light, lt);
                break;
            }
            case Mob.DONKEY: {
                int f = Tex.DONKEY_FUR;
                n = mbox(n, ox, oy, oz, y, -0.28f, 0.65f, -0.55f, 0.28f, 1.15f, 0.55f, f, f, light, lt);
                n = mbox(n, ox, oy, oz, y, -0.14f, 0.95f, -0.72f, 0.14f, 1.5f, -0.42f, f, f, light, lt);
                n = mbox(n, ox, oy, oz, y, -0.15f, 1.22f, -1.05f, 0.15f, 1.56f, -0.55f, f, Tex.DONKEY_FACE, light, lt);
                n = mbox(n, ox, oy, oz, y, -0.14f, 1.56f, -0.66f, -0.06f, 1.86f, -0.58f, f, f, light, lt);
                n = mbox(n, ox, oy, oz, y, 0.06f, 1.56f, -0.66f, 0.14f, 1.86f, -0.58f, f, f, light, lt);
                n = mbox(n, ox, oy, oz, y, -0.05f, 0.65f, 0.53f, 0.05f, 1.1f, 0.65f, Tex.HORSE_MANE, Tex.HORSE_MANE, light, lt);
                if (m.saddled) n = mbox(n, ox, oy, oz, y, -0.3f, 1.12f, -0.25f, 0.3f, 1.22f, 0.25f, Tex.SADDLE_LEATHER, Tex.SADDLE_LEATHER, light, lt);
                if (m.box != null) {
                    n = mbox(n, ox, oy, oz, y, -0.44f, 0.75f, -0.1f, -0.28f, 1.05f, 0.26f, Tex.CHEST_SIDE, Tex.CHEST_SIDE, light, lt);
                    n = mbox(n, ox, oy, oz, y, 0.28f, 0.75f, -0.1f, 0.44f, 1.05f, 0.26f, Tex.CHEST_SIDE, Tex.CHEST_SIDE, light, lt);
                }
                n = legs4(n, ox, oy, oz, y, 0.28f, 0.08f, -0.55f, 0.55f, 0.65f, f, m.rider >= 0 ? leg * 2f : leg * 1.2f, light, lt);
                break;
            }
            case Mob.BAT: {
                int f = Tex.BAT_FUR;
                float fl = (float) Math.sin(clock * 30 + m.x) * 0.12f;
                n = mbox(n, ox, oy, oz, y, -0.12f, 0.15f, -0.1f, 0.12f, 0.45f, 0.1f, f, f, light, lt);
                n = mbox(n, ox, oy, oz, y, -0.12f, 0.45f, -0.12f, 0.12f, 0.65f, 0.1f, f, Tex.BAT_FACE, light, lt);
                n = mbox(n, ox, oy, oz, y, -0.12f, 0.65f, -0.04f, -0.06f, 0.75f, 0.02f, f, f, light, lt);
                n = mbox(n, ox, oy, oz, y, 0.06f, 0.65f, -0.04f, 0.12f, 0.75f, 0.02f, f, f, light, lt);
                n = mbox(n, ox, oy, oz, y, -0.52f, 0.33f + fl, -0.05f, -0.12f, 0.36f + fl, 0.18f, f, f, light, lt);
                n = mbox(n, ox, oy, oz, y, 0.12f, 0.33f + fl, -0.05f, 0.52f, 0.36f + fl, 0.18f, f, f, light, lt);
                break;
            }
            case Mob.IMP: {
                // diabrete de brasa: baixinho, chifres e bracos curtos
                int sk = Tex.IMP_SKIN;
                n = mbox(n, ox, oy, oz, y, -0.2f, 0.55f, -0.12f, 0.2f, 1.0f, 0.12f, sk, sk, light, lt);
                n = mbox(n, ox, oy, oz, y, -0.22f, 1.0f, -0.22f, 0.22f, 1.4f, 0.22f, sk, Tex.IMP_FACE, light, lt);
                n = mbox(n, ox, oy, oz, y, -0.2f, 1.4f, -0.05f, -0.12f, 1.58f, 0.03f, Tex.BASALT_SIDE, Tex.BASALT_SIDE, light, lt);
                n = mbox(n, ox, oy, oz, y, 0.12f, 1.4f, -0.05f, 0.2f, 1.58f, 0.03f, Tex.BASALT_SIDE, Tex.BASALT_SIDE, light, lt);
                n = mbox(n, ox, oy, oz, y, -0.18f, 0f, -0.08f + leg, -0.03f, 0.55f, 0.08f + leg, sk, sk, light, lt);
                n = mbox(n, ox, oy, oz, y, 0.03f, 0f, -0.08f - leg, 0.18f, 0.55f, 0.08f - leg, sk, sk, light, lt);
                n = mbox(n, ox, oy, oz, y, -0.3f, 0.75f, -0.35f - leg, -0.2f, 0.85f, 0f, sk, sk, light, lt);
                n = mbox(n, ox, oy, oz, y, 0.2f, 0.75f, -0.35f + leg, 0.3f, 0.85f, 0f, sk, sk, light, lt);
                n = mbox(n, ox, oy, oz, y, -0.04f, 0.5f, 0.12f, 0.04f, 0.58f, 0.45f, sk, sk, light, lt);
                break;
            }
            case Mob.GOLEM: {
                // golem de cinza: grande, bracos longos e rachaduras que brilham
                int sk = Tex.GOLEM_SKIN;
                float sw = leg * 0.6f;
                n = mbox(n, ox, oy, oz, y, -0.5f, 0.9f, -0.3f, 0.5f, 1.95f, 0.3f, sk, sk, light, lt);
                n = mbox(n, ox, oy, oz, y, -0.3f, 1.95f, -0.3f, 0.3f, 2.4f, 0.25f, sk, Tex.GOLEM_FACE, light, lt);
                n = mbox(n, ox, oy, oz, y, -0.4f, 0f, -0.18f + leg, -0.08f, 0.9f, 0.18f + leg, sk, sk, light, lt);
                n = mbox(n, ox, oy, oz, y, 0.08f, 0f, -0.18f - leg, 0.4f, 0.9f, 0.18f - leg, sk, sk, light, lt);
                n = mbox(n, ox, oy, oz, y, -0.75f, 0.45f, -0.15f + sw, -0.5f, 1.9f, 0.15f + sw, sk, sk, light, lt);
                n = mbox(n, ox, oy, oz, y, 0.5f, 0.45f, -0.15f - sw, 0.75f, 1.9f, 0.15f - sw, sk, sk, light, lt);
                break;
            }
            case Mob.FROST: {
                int b = Tex.FROST_BODY;
                n = mbox(n, ox, oy, oz, y, -0.22f, 0.75f, -0.1f, 0.22f, 1.45f, 0.1f, b, b, light, lt);
                n = mbox(n, ox, oy, oz, y, -0.25f, 1.45f, -0.25f, 0.25f, 1.95f, 0.25f, b, Tex.FROST_FACE, light, lt);
                n = mbox(n, ox, oy, oz, y, -0.3f, 1.4f, -0.1f, -0.18f, 1.55f, 0.1f, Tex.ICE, Tex.ICE, light, lt);
                n = mbox(n, ox, oy, oz, y, 0.18f, 1.4f, -0.1f, 0.3f, 1.55f, 0.1f, Tex.ICE, Tex.ICE, light, lt);
                n = mbox(n, ox, oy, oz, y, -0.15f, 0f, -0.05f + leg, -0.05f, 0.75f, 0.05f + leg, b, b, light, lt);
                n = mbox(n, ox, oy, oz, y, 0.05f, 0f, -0.05f - leg, 0.15f, 0.75f, 0.05f - leg, b, b, light, lt);
                n = mbox(n, ox, oy, oz, y, -0.32f, 1.25f, -0.6f, -0.22f, 1.35f, 0f, b, b, light, lt);
                n = mbox(n, ox, oy, oz, y, 0.22f, 1.25f, -0.6f, 0.32f, 1.35f, 0f, b, b, light, lt);
                n = mbox(n, ox, oy, oz, y, -0.04f, 0.95f, -0.68f, 0.04f, 1.65f, -0.6f, Tex.ICE, Tex.ICE, light, lt);
                break;
            }
            case Mob.DROWNED: {
                int sk = Tex.DROWNED_SKIN, sh = Tex.DROWNED_SHIRT;
                float reach = (float) Math.sin(clock * 2.2 + m.x) * 0.05f;
                n = mbox(n, ox, oy, oz, y, -0.25f, 0.75f, -0.13f, 0.25f, 1.45f, 0.13f, sh, sh, light, lt);
                n = mbox(n, ox, oy, oz, y, -0.26f, 1.45f, -0.26f, 0.26f, 1.97f, 0.26f, sk, Tex.DROWNED_FACE, light, lt);
                n = mbox(n, ox, oy, oz, y, -0.24f, 0f, -0.12f + leg, -0.01f, 0.75f, 0.12f + leg, sk, sk, light, lt);
                n = mbox(n, ox, oy, oz, y, 0.01f, 0f, -0.12f - leg, 0.24f, 0.75f, 0.12f - leg, sk, sk, light, lt);
                n = mbox(n, ox, oy, oz, y, -0.38f, 1.22f + reach, -0.66f, -0.25f, 1.36f + reach, 0.02f, sk, sk, light, lt);
                n = mbox(n, ox, oy, oz, y, 0.25f, 1.22f - reach, -0.66f, 0.38f, 1.36f - reach, 0.02f, sk, sk, light, lt);
                n = mbox(n, ox, oy, oz, y, -0.04f, 1.97f, -0.1f, 0.04f, 2.12f, 0f, Tex.LEAVES, Tex.LEAVES, light, lt);
                break;
            }
            default: {
                // Sombra: cabeca cubica, tunica rasgada, bracos esticados para a frente e olhos que brilham no escuro
                int b = Tex.SHADOW_BODY;
                float reach = (float) Math.sin(clock * 2.2 + m.x) * 0.05f;
                n = mbox(n, ox, oy, oz, y, -0.25f, 0.75f, -0.13f, 0.25f, 1.45f, 0.13f, Tex.SHADOW_SHIRT, Tex.SHADOW_SHIRT, light, lt);
                n = mbox(n, ox, oy, oz, y, -0.26f, 1.45f, -0.26f, 0.26f, 1.97f, 0.26f, Tex.SHADOW_HEAD, Tex.SHADOW_FACE, light, lt);
                n = mbox(n, ox, oy, oz, y, -0.24f, 0f, -0.12f + leg, -0.01f, 0.75f, 0.12f + leg, Tex.SHADOW_LEGS, Tex.SHADOW_LEGS, light, lt);
                n = mbox(n, ox, oy, oz, y, 0.01f, 0f, -0.12f - leg, 0.24f, 0.75f, 0.12f - leg, Tex.SHADOW_LEGS, Tex.SHADOW_LEGS, light, lt);
                n = mbox(n, ox, oy, oz, y, -0.38f, 1.22f + reach, -0.66f, -0.25f, 1.36f + reach, 0.02f, b, b, light, lt);
                n = mbox(n, ox, oy, oz, y, 0.25f, 1.22f - reach, -0.66f, 0.38f, 1.36f - reach, 0.02f, b, b, light, lt);
            }
        }
        if (m.armor > 0 && (m.type == Mob.SHADOW || m.type == Mob.ARCHER || m.type == Mob.FROST || m.type == Mob.DROWNED)) {
            // capacete e peitoral de metal
            int a = m.armor == 2 ? Tex.ARMOR_IRON : Tex.ARMOR_COPPER;
            n = mbox(n, ox, oy, oz, y, -0.29f, 1.78f, -0.29f, 0.29f, 2.06f, 0.29f, a, a, light, lt);
            n = mbox(n, ox, oy, oz, y, -0.28f, 1.0f, -0.16f, 0.28f, 1.46f, 0.16f, a, a, light, lt);
        }
        ms = 1;
        return n;
    }

    /** Boia e linha de pesca dos jogadores. */
    /** 3.3: raio em zigue-zague, do ceu ate o ponto onde caiu. */
    private int boltMesh(Game g, int n, double cx, double cy, double cz) {
        if (g.boltT <= 0) return n;
        int segs = 14;
        n = ensureDyn(n, segs * 6 * 4 * Mesher.FLOATS);
        float px = 0, pz = 0, seg = 3f;
        for (int k = 0; k < segs; k++) {
            float nx = k == segs - 1 ? 0 : (cloudHash(g.boltSeed, k) - 0.5f) * 2.4f;
            float nz = k == segs - 1 ? 0 : (cloudHash(k, g.boltSeed) - 0.5f) * 2.4f;
            float y0 = (segs - 1 - k) * seg;
            float mx = (px + nx) / 2, mz = (pz + nz) / 2;
            float hw = 0.09f + Math.abs(nx - px) / 2, hd = 0.09f + Math.abs(nz - pz) / 2;
            n = Mesher.box(dyn, n, g.boltX + mx - cx, g.boltY - cy, g.boltZ + mz - cz, 0,
                    -hw * 0.25f - 0.08f, y0, -hd * 0.25f - 0.08f, hw * 0.25f + 0.08f, y0 + seg, hd * 0.25f + 0.08f,
                    Tex.C_WHITE, Tex.C_WHITE, 2f, 15 * 16);
            px = nx;
            pz = nz;
        }
        return n;
    }

    private int bobberMesh(Game g, int n, double cx, double cy, double cz) {
        for (int j = 0; j < g.players; j++) {
            Entity e = g.playerEntity(j);
            if (!e.fishing) continue;
            n = ensureDyn(n, 6 * 4 * Mesher.FLOATS);
            double by = e.bobY + (e.fishBite > 0 ? -0.18 : Math.sin(clock * 3) * 0.03);
            float lt = lightAt(g, e.bobX, e.bobY + 0.5, e.bobZ);
            n = Mesher.box(dyn, n, e.bobX - cx, by - cy, e.bobZ - cz, 0, -0.07f, 0f, -0.07f, 0.07f, 0.08f, 0.07f,
                    Tex.C_WHITE, Tex.C_WHITE, 1f, lt);
            n = Mesher.box(dyn, n, e.bobX - cx, by - cy, e.bobZ - cz, 0, -0.07f, 0.08f, -0.07f, 0.07f, 0.16f, 0.07f,
                    Tex.C_RED, Tex.C_RED, 1f, lt);
        }
        return n;
    }

    /** Linhas das varas de pesca (desenhadas junto com o contorno). */
    private int fishingLines(Game g, int n, double cx, double cy, double cz) {
        float u = (Tex.C_WHITE % Tex.PER_ROW) * Tex.INV + 0.03f, v = (Tex.C_WHITE / Tex.PER_ROW) * Tex.INV + 0.03f;
        for (int j = 0; j < g.players; j++) {
            Entity e = g.playerEntity(j);
            if (!e.fishing) continue;
            n = ensureDyn(n, 2 * Mesher.FLOATS);
            float yaw = e.yaw;
            double hx = e.x - Math.sin(yaw) * 0.6 + Math.cos(yaw) * 0.35, hz = e.z - Math.cos(yaw) * 0.6 - Math.sin(yaw) * 0.35;
            double hy = e.y + (j == g.cur && !g.outside() ? 1.3 : 1.7);
            double[] pts = {hx, hy, hz, e.bobX, e.bobY + 0.16, e.bobZ};
            for (int k = 0; k < 2; k++) {
                dyn[n++] = (float) (pts[k * 3] - cx);
                dyn[n++] = (float) (pts[k * 3 + 1] - cy);
                dyn[n++] = (float) (pts[k * 3 + 2] - cz);
                dyn[n++] = u;
                dyn[n++] = v;
                dyn[n++] = 0.6f;
                dyn[n++] = 0f;
            }
        }
        return n;
    }

    /** Chuva (ou neve) em colunas em volta da camera, so onde o ceu esta aberto. */
    private int rainMesh(Game g, int n, double cx, double cy, double cz) {
        int bx = (int) Math.floor(cx), bz = (int) Math.floor(cz);
        int R = 7;
        for (int dz = -R; dz <= R; dz++)
            for (int dx = -R; dx <= R; dx++) {
                if (dx * dx + dz * dz > R * R) continue;
                int x = bx + dx, z = bz + dz;
                long hsh = (x * 73856093L) ^ (z * 19349663L);
                float r = ((hsh >>> 8) & 1023) / 1023f;
                if (r > g.rainLevel * 0.55f) continue;
                int bio = g.world.gen.biome(x, z);
                if (bio == WorldGen.DESERT) continue;
                boolean snow = bio == WorldGen.SNOWY;
                int top = g.world.top(x, z);
                double y0 = Math.max(top + 1, cy - 4), y1 = cy + 6;
                if (y0 >= y1) continue;
                float speed = snow ? 1.5f : 9f;
                double off = ((clock * speed + r * 10) % 1.5);
                for (double yy = y1 - off; yy > y0; yy -= 1.5) {
                    n = ensureDyn(n, 8 * Mesher.FLOATS);
                    n = Mesher.particle(dyn, n, x + 0.5 - cx + (r - 0.5) * 0.6, yy - cy, z + 0.5 - cz + (r - 0.5) * 0.6,
                            g.p.yaw, 1.2f, snow ? Tex.SNOWFLAKE : Tex.RAIN, 0, 0, true, 0.9f, 15 * 16);
                }
            }
        return n;
    }

    /** Boneco do outro jogador (tela dividida). */
    public void snowTest(float k) { snowK = k; }

    private static final Look STAND_LOOK = new Look();

    /** 3.6: asa-delta aberta em cima do jogador (gomos laranja e verde-agua). */
    private int gliderMesh(Game g, int j, int n, double cx, double cy, double cz) {
        Entity e = g.playerEntity(j);
        if (!e.gliding || g.playerDead(j)) return n;
        double ox = e.x - cx, oy = e.y - cy + Math.sin(clock * 3) * 0.03, oz = e.z - cz;
        float lt = lightAt(g, e.x, e.y + 1.5, e.z);
        n = ensureDyn(n, 11 * 24 * Mesher.FLOATS);
        for (int k = 0; k < 8; k++) {
            // cada gomo mais baixo e mais recuado quanto mais longe do centro
            float x0 = -1.6f + k * 0.4f, d = Math.abs(x0 + 0.2f), y0 = 2.5f - d * 0.22f, back = d * 0.35f;
            int t = (k & 1) == 0 ? Tex.GLIDER_A : Tex.GLIDER_B;
            n = Mesher.box(dyn, n, ox, oy, oz, e.yaw, x0, y0, -0.75f + back, x0 + 0.4f, y0 + 0.05f, 0.55f + back * 0.4f, t, t, 1f, lt);
        }
        n = Mesher.box(dyn, n, ox, oy, oz, e.yaw, -0.45f, 1.55f, -0.36f, -0.4f, 2.45f, -0.31f, Tex.LOG_SIDE, Tex.LOG_SIDE, 1f, lt);
        n = Mesher.box(dyn, n, ox, oy, oz, e.yaw, 0.4f, 1.55f, -0.36f, 0.45f, 2.45f, -0.31f, Tex.LOG_SIDE, Tex.LOG_SIDE, 1f, lt);
        n = Mesher.box(dyn, n, ox, oy, oz, e.yaw, -0.45f, 1.52f, -0.36f, 0.45f, 1.57f, -0.31f, Tex.LOG_SIDE, Tex.LOG_SIDE, 1f, lt);
        return n;
    }

    /** Expressao: gira as caixas dos bracos (e da armadura neles) em volta do ombro. */
    private void emotePose(Entity e, int start, int end, double ox, double oy, double oz, float w) {
        double t = clock * 9, rx = Math.cos(e.yaw), rz = -Math.sin(e.yaw), hop = 0;
        double right = 0, left = 0;
        if (e.emote == 1) right = 2.5 + Math.sin(t) * 0.35;
        else if (e.emote == 2) {
            right = left = 2.7 + Math.sin(t * 1.3) * 0.25;
            hop = Math.abs(Math.sin(t * 0.8)) * 0.22;
        } else {
            right = 1.4 + Math.sin(t * 0.7) * 1.1;
            left = 1.4 - Math.sin(t * 0.7) * 1.1;
            hop = Math.abs(Math.sin(t * 0.7)) * 0.1;
        }
        int box = 24 * Mesher.FLOATS;
        for (int b = start; b + box <= end; b += box) {
            double lo = 9, hi = -9, s0 = 9, s1 = -9;
            for (int k = b; k < b + box; k += Mesher.FLOATS) {
                double y = dyn[k + 1] - oy, s = (dyn[k] - ox) * rx + (dyn[k + 2] - oz) * rz;
                lo = Math.min(lo, y); hi = Math.max(hi, y); s0 = Math.min(s0, s); s1 = Math.max(s1, s);
            }
            boolean arm = lo > 0.6 && hi < 1.5 && (s0 > w - 0.06 || s1 < 0.06 - w);
            double sg = s0 > 0 ? 1 : -1, a = (sg > 0 ? right : left) * sg, ca = Math.cos(a), sa = Math.sin(a), ps = sg * (w + 0.07), py = 1.3;
            for (int k = b; k < b + box; k += Mesher.FLOATS) {
                if (arm && a != 0) {
                    double y = dyn[k + 1] - oy - py, s = (dyn[k] - ox) * rx + (dyn[k + 2] - oz) * rz, q = s - ps;
                    double ns = ps + q * ca - y * sa, ny = q * sa + y * ca;
                    dyn[k] += (float) ((ns - s) * rx);
                    dyn[k + 2] += (float) ((ns - s) * rz);
                    dyn[k + 1] = (float) (oy + py + ny);
                }
                dyn[k + 1] += (float) hop;
            }
        }
    }

    private int playerMesh(Game g, int j, int n, double cx, double cy, double cz) {
        Entity e = g.playerEntity(j);
        float dying = 0;
        if (g.playerDead(j)) {
            float dt = g.playerDeathTime(j);
            if (dt >= Ui.DEATH_ANIM) return n;
            dying = Math.min(1f, dt / 0.55f);
            dying = dying * dying * (3 - 2 * dying);
        }
        else if (e.downT > 0) dying = 1;
        double ox = e.x - cx, oy = e.y - cy - (e.sneaking ? 0.18 : 0), oz = e.z - cz;
        float lt = lightAt(g, e.x, e.y + 1.2, e.z);
        float speed = (float) Math.sqrt(e.vx * e.vx + e.vz * e.vz);
        walk[j] += speed * 0.05f;
        float leg = speed > 0.3f ? (float) Math.sin(walk[j] * 2.2f) * 0.12f : 0;
        if (e.swimK > 0.3f) leg = (float) Math.sin(clock * (e.sprinting ? 13 : 8)) * 0.14f; // batida de pernas
        float arm = leg * 0.8f;
        if (j == g.cur && g.swingT < 0.3f) arm = (float) Math.sin(g.swingT / 0.3f * Math.PI) * 0.25f;
        int start = n;
        n = Skins.mesh(dyn, n, ox, oy, oz, e.yaw, looks[j], j, dying > 0 ? 0 : leg, dying > 0 ? 0 : arm, lt);
        Inventory pin = g.ps[j].inv;
        for (int k = 0; k < 4; k++) worn[k] = pin.id[Inventory.ARMOR0 + k];
        n = ensureDyn(n, 14 * 6 * 4 * Mesher.FLOATS);
        n = Skins.armor(dyn, n, ox, oy, oz, e.yaw, looks[j], worn, dying > 0 ? 0 : leg, dying > 0 ? 0 : arm, lt);
        double bt = (clock + j * 1.9) % 3.9;
        if (dying <= 0 && bt < 0.14) { // piscar: palpebra por cima dos olhos
            n = ensureDyn(n, 2 * 24 * Mesher.FLOATS);
            int sk = Skins.base(j) + Skins.SKINP;
            for (int k = -1; k <= 1; k += 2) {
                float a = k < 0 ? -0.118f : 0.055f;
                n = Mesher.box(dyn, n, ox, oy, oz, e.yaw, a, 1.578f, -0.238f, a + 0.063f, 1.642f, -0.22f, sk, sk, 1f, lt);
            }
        }
        if (e.emoteT > 0 && dying <= 0) emotePose(e, start, n, ox, oy, oz, looks[j].girl ? 0.23f : 0.25f);
        if (e.seated && dying <= 0) {
            // sentado: tudo abaixo do quadril dobra para a frente
            double fxv = -Math.sin(e.yaw), fzv = -Math.cos(e.yaw), hip = 0.73;
            for (int k = start; k < n; k += Mesher.FLOATS) {
                double px = dyn[k] - ox, py = dyn[k + 1] - oy, pz = dyn[k + 2] - oz;
                if (py >= hip) continue;
                double f = px * fxv + pz * fzv, nf = hip - py, ny = hip + f - 0.02;
                dyn[k] = (float) (ox + px + (nf - f) * fxv);
                dyn[k + 1] = (float) (oy + ny);
                dyn[k + 2] = (float) (oz + pz + (nf - f) * fzv);
            }
        }
        if (e.swimK > 0.02f && dying <= 0) {
            // nadando: o corpo deita para a frente, na direcao em que vai
            double a = e.swimK * (Math.PI / 2 - e.swimPitch), ca = Math.cos(a), sa = Math.sin(a);
            double fxv = -Math.sin(e.yaw), fzv = -Math.cos(e.yaw), hip = 0.9;
            for (int k = start; k < n; k += Mesher.FLOATS) {
                double px = dyn[k] - ox, py = dyn[k + 1] - oy - hip, pz = dyn[k + 2] - oz;
                double f = px * fxv + pz * fzv, nf = f * ca + py * sa, ny = -f * sa + py * ca;
                dyn[k] = (float) (ox + px + (nf - f) * fxv);
                dyn[k + 1] = (float) (oy + hip + ny);
                dyn[k + 2] = (float) (oz + pz + (nf - f) * fzv);
            }
        }
        if (dying > 0) {
            // tomba para o lado: gira em volta do eixo frente-tras, apoiado no pe
            double a = dying * Math.PI / 2, ca = Math.cos(a), sa = Math.sin(a);
            double rxv = Math.cos(e.yaw), rzv = -Math.sin(e.yaw); // direita do boneco
            for (int k = start; k < n; k += Mesher.FLOATS) {
                double px = dyn[k] - ox, py = dyn[k + 1] - oy, pz = dyn[k + 2] - oz;
                double side = px * rxv + pz * rzv;
                double ns = side * ca + py * sa, ny = -side * sa + py * ca;
                dyn[k] = (float) (ox + px + (ns - side) * rxv);
                dyn[k + 1] = (float) (oy + ny + 0.15 * dying);
                dyn[k + 2] = (float) (oz + pz + (ns - side) * rzv);
            }
        }
        return n;
    }

    private final float[] walk = new float[2];
    private final int[] worn = new int[4];

    private final float[] obox = new float[64];

    /** 3.7: caixa da area marcada nas ferramentas do Criativo. */
    private int selection(Game g, int n, double cx, double cy, double cz) {
        int[] a = g.selA != null ? g.selA : g.selB, b = g.selB != null ? g.selB : g.selA;
        if (a == null) return n;
        float e = 0.02f;
        float x0 = (float) (Math.min(a[0], b[0]) - cx) - e, x1 = (float) (Math.max(a[0], b[0]) + 1 - cx) + e;
        float y0 = (float) (Math.min(a[1], b[1]) - cy) - e, y1 = (float) (Math.max(a[1], b[1]) + 1 - cy) + e;
        float z0 = (float) (Math.min(a[2], b[2]) - cz) - e, z1 = (float) (Math.max(a[2], b[2]) + 1 - cz) + e;
        return frame(n, x0, y0, z0, x1, y1, z1, Tex.C_YELLOW);
    }

    /** Corda do laco, portoes da corrida e tesouros por perto. */
    /** 4.2: quadros pintados e peixes do aquario. */
    private int extras42(Game g, int n, double cx, double cy, double cz) {
        int quad = 6 * Mesher.FLOATS;
        int[] sx = {0, 1, 0, -1}, sz = {1, 0, -1, 0};
        for (java.util.Map.Entry<Long, byte[]> e : g.canvases.entrySet()) {
            long k = e.getKey();
            int x = Game.keyX(k), y = (int) (k & 63), z = Game.keyZ(k);
            double rx = x + 0.5 - cx, ry = y - cy, rz = z + 0.5 - cz, d = rx * rx + rz * rz;
            if (d > 28 * 28 || g.world.get(x, y, z) != Blocks.CANVAS) continue;
            int f = g.world.meta(x, y, z) & 3;
            float lt = lightAt(g, x + 0.5, y + 0.5, z + 0.5);
            // centro da face e direcao "para a direita" de quem olha o quadro
            double fx = rx + sx[f] * -0.434, fz = rz + sz[f] * -0.434, ux = sz[f], uz = -sx[f];
            byte[] c = e.getValue();
            n = ensureDyn(n, 256 * quad);
            float[] pt = pts;
            for (int py = 0; py < 16; py++)
                for (int px = 0; px < 16; ) {
                    int q = px;
                    while (q < 16 && c[py * 16 + q] == c[py * 16 + px]) q++;
                    double b = -0.44 + px * 0.055, a = -0.44 + q * 0.055, top = 0.94 - py * 0.055, bot = top - 0.055;
                    pt[0] = (float) (fx + ux * a); pt[1] = (float) (ry + bot); pt[2] = (float) (fz + uz * a);
                    pt[3] = pt[0]; pt[4] = (float) (ry + top); pt[5] = pt[2];
                    pt[6] = (float) (fx + ux * b); pt[7] = pt[4]; pt[8] = (float) (fz + uz * b);
                    pt[9] = pt[6]; pt[10] = pt[1]; pt[11] = pt[8];
                    int t = Tex.PAL0 + c[py * 16 + px];
                    float u = (t % Tex.PER_ROW + 0.5f) / Tex.PER_ROW, v = (t / Tex.PER_ROW + 0.5f) / Tex.PER_ROW;
                    n = Mesher.quadPts(dyn, n, pt, u, v, u + 0.0001f, v + 0.0001f, 1f, lt);
                    px = q;
                }
        }
        for (Container ct : g.containers.values()) {
            if (ct.type != Blocks.AQUARIUM || ct.inv.id[0] == 0) continue;
            double rx = ct.x + 0.5 - cx, ry = ct.y - cy, rz = ct.z + 0.5 - cz;
            if (rx * rx + rz * rz > 24 * 24 || g.world.get(ct.x, ct.y, ct.z) != Blocks.AQUARIUM) continue;
            float lt = glowLt(lightAt(g, ct.x + 0.5, ct.y + 0.5, ct.z + 0.5), 10);
            n = ensureDyn(n, 6 * 4 * Mesher.FLOATS * 12);
            for (int i = 0; i < 6 && ct.inv.id[i] != 0; i++) {
                int id = ct.inv.id[i];
                double a = clock * (0.5 + i * 0.13) * ((i & 1) == 0 ? 1 : -1) + i * 1.7, r = 0.16 + (i % 3) * 0.05;
                double h = id == Items.CRAB_RAW ? 0.22 : 0.32 + i * 0.09 + Math.sin(clock * 1.1 + i) * 0.02;
                r *= 1.25;
                double px = Math.cos(a) * r, pz = Math.sin(a) * r * 0.8 - 0.02;
                float yaw = (float) Math.atan2(Math.sin(a) * ((i & 1) == 0 ? 1 : -1), -Math.cos(a) * ((i & 1) == 0 ? 1 : -1));
                int t = id == Items.SALMON_RAW ? Tex.FISH_SALMON : id == Items.PUFFERFISH ? Tex.C_YELLOW : id == Items.CRAB_RAW ? Tex.C_RED : (i & 1) == 0 ? Tex.FISH_TROP : Tex.FISH_COD;
                float s = id == Items.PUFFERFISH ? 0.08f : 0.045f;
                n = Mesher.box(dyn, n, rx + px, ry + h, rz + pz, yaw, -s, -0.07f, -0.12f, s, 0.07f, 0.09f, t, t, 1.1f, lt);
                float tail = (float) Math.sin(clock * 9 + i) * 0.02f;
                n = Mesher.box(dyn, n, rx + px, ry + h, rz + pz, yaw, -0.012f + tail, -0.06f, 0.09f, 0.012f + tail, 0.06f, 0.18f, t, t, 1f, lt);
            }
        }
        return n;
    }

    /** Copia o ultimo quadro desenhado (ARGB, de cima para baixo). */
    int[] grab(int w, int h) {
        ByteBuffer b = ByteBuffer.allocateDirect(w * h * 4);
        gl.readPixels(w, h, b);
        int[] px = new int[w * h];
        for (int y = 0; y < h; y++)
            for (int x = 0; x < w; x++) {
                int k = ((h - 1 - y) * w + x) * 4;
                px[y * w + x] = 0xFF000000 | (b.get(k) & 255) << 16 | (b.get(k + 1) & 255) << 8 | b.get(k + 2) & 255;
            }
        return px;
    }

    /** 4.4: cabos da tirolesa, roda-gigante e esqueletos do museu. */
    private int extras44(Game g, int n, double cx, double cy, double cz) {
        int per = 6 * 4 * Mesher.FLOATS;
        for (Park.Zip z : g.park.zips) {
            double x1 = z.x1 + 0.5, y1 = z.y1 + 2.3, z1 = z.z1 + 0.5, x2 = z.x2 + 0.5, y2 = z.y2 + 2.3, z2 = z.z2 + 0.5;
            double len = Math.sqrt((x2 - x1) * (x2 - x1) + (y2 - y1) * (y2 - y1) + (z2 - z1) * (z2 - z1));
            double mx = (x1 + x2) / 2 - cx, mz = (z1 + z2) / 2 - cz;
            if (mx * mx + mz * mz > (70 + len / 2) * (70 + len / 2)) continue;
            int q = Math.max(4, (int) (len / 3));
            n = ensureDyn(n, per * (q + 1));
            double ax = x1, ay = y1, az = z1;
            for (int k = 1; k <= q; k++) {
                double t = k / (double) q, qx = x1 + (x2 - x1) * t, qy = y1 + (y2 - y1) * t - Math.sin(t * Math.PI) * len * 0.02, qz = z1 + (z2 - z1) * t;
                n = beam(n, ax - cx, ay - cy, az - cz, qx - cx, qy - cy, qz - cz, 0.035, Tex.ROPE, lightAt(g, qx, qy, qz));
                ax = qx; ay = qy; az = qz;
            }
        }
        for (int[] w : g.park.wheels) {
            double hx = w[0] + 0.5, hy = w[1] + Park.WHEEL_UP, hz = w[2] + 0.5, dx = hx - cx, dz = hz - cz;
            if (dx * dx + dz * dz > 80 * 80) continue;
            boolean ax = (w[3] & 1) == 0;
            float yaw = ax ? 0 : (float) Math.PI / 2, lt = lightAt(g, hx, hy, hz);
            n = ensureDyn(n, per * 150);
            int st = Tex.C_WHITE, r = Tex.C_RED;
            for (int s = -1; s <= 1; s += 2) {
                double ox = dx + (ax ? 0 : s * 0.55), oz = dz + (ax ? s * 0.55 : 0);
                double oy = hy - cy, gy = w[1] - cy, R = Park.WHEEL_R;
                // pernas em A
                for (int q = -1; q <= 1; q += 2) n = beam(n, ox + (ax ? q * 2.1 : 0), gy, oz + (ax ? 0 : q * 2.1), ox, oy, oz, 0.13, st, lt);
                for (int k = 0; k < Park.SEATS; k++) {
                    double a = g.park.angle + k * Math.PI * 2 / Park.SEATS, b = a + Math.PI * 2 / Park.SEATS;
                    double c = Math.cos(a) * R, h = Math.sin(a) * R, c2 = Math.cos(b) * R, h2 = Math.sin(b) * R;
                    n = beam(n, ox, oy, oz, ox + (ax ? c : 0), oy + h, oz + (ax ? 0 : c), 0.05, st, lt);
                    n = beam(n, ox + (ax ? c : 0), oy + h, oz + (ax ? 0 : c), ox + (ax ? c2 : 0), oy + h2, oz + (ax ? 0 : c2), 0.09, (k & 1) == 0 ? r : Tex.C_YELLOW, lt);
                }
            }
            n = Mesher.box(dyn, n, dx, hy - cy, dz, yaw, -0.3f, -0.3f, -0.7f, 0.3f, 0.3f, 0.7f, r, r, 1f, lt);
            for (int k = 0; k < Park.SEATS; k++) {
                double[] q = g.park.seatPos(w, k);
                int c = Tex.PAL0 + new int[]{5, 9, 7, 11, 13, 6, 10, 4}[k];
                double qx = q[0] - cx, qy = q[1] - cy, qz = q[2] - cz;
                n = Mesher.box(dyn, n, qx, qy, qz, yaw, -0.5f, -0.12f, -0.45f, 0.5f, 0f, 0.45f, c, c, 1f, lt);
                n = Mesher.box(dyn, n, qx, qy, qz, yaw, -0.5f, 0f, -0.45f, -0.42f, 0.45f, 0.45f, c, c, 1f, lt);
                n = Mesher.box(dyn, n, qx, qy, qz, yaw, 0.42f, 0f, -0.45f, 0.5f, 0.45f, 0.45f, c, c, 1f, lt);
                n = Mesher.box(dyn, n, qx, qy, qz, yaw, -0.04f, 2.0f, -0.55f, 0.04f, 2.08f, 0.55f, st, st, 1f, lt);
                n = Mesher.box(dyn, n, qx, qy, qz, yaw, -0.55f, 1.9f, -0.5f, 0.55f, 2.0f, 0.5f, c, c, 1f, lt);
                for (int s = -1; s <= 1; s += 2) n = Mesher.box(dyn, n, qx, qy, qz, yaw, s * 0.46f - 0.03f, 0.4f, -0.03f, s * 0.46f + 0.03f, 1.95f, 0.03f, st, st, 1f, lt);
            }
        }
        n = fair(g, n, cx, cy, cz);
        int px = (int) Math.floor(cx), pz = (int) Math.floor(cz);
        for (int[] q : pedestals(g, px, pz)) {
            int m = g.world.meta(q[0], q[1], q[2]), kind = m >> 2 & 3, parts = m >> 4 & 7;
            if (parts == 0) continue;
            n = ensureDyn(n, per * 40);
            n = skeleton(n, q[0] + 0.5 - cx, q[1] + 0.8 - cy, q[2] + 0.5 - cz, FACE_YAW[m & 3], kind, parts, lightAt(g, q[0] + 0.5, q[1] + 1.2, q[2] + 0.5));
        }
        return n;
    }

    /** 4.5: trilhos e trem da montanha-russa, bate-bate, alvos e a luz do farol. */
    private int fair(Game g, int n, double cx, double cy, double cz) {
        int per = 6 * 4 * Mesher.FLOATS;
        Fair q = g.fair;
        for (Fair.Track t : q.tracks) {
            if (t.pts.isEmpty() || Math.hypot(t.x - cx, t.z - cz) > 110) continue;
            if (t.mesh == null || clock - t.meshT > 3 || clock < t.meshT) rails(g, t);
            float[] m = t.mesh;
            n = ensureDyn(n, m.length);
            double ox = t.x - cx, oy = t.y - cy, oz = t.z - cz;
            for (int i = 0; i < m.length; i += Mesher.FLOATS) {
                dyn[n] = (float) (m[i] + ox); dyn[n + 1] = (float) (m[i + 1] + oy); dyn[n + 2] = (float) (m[i + 2] + oz);
                for (int k = 3; k < Mesher.FLOATS; k++) dyn[n + k] = m[i + k];
                n += Mesher.FLOATS;
            }
            if (!t.closed) continue;
            for (int s = 0; s < 2; s++) {
                double d = t.at - s * Fair.GAP, x = t.px(d) - cx, y = t.py(d) - cy, z = t.pz(d) - cz;
                float yaw = (float) t.yaw(d), lt = lightAt(g, x + cx, y + cy + 0.5, z + cz);
                int c = s == 0 ? Tex.C_RED : Tex.C_BLUE;
                n = ensureDyn(n, per * 8);
                n = Mesher.box(dyn, n, x, y, z, yaw, -0.45f, 0.06f, -0.5f, 0.45f, 0.2f, 0.5f, c, c, 1f, lt);
                n = Mesher.box(dyn, n, x, y, z, yaw, -0.48f, 0.2f, -0.5f, -0.38f, 0.55f, 0.5f, c, c, 1f, lt);
                n = Mesher.box(dyn, n, x, y, z, yaw, 0.38f, 0.2f, -0.5f, 0.48f, 0.55f, 0.5f, c, c, 1f, lt);
                n = Mesher.box(dyn, n, x, y, z, yaw, -0.45f, 0.2f, 0.4f, 0.45f, 0.95f, 0.5f, Tex.C_BLACK, Tex.C_BLACK, 1f, lt);
                n = Mesher.box(dyn, n, x, y, z, yaw, -0.45f, 0.2f, -0.55f, 0.45f, 0.5f, -0.42f, Tex.C_YELLOW, Tex.C_YELLOW, 1f, lt);
            }
        }
        if (q.arena != null) {
            double y = q.arena[1] - cy;
            n = ensureDyn(n, per * 90);
            for (int k = 0; k < 32; k++) {
                double a = k * Math.PI / 16, x = q.ax + Math.cos(a) * (Fair.ARENA + 0.15), z = q.az + Math.sin(a) * (Fair.ARENA + 0.15);
                int c = (k & 1) == 0 ? Tex.C_RED : Tex.C_WHITE;
                n = Mesher.box(dyn, n, x - cx, y, z - cz, (float) -a, -0.12f, 0f, -0.7f, 0.12f, 0.45f, 0.7f, c, c, 1f, lightAt(g, x, y + cy + 0.5, z));
            }
            int[] col = {Tex.C_BLUE, Tex.PAL0 + 7, Tex.C_GREEN, Tex.C_YELLOW};
            for (int i = 0; i < q.cars.length; i++) {
                Fair.Car c = q.cars[i];
                double x = c.x - cx, z = c.z - cz;
                float lt = lightAt(g, c.x, y + cy + 0.5, c.z);
                n = Mesher.box(dyn, n, x, y, z, c.yaw, -0.7f, 0.08f, -0.8f, 0.7f, 0.28f, 0.8f, Tex.C_BLACK, Tex.C_BLACK, 1f, lt);
                n = Mesher.box(dyn, n, x, y, z, c.yaw, -0.58f, 0.25f, -0.68f, 0.58f, 0.62f, -0.15f, col[i], col[i], 1f, lt);
                n = Mesher.box(dyn, n, x, y, z, c.yaw, -0.58f, 0.25f, -0.15f, -0.42f, 0.62f, 0.68f, col[i], col[i], 1f, lt);
                n = Mesher.box(dyn, n, x, y, z, c.yaw, 0.42f, 0.25f, -0.15f, 0.58f, 0.62f, 0.68f, col[i], col[i], 1f, lt);
                n = Mesher.box(dyn, n, x, y, z, c.yaw, -0.45f, 0.25f, 0.5f, 0.45f, 0.95f, 0.68f, col[i], col[i], 1f, lt);
                n = Mesher.box(dyn, n, x, y, z, c.yaw, -0.03f, 0.9f, 0.6f, 0.03f, 2.3f, 0.66f, Tex.C_WHITE, Tex.C_WHITE, 1f, lt);
                n = Mesher.box(dyn, n, x, y, z, c.yaw, -0.42f, 0.4f, -0.7f, -0.22f, 0.54f, -0.66f, Tex.C_YELLOW, Tex.C_YELLOW, 1.6f, lt);
                n = Mesher.box(dyn, n, x, y, z, c.yaw, 0.22f, 0.4f, -0.7f, 0.42f, 0.54f, -0.66f, Tex.C_YELLOW, Tex.C_YELLOW, 1.6f, lt);
                if (i < 2 && q.ride[i] == 2) continue;
                // robozinho ao volante
                n = Mesher.box(dyn, n, x, y, z, c.yaw, -0.22f, 0.3f, 0.05f, 0.22f, 0.85f, 0.4f, Tex.ANVIL, Tex.ANVIL, 1f, lt);
                n = Mesher.box(dyn, n, x, y, z, c.yaw, -0.26f, 0.88f, 0f, 0.26f, 1.3f, 0.46f, Tex.C_WHITE, Tex.C_WHITE, 1f, lt);
                n = Mesher.box(dyn, n, x, y, z, c.yaw, -0.18f, 1.06f, -0.03f, 0.18f, 1.16f, 0.02f, Tex.C_BLACK, Tex.C_BLACK, 1f, lt);
            }
        }
        if (q.stand != null) {
            float yaw = FACE_YAW[q.stand[3]];
            n = ensureDyn(n, per * (Fair.TARGETS * 3 + q.balls.size()));
            for (int i = 0; i < Fair.TARGETS; i++) {
                double[] t = q.target(i);
                float lt = Math.max(160, lightAt(g, t[0], t[1], t[2]));
                boolean hit = q.down[i] > 0;
                n = Mesher.box(dyn, n, t[0] - cx, q.stand[1] - cy, t[2] - cz, yaw, -0.04f, 0f, -0.04f, 0.04f, hit ? 0.2f : (float) (t[1] - q.stand[1]), 0.04f, Tex.C_WHITE, Tex.C_WHITE, 1f, lt);
                if (hit) continue;
                n = Mesher.box(dyn, n, t[0] - cx, t[1] - cy, t[2] - cz, yaw, -0.5f, -0.5f, -0.06f, 0.5f, 0.5f, 0.06f, Tex.TARGET_T, Tex.TARGET_T, 1.1f, lt);
                int w = Fair.worth(i);
                for (int k = 0; k < w; k++) n = Mesher.box(dyn, n, t[0] - cx, t[1] - cy, t[2] - cz, yaw, -0.3f + k * 0.24f, 0.54f, -0.05f, -0.16f + k * 0.24f, 0.68f, 0.05f, Tex.C_YELLOW, Tex.C_YELLOW, 1.5f, lt);
            }
            for (Fair.Ball b : q.balls)
                n = Mesher.box(dyn, n, b.x - cx, b.y - cy, b.z - cz, (float) clock * 9, -0.12f, -0.12f, -0.12f, 0.12f, 0.12f, 0.12f, b.who == 0 ? Tex.C_YELLOW : Tex.C_BLUE, b.who == 0 ? Tex.C_YELLOW : Tex.C_BLUE, 1.2f, 200);
        }
        int[] l = g.inAbyss() ? null : Extras.ints(g.extra.get("farol.lugar"), 3);
        if (l != null && Math.hypot(l[0] - cx, l[2] - cz) < 200) {
            // facho do farol aceso: gira devagar
            n = ensureDyn(n, per * 3);
            double x = l[0] + 0.5 - cx, y = l[1] + 1 - cy, z = l[2] + 0.5 - cz, a = clock * 0.5;
            n = Mesher.box(dyn, n, x, y, z, (float) a, -0.16f, 0.3f, -0.16f, 0.16f, 46, 0.16f, Tex.C_YELLOW, Tex.C_YELLOW, 2f, 15 * 16);
            for (int k = 0; k < 2; k++) {
                double b = a + k * Math.PI;
                n = beam(n, x, y, z, x + Math.cos(b) * 34, y + 5, z + Math.sin(b) * 34, 0.12, Tex.C_YELLOW, 15 * 16);
            }
        }
        return n;
    }

    /** Dois trilhos e os dormentes, em relacao ao canto da estacao. */
    private void rails(Game g, Fair.Track t) {
        float[] keep = dyn;
        int n = 0, steps = Math.max(2, (int) (t.len / 0.8));
        dyn = new float[steps * 3 * 4 * 4 * Mesher.FLOATS];
        double[] a = null, b = null;
        for (int i = 0; i <= steps; i++) {
            double d = Math.min(t.len - 1e-6, t.len * i / steps), x = t.sx.length == 0 ? 0 : t.px(d) - t.x, y = t.py(d) - t.y, z = t.pz(d) - t.z, yaw = t.yaw(d);
            if (!t.closed && (i == 0 || i == steps)) yaw = t.yaw(i == 0 ? Math.min(1, t.len / 2) : Math.max(t.len / 2, t.len - 1));
            double rx = Math.cos(yaw) * 0.42, rz = -Math.sin(yaw) * 0.42;
            float lt = lightAt(g, x + t.x, y + t.y + 0.5, z + t.z);
            double[] p = {x - rx, y, z - rz}, q = {x + rx, y, z + rz};
            n = ensureDyn(n, 12 * 4 * Mesher.FLOATS);
            if (a != null) {
                n = beam(n, a[0], a[1], a[2], p[0], p[1], p[2], 0.05, Tex.C_YELLOW, lt);
                n = beam(n, b[0], b[1], b[2], q[0], q[1], q[2], 0.05, Tex.C_YELLOW, lt);
            }
            if (i % 2 == 0) n = beam(n, p[0], p[1] - 0.08, p[2], q[0], q[1] - 0.08, q[2], 0.05, Tex.ANVIL, lt);
            a = p;
            b = q;
        }
        t.mesh = java.util.Arrays.copyOf(dyn, n);
        t.meshT = (float) clock;
        dyn = keep;
    }

    private static final float[] FACE_YAW = {0, (float) -Math.PI / 2, (float) Math.PI, (float) Math.PI / 2};
    private int[][] peds = new int[0][];
    private float pedT;

    /** Pedestais por perto, procurados de tempos em tempos. */
    private int[][] pedestals(Game g, int px, int pz) {
        if (clock < pedT && pedT - clock < 2) return peds;
        pedT = clock + 1;
        java.util.ArrayList<int[]> l = new java.util.ArrayList<int[]>();
        int py = (int) Math.floor(g.p.y);
        for (int x = px - 18; x <= px + 18; x++) for (int z = pz - 18; z <= pz + 18; z++) for (int y = Math.max(0, py - 6); y < Math.min(Chunk.H, py + 8); y++)
            if (g.world.peek(x, y, z) == Blocks.PEDESTAL) l.add(new int[]{x, y, z});
        return peds = l.toArray(new int[0][]);
    }

    /** Viga de secao quadrada entre dois pontos quaisquer. */
    private int beam(int n, double x1, double y1, double z1, double x2, double y2, double z2, double th, int tile, float lt) {
        double dx = x2 - x1, dy = y2 - y1, dz = z2 - z1, h = Math.sqrt(dx * dx + dz * dz), len = Math.sqrt(h * h + dy * dy) + 1e-9;
        double sx = h < 1e-6 ? 1 : -dz / h, sz = h < 1e-6 ? 0 : dx / h; // lado, sempre horizontal
        dx /= len; dy /= len; dz /= len;
        double ux = -sz * dy, uy = sz * dx - sx * dz, uz = sx * dy; // "cima" da viga
        float[] pt = pts;
        float u = (tile % Tex.PER_ROW) * Tex.INV, v = (tile / Tex.PER_ROW) * Tex.INV, e = Tex.INV * 0.1f;
        for (int k = 0; k < 4; k++) {
            double nx = k == 0 ? ux : k == 1 ? sx : k == 2 ? -ux : -sx, ny = k == 0 ? uy : k == 1 ? 0 : k == 2 ? -uy : 0, nz = k == 0 ? uz : k == 1 ? sz : k == 2 ? -uz : -sz;
            // t = d x n: os quatro cantos ficam em sentido anti-horario vistos de fora
            double tx = dy * nz - dz * ny, ty = dz * nx - dx * nz, tz = dx * ny - dy * nx;
            for (int q = 0; q < 4; q++) {
                double s = q == 0 || q == 3 ? -th : th;
                boolean far = q == 1 || q == 0 ? false : true;
                pt[q * 3] = (float) ((far ? x2 : x1) + nx * th + tx * s);
                pt[q * 3 + 1] = (float) ((far ? y2 : y1) + ny * th + ty * s);
                pt[q * 3 + 2] = (float) ((far ? z2 : z1) + nz * th + tz * s);
            }
            // cruzamento (p1-p0) x (p2-p0) deve apontar para fora; senao inverte
            double ax = pt[3] - pt[0], ay = pt[4] - pt[1], az = pt[5] - pt[2], bx = pt[6] - pt[0], by = pt[7] - pt[1], bz = pt[8] - pt[2];
            if ((ay * bz - az * by) * nx + (az * bx - ax * bz) * ny + (ax * by - ay * bx) * nz < 0)
                for (int c = 0; c < 3; c++) { float m = pt[3 + c]; pt[3 + c] = pt[9 + c]; pt[9 + c] = m; }
            n = Mesher.quadPts(dyn, n, pt, u + e, v + e, u + Tex.INV - e, v + Tex.INV - e, k == 0 ? 1f : k == 2 ? 0.6f : 0.8f, lt);
        }
        return n;
    }

    private int bone(int n, double ox, double oy, double oz, float yaw, double x0, double y0, double z0, double x1, double y1, double z1, float lt) {
        return Mesher.box(dyn, n, ox, oy, oz, yaw, (float) x0, (float) y0, (float) z0, (float) x1, (float) y1, (float) z1, Tex.BONE, Tex.BONE, 1.05f, lt);
    }

    /** Dinossauros do museu: 0 Pescocudo, 1 Tres-Pontas, 2 Asa-Longa; so as pecas ja achadas. */
    private int skeleton(int n, double ox, double oy, double oz, float yaw, int kind, int parts, float lt) {
        boolean head = (parts & 1) != 0, ribs = (parts & 2) != 0, tail = (parts & 4) != 0;
        double up = kind == 2 ? 0.75 : 0.5;
        if (ribs) {
            n = bone(n, ox, oy, oz, yaw, -0.04, up + 0.3, -0.45, 0.04, up + 0.38, 0.45, lt);
            for (int i = 0; i < 5; i++) for (int s = -1; s <= 1; s += 2) {
                double z = -0.36 + i * 0.17, d = 0.2 - Math.abs(i - 2) * 0.03;
                n = bone(n, ox, oy, oz, yaw, s > 0 ? 0.03 : -d, up + 0.26, z, s > 0 ? d : -0.03, up + 0.31, z + 0.05, lt);
                n = bone(n, ox, oy, oz, yaw, s * d - 0.025, up, z, s * d + 0.025, up + 0.3, z + 0.05, lt);
            }
            for (int i = 0; i < 4; i++) {
                double x = (i & 1) == 0 ? -0.2 : 0.15, z = i < 2 ? -0.35 : 0.3;
                if (kind == 2 && i < 2) { // asas abertas
                    double s = i == 0 ? -1 : 1;
                    for (int k = 0; k < 4; k++) n = bone(n, ox, oy, oz, yaw, s > 0 ? 0.15 + k * 0.25 : -0.4 - k * 0.25, up + 0.3 + k * 0.07, -0.3 + k * 0.05, s > 0 ? 0.42 + k * 0.25 : -0.13 - k * 0.25, up + 0.36 + k * 0.07, -0.24 + k * 0.05, lt);
                    continue;
                }
                n = bone(n, ox, oy, oz, yaw, x, 0, z, x + 0.06, up + 0.1, z + 0.06, lt);
                n = bone(n, ox, oy, oz, yaw, x - 0.02, 0, z - 0.1, x + 0.08, 0.05, z + 0.07, lt);
            }
        }
        if (tail) {
            n = bone(n, ox, oy, oz, yaw, -0.04, up - 0.02, 0.28, 0.04, up + 0.3, 0.36, lt);
            for (int i = 0; i < 5; i++) n = bone(n, ox, oy, oz, yaw, -0.045 + i * 0.006, up + 0.28 - i * 0.07, 0.42 + i * 0.16, 0.045 - i * 0.006, up + 0.36 - i * 0.07, 0.56 + i * 0.16, lt);
        }
        if (head) {
            double hy = up + 0.35, hz = -0.5;
            if (kind == 0) for (int i = 0; i < 6; i++) { // pescoco comprido
                n = bone(n, ox, oy, oz, yaw, -0.04, hy, hz - 0.05, 0.04, hy + 0.17, hz + 0.05, lt);
                hy += 0.17;
                hz -= 0.05;
            }
            double w = kind == 1 ? 0.2 : 0.12;
            n = bone(n, ox, oy, oz, yaw, -w, hy, hz - 0.3, w, hy + 0.2, hz, lt);
            n = bone(n, ox, oy, oz, yaw, -w * 0.8, hy - 0.08, hz - 0.3, w * 0.8, hy - 0.03, hz - 0.02, lt);
            for (int s = -1; s <= 1; s += 2) n = Mesher.box(dyn, n, ox, oy, oz, yaw, (float) (s * w - 0.02), (float) hy + 0.08f, (float) hz - 0.17f, (float) (s * w + 0.02), (float) hy + 0.15f, (float) hz - 0.09f, Tex.C_BLACK, Tex.C_BLACK, 1f, lt);
            if (kind == 1) {
                n = bone(n, ox, oy, oz, yaw, -0.34, hy, hz, 0.34, hy + 0.42, hz + 0.05, lt);
                for (int s = -1; s <= 1; s += 2) n = bone(n, ox, oy, oz, yaw, s * 0.12 - 0.025, hy + 0.2, hz - 0.4, s * 0.12 + 0.025, hy + 0.25, hz - 0.1, lt);
                n = bone(n, ox, oy, oz, yaw, -0.025, hy + 0.1, hz - 0.42, 0.025, hy + 0.22, hz - 0.3, lt);
            }
            if (kind == 2) {
                n = bone(n, ox, oy, oz, yaw, -0.04, hy + 0.02, hz - 0.62, 0.04, hy + 0.09, hz - 0.3, lt);
                n = bone(n, ox, oy, oz, yaw, -0.03, hy + 0.15, hz, 0.03, hy + 0.24, hz + 0.28, lt);
            }
        }
        return n;
    }

    private int extras40(Game g, int n, double cx, double cy, double cz) {
        int per = 6 * 4 * Mesher.FLOATS;
        for (int i = 0; i < g.mobs.size(); i++) {
            Mob m = g.mobs.get(i);
            if (m.leash < 0 || (m.leash < 2 && m.leash >= g.players)) continue;
            double x = m.leashX, y = m.leashY, z = m.leashZ;
            if (m.leash < 2) {
                Entity e = g.playerEntity(m.leash);
                x = e.x + Math.cos(e.yaw) * 0.3; y = e.y + 1.0; z = e.z - Math.sin(e.yaw) * 0.3;
            }
            double hx = m.x, hy = m.y + m.h * 0.75, hz = m.z;
            float lt = lightAt(g, hx, hy, hz);
            n = ensureDyn(n, per * 10);
            for (int k = 0; k <= 9; k++) {
                double t = k / 9.0, sag = Math.sin(t * Math.PI) * 0.35;
                n = Mesher.box(dyn, n, x + (hx - x) * t - cx, y + (hy - y) * t - sag - cy, z + (hz - z) * t - cz,
                        (float) Math.atan2(hx - x, hz - z), -0.03f, -0.03f, -0.13f, 0.03f, 0.03f, 0.13f, Tex.ROPE, Tex.ROPE, 1f, lt);
            }
        }
        n = extras42(g, n, cx, cy, cz);
        n = extras44(g, n, cx, cy, cz);
        n = trials(g, n, cx, cy, cz);
        MiniGames mg = g.mini;
        double[][] pts = mg.pts;
        if (!mg.on() || pts == null) return n;
        if (mg.kind >= MiniGames.HIDE) {
            n = ensureDyn(n, per * 24);
            for (int i = 0; i < pts.length; i++) {
                double x = pts[i][0] - cx, y = pts[i][1] - cy, z = pts[i][2] - cz;
                int col = Tex.WOOL0 + (i == 0 ? 2 : 5);
                if (mg.kind == MiniGames.FLAG) {
                    n = Mesher.box(dyn, n, x, y, z, 0, -0.9f, 0.01f, -0.9f, 0.9f, 0.06f, 0.9f, col, col, 1.2f, 15 * 16);
                    if (!mg.extra.carry[1 - i]) n = flag(n, x, y, z, col);
                    else {
                        Entity e = g.playerEntity(1 - i);
                        n = flag(n, e.x - cx, e.y + (g.cur == 1 - i ? 2.3 : 1.7) - cy, e.z - cz, col);
                    }
                } else if (mg.kind == MiniGames.PETS) {
                    float yaw = g.p.yaw;
                    yaw = (float) Math.atan2(mg.startPos(0)[0] - pts[i][0], mg.startPos(0)[2] - pts[i][2]);
                    for (int k = -4; k < 4; k++) {
                        int t = (k & 1) == 0 ? Tex.C_WHITE : Tex.C_BLACK;
                        n = Mesher.box(dyn, n, x, y, z, yaw, k * 0.8f, 3f, -0.1f, k * 0.8f + 0.8f, 3.8f, 0.1f, t, t, 1.3f, 15 * 16);
                    }
                    n = Mesher.box(dyn, n, x, y, z, yaw, -3.4f, 0, -0.1f, -3.2f, 3.8f, 0.1f, Tex.C_RED, Tex.C_RED, 1.3f, 15 * 16);
                    n = Mesher.box(dyn, n, x, y, z, yaw, 3.2f, 0, -0.1f, 3.4f, 3.8f, 0.1f, Tex.C_RED, Tex.C_RED, 1.3f, 15 * 16);
                } else if (mg.kind == MiniGames.BUILD) {
                    float r = MiniExtra.PLOT + 0.5f;
                    for (int k = 0; k < 4; k++) {
                        float px = (k & 1) == 0 ? -r : r, pz = k < 2 ? -r : r;
                        n = Mesher.box(dyn, n, x, y, z, 0, px - 0.08f, 0, pz - 0.08f, px + 0.08f, 2.2f, pz + 0.08f, col, col, 1.3f, 15 * 16);
                        if (k < 2) {
                            n = Mesher.box(dyn, n, x, y, z, 0, -r, 0.02f, (k == 0 ? -r : r) - 0.05f, r, 0.1f, (k == 0 ? -r : r) + 0.05f, col, col, 1.3f, 15 * 16);
                            n = Mesher.box(dyn, n, x, y, z, 0, (k == 0 ? -r : r) - 0.05f, 0.02f, -r, (k == 0 ? -r : r) + 0.05f, 0.1f, r, col, col, 1.3f, 15 * 16);
                        }
                    }
                }
            }
            return n;
        }
        n = ensureDyn(n, per * 4 * pts.length);
        for (int i = 0; i < pts.length; i++) {
            double x = pts[i][0] - cx, y = pts[i][1] - cy, z = pts[i][2] - cz;
            if (mg.kind == MiniGames.RACE) {
                boolean now = i == mg.score[g.cur];
                if (i < mg.score[g.cur]) continue;
                int t = now ? Tex.C_YELLOW : Tex.C_WHITE;
                float yaw = (float) Math.atan2(x, z), br = now ? 1.7f : 1f;
                n = Mesher.box(dyn, n, x, y, z, yaw, -2.2f, 0, -0.15f, -1.9f, 3.6f, 0.15f, t, t, br, 15 * 16);
                n = Mesher.box(dyn, n, x, y, z, yaw, 1.9f, 0, -0.15f, 2.2f, 3.6f, 0.15f, t, t, br, 15 * 16);
                n = Mesher.box(dyn, n, x, y, z, yaw, -2.2f, 3.6f, -0.15f, 2.2f, 4.1f, 0.15f, t, t, br, 15 * 16);
                if (now) n = Mesher.box(dyn, n, x, y, z, yaw, -0.08f, 4.1f, -0.08f, 0.08f, 24f, 0.08f, t, t, br, 15 * 16);
            } else if (mg.kind == MiniGames.TREASURE && !mg.found[i] && x * x + z * z < 36) {
                float bob = (float) Math.sin(clock * 3) * 0.05f;
                n = Mesher.box(dyn, n, x, y + 0.1 + bob, z, (float) clock, -0.3f, 0, -0.3f, 0.3f, 0.5f, 0.3f, Tex.PLANKS, Tex.PLANKS, 1f, 15 * 16);
                n = Mesher.box(dyn, n, x, y + 0.1 + bob, z, (float) clock, -0.32f, 0.3f, -0.32f, 0.32f, 0.36f, 0.32f, Tex.C_YELLOW, Tex.C_YELLOW, 1.7f, 15 * 16);
            }
        }
        return n;
    }

    /** 4.6: argolas da corrida de balao e cristal da defesa. */
    private int trials(Game g, int n, double cx, double cy, double cz) {
        Trials t = g.trials;
        int per = 6 * 4 * Mesher.FLOATS;
        if (t.kind == Trials.RINGS) {
            for (int i = t.next[g.cur]; i < t.pts.length && i < t.next[g.cur] + 4; i++) {
                double[] q = t.pts[i], o = i > 0 ? t.pts[i - 1] : null;
                boolean now = i == t.next[g.cur];
                // de frente para quem chega
                double ax = o == null ? q[0] - g.p.x : q[0] - o[0], az = o == null ? q[2] - g.p.z : q[2] - o[2];
                float yaw = (float) Math.atan2(ax, az), cs = (float) Math.cos(yaw), sn = (float) Math.sin(yaw), b = now ? 1.9f : 1.1f, w = now ? 0.34f : 0.24f;
                n = ensureDyn(n, per * 20);
                for (int k = 0; k < 20; k++) {
                    double a = k * Math.PI / 10 + (now ? clock * 0.6 : 0), h = Math.cos(a) * 3, v = Math.sin(a) * 3;
                    int tile = now ? (k & 1) == 0 ? Tex.C_YELLOW : Tex.C_RED : Tex.C_WHITE;
                    n = Mesher.box(dyn, n, q[0] + cs * h - cx, q[1] + v - cy, q[2] - sn * h - cz, yaw, -w, -w, -w, w, w, w, tile, tile, b, 15 * 16);
                }
            }
        } else if (t.kind == Trials.DEFENCE) {
            double x = t.cx - cx, y = t.cy - cy, z = t.cz - cz;
            float bob = (float) Math.sin(clock * 2) * 0.08f, r = clock * 0.9f;
            int c = t.hitT > 0 ? Tex.C_RED : t.hp < 35 ? Tex.SKY_BAND + 1 : Tex.SKY_BAND + 4;
            n = ensureDyn(n, per * 16);
            n = Mesher.box(dyn, n, x, y, z, 0, -0.55f, 0.01f, -0.55f, 0.55f, 0.22f, 0.55f, Tex.STONE, Tex.STONE, 1f, 15 * 16);
            n = Mesher.box(dyn, n, x, y + 0.55 + bob, z, r, -0.16f, 0, -0.16f, 0.16f, 0.25f, 0.16f, c, c, 1.7f, 15 * 16);
            n = Mesher.box(dyn, n, x, y + 0.8 + bob, z, r, -0.32f, 0, -0.32f, 0.32f, 0.8f, 0.32f, c, c, 1.9f, 15 * 16);
            n = Mesher.box(dyn, n, x, y + 1.6 + bob, z, r, -0.16f, 0, -0.16f, 0.16f, 0.25f, 0.16f, c, c, 1.7f, 15 * 16);
            for (int k = 0; k < 12; k++) {
                double a = k * Math.PI / 6 + clock * 0.3;
                n = Mesher.box(dyn, n, x + Math.cos(a) * 2, y + 0.02, z + Math.sin(a) * 2, (float) -a, -0.08f, 0, -0.25f, 0.08f, 0.05f, 0.25f, c, c, 1.6f, 15 * 16);
            }
        }
        return n;
    }

    private int flag(int n, double x, double y, double z, int col) {
        float w = (float) Math.sin(clock * 4) * 0.12f;
        n = Mesher.box(dyn, n, x, y, z, w, -0.05f, 0, -0.05f, 0.05f, 2.2f, 0.05f, Tex.LOG_SIDE, Tex.LOG_SIDE, 1.2f, 15 * 16);
        return Mesher.box(dyn, n, x, y, z, w, 0.05f, 1.4f, -0.03f, 1.05f, 2.15f, 0.03f, col, col, 1.3f, 15 * 16);
    }

    /** Arestas de uma caixa, em linhas luminosas. */
    private int frame(int n, float x0, float y0, float z0, float x1, float y1, float z1, int tile) {
        n = ensureDyn(n, 24 * Mesher.FLOATS);
        float u = (tile % Tex.PER_ROW + 0.5f) * Tex.INV, v = (tile / Tex.PER_ROW + 0.5f) * Tex.INV;
        for (int k = 0; k < 4; k++) {
            float yy = (k & 1) == 0 ? y0 : y1, zz = (k & 2) == 0 ? z0 : z1, xx = (k & 1) == 0 ? x0 : x1;
            n = Mesher.vtx(dyn, n, x0, yy, zz, u, v, 1.6f, 15 * 16);
            n = Mesher.vtx(dyn, n, x1, yy, zz, u, v, 1.6f, 15 * 16);
            n = Mesher.vtx(dyn, n, xx, y0, zz, u, v, 1.6f, 15 * 16);
            n = Mesher.vtx(dyn, n, xx, y1, zz, u, v, 1.6f, 15 * 16);
            float y2 = (k & 2) == 0 ? y0 : y1;
            n = Mesher.vtx(dyn, n, xx, y2, z0, u, v, 1.6f, 15 * 16);
            n = Mesher.vtx(dyn, n, xx, y2, z1, u, v, 1.6f, 15 * 16);
        }
        return n;
    }

    private int outline(Game g, int n, double cx, double cy, double cz) {
        float e = 0.004f;
        int nb = Shapes.boxes(g.hit.block, g.hit.meta, obox);
        float u = (Tex.WHITE % Tex.PER_ROW) * Tex.INV + 0.03f, v = (Tex.WHITE / Tex.PER_ROW) * Tex.INV + 0.03f;
        int[] edges = {0, 1, 1, 2, 2, 3, 3, 0, 4, 5, 5, 6, 6, 7, 7, 4, 0, 4, 1, 5, 2, 6, 3, 7};
        for (int b = 0; b < nb; b += 6) {
            float x0 = (float) (g.hit.x - cx) + obox[b] - e, y0 = (float) (g.hit.y - cy) + obox[b + 1] - e;
            float z0 = (float) (g.hit.z - cz) + obox[b + 2] - e;
            float x1 = (float) (g.hit.x - cx) + obox[b + 3] + e, y1 = (float) (g.hit.y - cy) + obox[b + 4] + e;
            float z1 = (float) (g.hit.z - cz) + obox[b + 5] + e;
            float[][] p = {{x0, y0, z0}, {x1, y0, z0}, {x1, y0, z1}, {x0, y0, z1}, {x0, y1, z0}, {x1, y1, z0}, {x1, y1, z1}, {x0, y1, z1}};
            for (int i = 0; i < edges.length; i++) {
                float[] q = p[edges[i]];
                dyn[n++] = q[0];
                dyn[n++] = q[1];
                dyn[n++] = q[2];
                dyn[n++] = u;
                dyn[n++] = v;
                dyn[n++] = 0f;
                dyn[n++] = 0f;
            }
        }
        return n;
    }

    private static float lerp(float a, float b, float t) {
        if (t < 0) t = 0;
        if (t > 1) t = 1;
        return a + (b - a) * t;
    }
}
