package br.terra.app;

import android.opengl.GLES20;
import br.terra.core.GL;
import java.nio.ByteBuffer;

/** Implementacao do GL do jogo sobre android.opengl.GLES20. */
final class AndroidGL implements GL {
    private final int[] tmp = new int[1];

    public int createShader(int type, String src) {
        int s = GLES20.glCreateShader(type);
        GLES20.glShaderSource(s, src);
        GLES20.glCompileShader(s);
        GLES20.glGetShaderiv(s, GLES20.GL_COMPILE_STATUS, tmp, 0);
        if (tmp[0] == 0) throw new RuntimeException("shader: " + GLES20.glGetShaderInfoLog(s));
        return s;
    }

    public int createProgram(int vs, int fs, String[] attribs) {
        int p = GLES20.glCreateProgram();
        GLES20.glAttachShader(p, vs);
        GLES20.glAttachShader(p, fs);
        for (int i = 0; i < attribs.length; i++) GLES20.glBindAttribLocation(p, i, attribs[i]);
        GLES20.glLinkProgram(p);
        GLES20.glGetProgramiv(p, GLES20.GL_LINK_STATUS, tmp, 0);
        if (tmp[0] == 0) throw new RuntimeException("link: " + GLES20.glGetProgramInfoLog(p));
        return p;
    }

    public void useProgram(int p) { GLES20.glUseProgram(p); }
    public int getUniformLocation(int p, String name) { return GLES20.glGetUniformLocation(p, name); }
    public void uniformMatrix4fv(int loc, float[] m) { GLES20.glUniformMatrix4fv(loc, 1, false, m, 0); }
    public void uniform3f(int loc, float a, float b, float c) { GLES20.glUniform3f(loc, a, b, c); }
    public void uniform4f(int loc, float a, float b, float c, float d) { GLES20.glUniform4f(loc, a, b, c, d); }
    public void uniform2f(int loc, float a, float b) { GLES20.glUniform2f(loc, a, b); }
    public void uniform1f(int loc, float a) { GLES20.glUniform1f(loc, a); }
    public void uniform1i(int loc, int a) { GLES20.glUniform1i(loc, a); }

    public int genBuffer() {
        GLES20.glGenBuffers(1, tmp, 0);
        return tmp[0];
    }

    public void deleteBuffer(int b) {
        tmp[0] = b;
        GLES20.glDeleteBuffers(1, tmp, 0);
    }

    public void bindBuffer(int target, int b) { GLES20.glBindBuffer(target, b); }

    public void bufferData(int target, ByteBuffer data, int size, int usage) {
        data.position(0);
        GLES20.glBufferData(target, size, data, usage);
    }

    public void vertexAttribPointer(int idx, int size, int type, boolean norm, int stride, int offset) {
        GLES20.glVertexAttribPointer(idx, size, type, norm, stride, offset);
    }

    public void enableVertexAttribArray(int idx) { GLES20.glEnableVertexAttribArray(idx); }
    public void drawElements(int mode, int count, int type, int offset) { GLES20.glDrawElements(mode, count, type, offset); }
    public void drawArrays(int mode, int first, int count) { GLES20.glDrawArrays(mode, first, count); }

    public int genTexture() {
        GLES20.glGenTextures(1, tmp, 0);
        return tmp[0];
    }

    public void bindTexture(int target, int t) { GLES20.glBindTexture(target, t); }
    public void activeTexture(int unit) { GLES20.glActiveTexture(unit); }
    public void texParameteri(int target, int pname, int v) { GLES20.glTexParameteri(target, pname, v); }

    public void texImage2D(int level, int w, int h, ByteBuffer rgba) {
        rgba.position(0);
        GLES20.glTexImage2D(GLES20.GL_TEXTURE_2D, level, GLES20.GL_RGBA, w, h, 0, GLES20.GL_RGBA, GLES20.GL_UNSIGNED_BYTE, rgba);
    }

    public void enable(int cap) { GLES20.glEnable(cap); }
    public void disable(int cap) { GLES20.glDisable(cap); }
    public void blendFunc(int s, int d) { GLES20.glBlendFunc(s, d); }
    public void depthMask(boolean m) { GLES20.glDepthMask(m); }
    public void clearColor(float r, float g, float b, float a) { GLES20.glClearColor(r, g, b, a); }
    public void clear(int bits) { GLES20.glClear(bits); }
    public void viewport(int x, int y, int w, int h) { GLES20.glViewport(x, y, w, h); }
    public void scissor(int x, int y, int w, int h) { GLES20.glScissor(x, y, w, h); }
    public void cullFace(int mode) { GLES20.glCullFace(mode); }
    public int getError() { return GLES20.glGetError(); }
    public void readPixels(int w, int h, ByteBuffer out) { GLES20.glReadPixels(0, 0, w, h, GLES20.GL_RGBA, GLES20.GL_UNSIGNED_BYTE, out); }
}
