package br.reino.core;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;

/**
 * Desenha sprites do atlas em lote (OpenGL ES 2.0). Coordenadas virtuais: 240 de altura,
 * largura conforme a proporcao da tela; y cresce para baixo.
 */
public final class Batch {
    /** Altura virtual da tela: 240 nos menus; menor no jogo (camera mais perto). */
    public static float VH = 240;
    public static final float UI_VH = 240, PLAY_VH = 180;
    private int curW = 1280, curH = 720;
    private static final int MAXQ = 4096, FLOATS = 8;
    private final GL gl;
    private int prog, uMat, tex, vbo, ibo;
    private final float[] buf = new float[MAXQ * 4 * FLOATS];
    private int quads;
    private ByteBuffer bytes;
    private FloatBuffer floats;
    public float vw = 426.6667f;
    private final float[] mat = new float[16];
    private float inv = 1f / Art.SIZE;
    public int drawCalls;

    public Batch(GL gl) { this.gl = gl; }

    private static final String VS = "attribute vec2 aPos; attribute vec2 aUv; attribute vec4 aCol;\n"
            + "uniform mat4 uMat; varying vec2 vUv; varying vec4 vCol;\n"
            + "void main(){ vUv = aUv; vCol = aCol; gl_Position = uMat * vec4(aPos, 0.0, 1.0); }";
    private static final String FS = "precision mediump float; uniform sampler2D uTex; varying vec2 vUv; varying vec4 vCol;\n"
            + "void main(){ vec4 c = texture2D(uTex, vUv) * vCol; if (c.a < 0.01) discard; gl_FragColor = c; }";

    public void init(byte[] atlasRgba) {
        int vs = gl.createShader(GL.VERTEX_SHADER, VS), fs = gl.createShader(GL.FRAGMENT_SHADER, FS);
        prog = gl.createProgram(vs, fs, new String[]{"aPos", "aUv", "aCol"});
        uMat = gl.getUniformLocation(prog, "uMat");
        tex = gl.genTexture();
        gl.activeTexture(GL.TEXTURE0);
        gl.bindTexture(GL.TEXTURE_2D, tex);
        gl.texParameteri(GL.TEXTURE_2D, GL.TEXTURE_MIN_FILTER, GL.NEAREST);
        gl.texParameteri(GL.TEXTURE_2D, GL.TEXTURE_MAG_FILTER, GL.NEAREST);
        gl.texParameteri(GL.TEXTURE_2D, GL.TEXTURE_WRAP_S, GL.CLAMP_TO_EDGE);
        gl.texParameteri(GL.TEXTURE_2D, GL.TEXTURE_WRAP_T, GL.CLAMP_TO_EDGE);
        ByteBuffer img = ByteBuffer.allocateDirect(atlasRgba.length).order(ByteOrder.nativeOrder());
        img.put(atlasRgba).position(0);
        gl.texImage2D(0, Art.SIZE, Art.SIZE, img);
        ByteBuffer idx = ByteBuffer.allocateDirect(MAXQ * 6 * 2).order(ByteOrder.nativeOrder());
        for (int q = 0; q < MAXQ; q++) {
            short b = (short) (q * 4);
            idx.putShort(b).putShort((short) (b + 1)).putShort((short) (b + 2));
            idx.putShort(b).putShort((short) (b + 2)).putShort((short) (b + 3));
        }
        idx.position(0);
        ibo = gl.genBuffer();
        gl.bindBuffer(GL.ELEMENT_ARRAY_BUFFER, ibo);
        gl.bufferData(GL.ELEMENT_ARRAY_BUFFER, idx, MAXQ * 6 * 2, GL.STATIC_DRAW);
        vbo = gl.genBuffer();
        bytes = ByteBuffer.allocateDirect(buf.length * 4).order(ByteOrder.nativeOrder());
        floats = bytes.asFloatBuffer();
    }

    /** Comeca um quadro: tela de w x h pixels reais. */
    public void begin(int w, int h) {
        curW = w;
        curH = h;
        VH = UI_VH;
        vw = VH * w / (float) h;
        gl.viewport(0, 0, w, h);
        gl.disable(GL.DEPTH_TEST);
        gl.disable(GL.CULL_FACE);
        gl.enable(GL.BLEND);
        gl.blendFunc(GL.SRC_ALPHA, GL.ONE_MINUS_SRC_ALPHA);
        gl.useProgram(prog);
        gl.activeTexture(GL.TEXTURE0);
        gl.bindTexture(GL.TEXTURE_2D, tex);
        for (int i = 0; i < 16; i++) mat[i] = 0;
        mat[0] = 2f / vw;
        mat[5] = -2f / VH;
        mat[10] = 1;
        mat[12] = -1;
        mat[13] = 1;
        mat[15] = 1;
        gl.uniformMatrix4fv(uMat, mat);
        quads = 0;
        drawCalls = 0;
    }

    /** Troca a altura virtual no meio do quadro (desenha o que ja foi enfileirado antes). */
    public void setView(float vh) {
        flush();
        VH = vh;
        vw = VH * curW / (float) curH;
        mat[0] = 2f / vw;
        mat[5] = -2f / VH;
        gl.uniformMatrix4fv(uMat, mat);
    }

