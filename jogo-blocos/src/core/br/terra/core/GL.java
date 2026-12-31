package br.terra.core;

import java.nio.ByteBuffer;

/** Subconjunto do OpenGL ES 2.0 usado pelo jogo (Android e teste no PC implementam). */
public interface GL {
    int TRIANGLES = 4, LINES = 1, UNSIGNED_SHORT = 0x1403, FLOAT = 0x1406, UNSIGNED_BYTE = 0x1401;
    int ARRAY_BUFFER = 0x8892, ELEMENT_ARRAY_BUFFER = 0x8893, STATIC_DRAW = 0x88E4, STREAM_DRAW = 0x88E0;
    int TEXTURE_2D = 0x0DE1, RGBA = 0x1908, TEXTURE_MIN_FILTER = 0x2801, TEXTURE_MAG_FILTER = 0x2800,
            NEAREST = 0x2600, NEAREST_MIPMAP_LINEAR = 0x2702, TEXTURE_WRAP_S = 0x2802, TEXTURE_WRAP_T = 0x2803, CLAMP_TO_EDGE = 0x812F, REPEAT = 0x2901, TEXTURE0 = 0x84C0;
    int DEPTH_TEST = 0x0B71, CULL_FACE = 0x0B44, BLEND = 0x0BE2, SRC_ALPHA = 0x0302, ONE_MINUS_SRC_ALPHA = 0x0303;
    int SCISSOR_TEST = 0x0C11;
    int COLOR_BUFFER_BIT = 0x4000, DEPTH_BUFFER_BIT = 0x100, BACK = 0x405;
    int VERTEX_SHADER = 0x8B31, FRAGMENT_SHADER = 0x8B30;

    int createShader(int type, String src); // compila; lanca RuntimeException com o log se falhar
    int createProgram(int vs, int fs, String[] attribs);
    void useProgram(int p);
    int getUniformLocation(int p, String name);
    void uniformMatrix4fv(int loc, float[] m);
    void uniform3f(int loc, float a, float b, float c);
    void uniform4f(int loc, float a, float b, float c, float d);
    void uniform2f(int loc, float a, float b);
    void uniform1f(int loc, float a);
    void uniform1i(int loc, int a);
    int genBuffer();
    void deleteBuffer(int b);
    void bindBuffer(int target, int b);
    void bufferData(int target, ByteBuffer data, int size, int usage);
    void vertexAttribPointer(int idx, int size, int type, boolean norm, int stride, int offset);
    void enableVertexAttribArray(int idx);
    void drawElements(int mode, int count, int type, int offset);
    void drawArrays(int mode, int first, int count);
    int genTexture();
    void bindTexture(int target, int t);
    void activeTexture(int unit);
    void texParameteri(int target, int pname, int v);
    void texImage2D(int level, int w, int h, ByteBuffer rgba);
    void enable(int cap);
    void disable(int cap);
    void blendFunc(int s, int d);
    void depthMask(boolean m);
    void clearColor(float r, float g, float b, float a);
    void clear(int bits);
    void viewport(int x, int y, int w, int h);
    void scissor(int x, int y, int w, int h);
    void cullFace(int mode);
    int getError();
    /** Le a imagem ja desenhada (RGBA, de baixo para cima). */
    void readPixels(int w, int h, ByteBuffer out);
}
