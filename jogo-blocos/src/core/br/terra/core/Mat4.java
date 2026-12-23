package br.terra.core;

/** Matrizes 4x4 em ordem de coluna (padrao OpenGL). */
public final class Mat4 {
    public static void perspective(float[] m, float fovyRad, float aspect, float near, float far) {
        float f = (float) (1.0 / Math.tan(fovyRad / 2));
        for (int i = 0; i < 16; i++) m[i] = 0;
        m[0] = f / aspect;
        m[5] = f;
        m[10] = (far + near) / (near - far);
        m[11] = -1;
        m[14] = 2 * far * near / (near - far);
    }

    public static void rotX(float[] m, float a) {
        identity(m);
        float c = (float) Math.cos(a), s = (float) Math.sin(a);
        m[5] = c; m[6] = s; m[9] = -s; m[10] = c;
    }

    public static void rotY(float[] m, float a) {
        identity(m);
        float c = (float) Math.cos(a), s = (float) Math.sin(a);
        m[0] = c; m[2] = -s; m[8] = s; m[10] = c;
    }

    public static void rotZ(float[] m, float a) {
        identity(m);
        float c = (float) Math.cos(a), s = (float) Math.sin(a);
        m[0] = c; m[1] = s; m[4] = -s; m[5] = c;
    }

    public static void identity(float[] m) {
        for (int i = 0; i < 16; i++) m[i] = (i % 5 == 0) ? 1 : 0;
    }

    /** out = a * b (out pode ser outro array). */
    public static void mul(float[] out, float[] a, float[] b) {
        float[] r = new float[16];
        for (int c = 0; c < 4; c++)
            for (int row = 0; row < 4; row++) {
                float s = 0;
                for (int k = 0; k < 4; k++) s += a[k * 4 + row] * b[c * 4 + k];
                r[c * 4 + row] = s;
            }
        System.arraycopy(r, 0, out, 0, 16);
    }

    private Mat4() {}
}