    public void flush() {
        if (quads == 0) return;
        floats.position(0);
        floats.put(buf, 0, quads * 4 * FLOATS);
        bytes.position(0);
        gl.bindBuffer(GL.ARRAY_BUFFER, vbo);
        gl.bufferData(GL.ARRAY_BUFFER, bytes, quads * 4 * FLOATS * 4, GL.STREAM_DRAW);
        gl.bindBuffer(GL.ELEMENT_ARRAY_BUFFER, ibo);
        int stride = FLOATS * 4;
        gl.vertexAttribPointer(0, 2, GL.FLOAT, false, stride, 0);
        gl.vertexAttribPointer(1, 2, GL.FLOAT, false, stride, 8);
        gl.vertexAttribPointer(2, 4, GL.FLOAT, false, stride, 16);
        gl.enableVertexAttribArray(0);
        gl.enableVertexAttribArray(1);
        gl.enableVertexAttribArray(2);
        gl.drawElements(GL.TRIANGLES, quads * 6, GL.UNSIGNED_SHORT, 0);
        drawCalls++;
        quads = 0;
    }

    private void vtx(int o, float x, float y, float u, float v, float r, float g, float b, float a) {
        buf[o] = x;
        buf[o + 1] = y;
        buf[o + 2] = u;
        buf[o + 3] = v;
        buf[o + 4] = r;
        buf[o + 5] = g;
        buf[o + 6] = b;
        buf[o + 7] = a;
    }

    /** Quadrilatero com a regiao (u0..u1, v0..v1) do atlas e cores no topo/base. */
    private static final float E = 0.02f;

    private void quad(float x, float y, float w, float h, float u0, float v0, float u1, float v1, int cTop, int cBottom) {
        if (quads >= MAXQ) flush();
        float ra = ((cTop >> 16) & 255) / 255f, ga = ((cTop >> 8) & 255) / 255f, ba = (cTop & 255) / 255f, aa = (cTop >>> 24) / 255f;
        float rb = ((cBottom >> 16) & 255) / 255f, gb = ((cBottom >> 8) & 255) / 255f, bb = (cBottom & 255) / 255f, ab = (cBottom >>> 24) / 255f;
        int o = quads * 4 * FLOATS;
        vtx(o, x, y, u0, v0, ra, ga, ba, aa);
        vtx(o + FLOATS, x + w, y, u1, v0, ra, ga, ba, aa);
        vtx(o + FLOATS * 2, x + w, y + h, u1, v1, rb, gb, bb, ab);
        vtx(o + FLOATS * 3, x, y + h, u0, v1, rb, gb, bb, ab);
        quads++;
    }

    public void draw(int id, float x, float y) { draw(id, x, y, false, false, 0xFFFFFFFF); }

    public void draw(int id, float x, float y, boolean flipX, int color) { draw(id, x, y, flipX, false, color); }

    public void draw(int id, float x, float y, boolean flipX, boolean flipY, int color) {
        drawScaled(id, x, y, Art.dw(id), Art.dh(id), flipX, flipY, color);
    }

    public void drawScaled(int id, float x, float y, float w, float h, boolean flipX, boolean flipY, int color) {
        // recuo minimo para nao pegar o texel vizinho do atlas (frestas entre blocos)
        float u0 = (Art.rx[id] + E) * inv, v0 = (Art.ry[id] + E) * inv;
        float u1 = (Art.rx[id] + Art.rw[id] - E) * inv, v1 = (Art.ry[id] + Art.rh[id] - E) * inv;
        if (flipX) { float t = u0; u0 = u1; u1 = t; }
        if (flipY) { float t = v0; v0 = v1; v1 = t; }
        quad(x, y, w, h, u0, v0, u1, v1, color, color);
    }

    /** Desenha so uma parte (sx,sy,sw,sh) da regiao. */
    public void drawPart(int id, float x, float y, int sx, int sy, int sw, int sh, int color) {
        float u0 = (Art.rx[id] + sx + E) * inv, v0 = (Art.ry[id] + sy + E) * inv;
        float u1 = (Art.rx[id] + sx + sw - E) * inv, v1 = (Art.ry[id] + sy + sh - E) * inv;
        quad(x, y, sw, sh, u0, v0, u1, v1, color, color);
    }

    private float wu() { return (Art.rx[Art.WHITE] + 2) * inv; }

    private float wv() { return (Art.ry[Art.WHITE] + 2) * inv; }

    public void rect(float x, float y, float w, float h, int color) {
        float u = wu(), v = wv();
        quad(x, y, w, h, u, v, u, v, color, color);
    }

    public void grad(float x, float y, float w, float h, int top, int bottom) {
        float u = wu(), v = wv();
        quad(x, y, w, h, u, v, u, v, top, bottom);
    }

    // ------------------------------------------------------------------ texto
    public static float textWidth(String s, float scale) { return s.length() * Art.GW * scale; }

    public void text(String s, float x, float y, float scale, int color) {
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c != ' ') {
                int g = Art.glyphFor(c);
                if (g > 0) drawScaled(g, x, y, Art.GW * scale, Art.GH * scale, false, false, color);
            }
            x += Art.GW * scale;
        }
    }

    /** Texto com sombra escura (legivel sobre qualquer fundo). */
    public void textShadow(String s, float x, float y, float scale, int color) {
        float d = Math.max(1, scale);
        text(s, x + d, y + d, scale, 0xC0000000);
        text(s, x, y, scale, color);
    }

    public void textCenter(String s, float cx, float y, float scale, int color) {
        textShadow(s, Math.round(cx - textWidth(s, scale) / 2), y, scale, color);
    }
}
