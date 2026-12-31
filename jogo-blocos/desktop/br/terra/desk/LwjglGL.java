package br.terra.desk;

import br.terra.core.GL;
import java.nio.ByteBuffer;
import static org.lwjgl.opengles.GLES20.*;

/** Implementacao do GL do jogo sobre LWJGL (OpenGL ES 2.0 via Mesa) para testes no PC. */
public final class LwjglGL implements GL {
    public int createShader(int type, String src) {
        int s = glCreateShader(type);
        glShaderSource(s, src);
        glCompileShader(s);
        if (glGetShaderi(s, GL_COMPILE_STATUS) == 0) throw new RuntimeException("shader: " + glGetShaderInfoLog(s));
        return s;
    }

    public int createProgram(int vs, int fs, String[] attribs) {
        int p = glCreateProgram();
        glAttachShader(p, vs);
        glAttachShader(p, fs);
        for (int i = 0; i < attribs.length; i++) glBindAttribLocation(p, i, attribs[i]);
        glLinkProgram(p);
        if (glGetProgrami(p, GL_LINK_STATUS) == 0) throw new RuntimeException("link: " + glGetProgramInfoLog(p));
        return p;
    }

    public void useProgram(int p) { glUseProgram(p); }
    public int getUniformLocation(int p, String name) { return glGetUniformLocation(p, name); }
    public void uniformMatrix4fv(int loc, float[] m) { glUniformMatrix4fv(loc, false, m); }
    public void uniform3f(int loc, float a, float b, float c) { glUniform3f(loc, a, b, c); }
    public void uniform4f(int loc, float a, float b, float c, float d) { glUniform4f(loc, a, b, c, d); }
    public void uniform2f(int loc, float a, float b) { glUniform2f(loc, a, b); }
    public void uniform1f(int loc, float a) { glUniform1f(loc, a); }
    public void uniform1i(int loc, int a) { glUniform1i(loc, a); }
    public int genBuffer() { return glGenBuffers(); }
    public void deleteBuffer(int b) { glDeleteBuffers(b); }
    public void bindBuffer(int target, int b) { glBindBuffer(target, b); }

    public void bufferData(int target, ByteBuffer data, int size, int usage) {
        ByteBuffer d = data.duplicate();
        d.position(0);
        d.limit(size);
        glBufferData(target, d, usage);
    }

    public void vertexAttribPointer(int idx, int size, int type, boolean norm, int stride, int offset) {
        glVertexAttribPointer(idx, size, type, norm, stride, offset);
    }

    public void enableVertexAttribArray(int idx) { glEnableVertexAttribArray(idx); }
    public void drawElements(int mode, int count, int type, int offset) { glDrawElements(mode, count, type, offset); }
    public void drawArrays(int mode, int first, int count) { glDrawArrays(mode, first, count); }
    public int genTexture() { return glGenTextures(); }
    public void bindTexture(int target, int t) { glBindTexture(target, t); }
    public void activeTexture(int unit) { glActiveTexture(unit); }
    public void texParameteri(int target, int pname, int v) { glTexParameteri(target, pname, v); }

    public void texImage2D(int level, int w, int h, ByteBuffer rgba) {
        rgba.position(0);
        glTexImage2D(GL_TEXTURE_2D, level, GL_RGBA, w, h, 0, GL_RGBA, GL_UNSIGNED_BYTE, rgba);
    }

    public void enable(int cap) { glEnable(cap); }
    public void disable(int cap) { glDisable(cap); }
    public void blendFunc(int s, int d) { glBlendFunc(s, d); }
    public void depthMask(boolean m) { glDepthMask(m); }
    public void clearColor(float r, float g, float b, float a) { glClearColor(r, g, b, a); }
    public void clear(int bits) { glClear(bits); }
    public void viewport(int x, int y, int w, int h) { glViewport(x, y, w, h); }
    public void scissor(int x, int y, int w, int h) { glScissor(x, y, w, h); }
    public void cullFace(int mode) { glCullFace(mode); }
    public int getError() { return glGetError(); }
    public void readPixels(int w, int h, ByteBuffer out) { glReadPixels(0, 0, w, h, GL_RGBA, GL_UNSIGNED_BYTE, out); }
}
