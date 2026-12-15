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
            "attribute vec3 aPos;\n" +
            "attribute vec2 aUv;\n" +
            "attribute float aShade;\n" +
            "varying vec2 vUv;\n" +
            "varying float vLight;\n" +
            "varying float vFog;\n" +
            "void main() {\n" +
            "  vec3 p = aPos + uOffset;\n" +
            "  gl_Position = uVP * vec4(p, 1.0);\n" +
            "  vUv = aUv;\n" +
            "  vLight = aShade > 1.5 ? 1.0 : aShade * uDay;\n" +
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
            "varying vec2 vUv;\n" +
            "varying float vLight;\n" +
            "varying float vFog;\n" +
            "void main() {\n" +
            "  vec4 t = texture2D(uTex, vUv);\n" +
            "  if (t.a < 0.5) discard;\n" +
            "  vec3 c = mix(t.rgb * vLight, uFogColor, vFog);\n" +
            "  gl_FragColor = vec4(c, uAlpha);\n" +
            "}\n";

    private static final int STRIDE = Mesher.FLOATS * 4;
    private static final int MAX_QUADS = 16384;

    private final GL gl;
    private int prog, uVP, uOffset, uDay, uFogStart, uFogEnd, uFogColor, uAlpha, uTex;
    private int tex, ibo, dynVbo;
    private ByteBuffer scratch = ByteBuffer.allocateDirect(1 << 20).order(ByteOrder.nativeOrder());
    private final Mesher mesher = new Mesher();
    private final ArrayList<Chunk> onGpu = new ArrayList<Chunk>();
    private Game last;
    private int[][] offsets;
    private int offsetsFor = -1;
    private float[] dyn = new float[16384];
    private final float[] proj = new float[16], rx = new float[16], ry = new float[16], view = new float[16], vp = new float[16];
    private int frameNo;

    public int radius = 4;
    /** 0..1: fracao dos chunks proximos ja prontos (tela de carregamento). */
    public float progress;
    public boolean glReady;
    public float skyR, skyG, skyB;

    public Renderer(GL gl) { this.gl = gl; }

    /** Chamar quando a superficie OpenGL for (re)criada: recursos antigos foram perdidos. */
    public void initGL(int[] atlasArgb) {
        int vs = gl.createShader(GL.VERTEX_SHADER, VS);
        int fs = gl.createShader(GL.FRAGMENT_SHADER, FS);
        prog = gl.createProgram(vs, fs, new String[]{"aPos", "aUv", "aShade"});
        uVP = gl.getUniformLocation(prog, "uVP");
        uOffset = gl.getUniformLocation(prog, "uOffset");
        uDay = gl.getUniformLocation(prog, "uDay");
        uFogStart = gl.getUniformLocation(prog, "uFogStart");
        uFogEnd = gl.getUniformLocation(prog, "uFogEnd");
        uFogColor = gl.getUniformLocation(prog, "uFogColor");
        uAlpha = gl.getUniformLocation(prog, "uAlpha");
        uTex = gl.getUniformLocation(prog, "uTex");

        tex = gl.genTexture();
        gl.activeTexture(GL.TEXTURE0);
        gl.bindTexture(GL.TEXTURE_2D, tex);
        gl.texParameteri(GL.TEXTURE_2D, GL.TEXTURE_MIN_FILTER, GL.NEAREST);
        gl.texParameteri(GL.TEXTURE_2D, GL.TEXTURE_MAG_FILTER, GL.NEAREST);
        gl.texParameteri(GL.TEXTURE_2D, GL.TEXTURE_WRAP_S, GL.CLAMP_TO_EDGE);
        gl.texParameteri(GL.TEXTURE_2D, GL.TEXTURE_WRAP_T, GL.CLAMP_TO_EDGE);
        byte[] rgba = Tex.toRgba(atlasArgb);
        ByteBuffer tb = ByteBuffer.allocateDirect(rgba.length).order(ByteOrder.nativeOrder());
        tb.put(rgba).position(0);
        gl.texImage2D(Tex.SIZE, Tex.SIZE, tb);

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
            c.vbo = c.wvbo = 0;
            c.quads = c.wquads = 0;
            c.gpu = false;
            c.meshDirty = true;
        }
        onGpu.clear();
        if (last != null) for (Chunk c : last.world.chunks()) {
            c.gpu = false;
            c.vbo = c.wvbo = 0;
            c.meshDirty = true;
        }
        glReady = true;
    }

    private void freeChunk(Chunk c) {
        if (c.vbo != 0) gl.deleteBuffer(c.vbo);
        if (c.wvbo != 0) gl.deleteBuffer(c.wvbo);
        c.vbo = c.wvbo = 0;
        c.quads = c.wquads = 0;
        c.gpu = false;
        c.meshDirty = true;
    }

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
        c.meshDirty = false;
        if (!c.gpu) {
            c.gpu = true;
            onGpu.add(c);
        }
    }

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
                boolean neighbors = w.chunk(cx - 1, cz) != null && w.chunk(cx + 1, cz) != null
                        && w.chunk(cx, cz - 1) != null && w.chunk(cx, cz + 1) != null;
                // chunks proximos sempre; os demais so se ainda houver tempo
                if (neighbors && (!didWork || near || System.nanoTime() - t0 < budgetNs)) {
                    upload(c);
                    didWork = true;
                }
            }
            if (near && !c.meshDirty) ready++;
        }
        progress = need == 0 ? 1 : ready / (float) need;

        if (++frameNo % 90 == 0) {
            ArrayList<Chunk> gone = w.unloadFar(pcx, pcz, radius + 3);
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
        gl.viewport(0, 0, w, h);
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
        manageChunks(g, loading ? 45_000_000L : 5_000_000L);

        float day = g.daylight();
        boolean under = g.headInWater();
        skyR = lerp(0.02f, 0.45f, (day - 0.25f) / 0.75f);
        skyG = lerp(0.03f, 0.72f, (day - 0.25f) / 0.75f);
        skyB = lerp(0.09f, 1.00f, (day - 0.25f) / 0.75f);
        if (under) {
            skyR = 0.10f * day;
            skyG = 0.25f * day;
            skyB = 0.55f * day;
        }
        gl.clearColor(skyR, skyG, skyB, 1);
        gl.clear(GL.COLOR_BUFFER_BIT | GL.DEPTH_BUFFER_BIT);
        if (loading) return;

        float far = radius * 16 + 8;
        Mat4.perspective(proj, (float) Math.toRadians(70), w / (float) h, 0.08f, far + 16);
        Mat4.rotX(rx, -g.pitch);
        Mat4.rotY(ry, -g.p.yaw);
        Mat4.mul(view, rx, ry);
        Mat4.mul(vp, proj, view);

        gl.useProgram(prog);
        gl.uniformMatrix4fv(uVP, vp);
        gl.uniform1f(uDay, day);
        gl.uniform1f(uFogStart, under ? 2 : far * 0.62f);
        gl.uniform1f(uFogEnd, under ? 14 : far);
        gl.uniform3f(uFogColor, skyR, skyG, skyB);
        gl.uniform1f(uAlpha, 1f);
        gl.uniform1i(uTex, 0);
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
        gl.bindBuffer(GL.ELEMENT_ARRAY_BUFFER, ibo);

        double cx = g.p.x, cy = g.eyeY(), cz = g.p.z;
        float fx = (float) -Math.sin(g.p.yaw), fz = (float) -Math.cos(g.p.yaw);
        boolean steep = Math.abs(g.pitch) > 0.9f;
        float maxD = far + 24;

        for (int i = 0; i < onGpu.size(); i++) {
            Chunk c = onGpu.get(i);
            if (c.quads == 0) continue;
            float ox = (float) (c.cx * 16 - cx), oz = (float) (c.cz * 16 - cz);
            float mx = ox + 8, mz = oz + 8;
            if (mx * mx + mz * mz > maxD * maxD) continue;
            if (!steep && mx * fx + mz * fz < -24) continue;
            gl.uniform3f(uOffset, ox, (float) -cy, oz);
            drawQuads(c.vbo, c.quads);
        }

        // criaturas
        int n = 0;
        for (int i = 0; i < g.mobs.size(); i++) {
            if (n + 6 * 4 * Mesher.FLOATS * 8 > dyn.length) break;
            n = mobMesh(g.mobs.get(i), n, cx, cy, cz);
        }
        // contorno do bloco mirado
        int lineStart = n;
        if (g.hasHit) n = outline(g, n, cx, cy, cz);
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

        // agua (transparente) por ultimo
        gl.enable(GL.BLEND);
        gl.blendFunc(GL.SRC_ALPHA, GL.ONE_MINUS_SRC_ALPHA);
        gl.depthMask(false);
        gl.disable(GL.CULL_FACE);
        gl.uniform1f(uAlpha, 0.72f);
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
        gl.depthMask(true);
        gl.disable(GL.BLEND);
    }

    private int mobMesh(Mob m, int n, double cx, double cy, double cz) {
        double ox = m.x - cx, oy = m.y - cy, oz = m.z - cz;
        float light = m.hurtTime > 0 ? 2f : 1f;
        float leg = (float) Math.sin(m.walkAnim) * 0.08f;
        if (m.type == Mob.CAPY) {
            int fur = Tex.CAPY_FUR;
            n = Mesher.box(dyn, n, ox, oy, oz, m.yaw, -0.32f, 0.22f, -0.42f, 0.32f, 0.72f, 0.42f, fur, fur, light);
            n = Mesher.box(dyn, n, ox, oy, oz, m.yaw, -0.22f, 0.42f, -0.78f, 0.22f, 0.82f, -0.36f, fur, Tex.CAPY_FACE, light);
            n = Mesher.box(dyn, n, ox, oy, oz, m.yaw, -0.28f, 0f, -0.34f + leg, -0.12f, 0.24f, -0.18f + leg, fur, fur, light);
            n = Mesher.box(dyn, n, ox, oy, oz, m.yaw, 0.12f, 0f, -0.34f - leg, 0.28f, 0.24f, -0.18f - leg, fur, fur, light);
            n = Mesher.box(dyn, n, ox, oy, oz, m.yaw, -0.28f, 0f, 0.18f - leg, -0.12f, 0.24f, 0.34f - leg, fur, fur, light);
            n = Mesher.box(dyn, n, ox, oy, oz, m.yaw, 0.12f, 0f, 0.18f + leg, 0.28f, 0.24f, 0.34f + leg, fur, fur, light);
        } else {
            int b = Tex.SHADOW_BODY;
            n = Mesher.box(dyn, n, ox, oy, oz, m.yaw, -0.28f, 0.75f, -0.17f, 0.28f, 1.45f, 0.17f, b, b, light);
            n = Mesher.box(dyn, n, ox, oy, oz, m.yaw, -0.26f, 1.45f, -0.26f, 0.26f, 1.95f, 0.26f, b, Tex.SHADOW_FACE, 2f);
            n = Mesher.box(dyn, n, ox, oy, oz, m.yaw, -0.25f, 0f, -0.1f + leg, -0.03f, 0.75f, 0.1f + leg, b, b, light);
            n = Mesher.box(dyn, n, ox, oy, oz, m.yaw, 0.03f, 0f, -0.1f - leg, 0.25f, 0.75f, 0.1f - leg, b, b, light);
            n = Mesher.box(dyn, n, ox, oy, oz, m.yaw, -0.42f, 0.8f, -0.1f, -0.28f, 1.4f, 0.1f, b, b, light);
            n = Mesher.box(dyn, n, ox, oy, oz, m.yaw, 0.28f, 0.8f, -0.1f, 0.42f, 1.4f, 0.1f, b, b, light);
        }
        return n;
    }

    private int outline(Game g, int n, double cx, double cy, double cz) {
        float e = 0.004f;
        float x0 = (float) (g.hit.x - cx) - e, y0 = (float) (g.hit.y - cy) - e, z0 = (float) (g.hit.z - cz) - e;
        float x1 = x0 + 1 + 2 * e, y1 = y0 + 1 + 2 * e, z1 = z0 + 1 + 2 * e;
        float[][] p = {{x0, y0, z0}, {x1, y0, z0}, {x1, y0, z1}, {x0, y0, z1}, {x0, y1, z0}, {x1, y1, z0}, {x1, y1, z1}, {x0, y1, z1}};
        int[] edges = {0, 1, 1, 2, 2, 3, 3, 0, 4, 5, 5, 6, 6, 7, 7, 4, 0, 4, 1, 5, 2, 6, 3, 7};
        float u = (Tex.WHITE % 16) / 16f + 0.03f, v = (Tex.WHITE / 16) / 16f + 0.03f;
        for (int i = 0; i < edges.length; i++) {
            float[] q = p[edges[i]];
            dyn[n++] = q[0];
            dyn[n++] = q[1];
            dyn[n++] = q[2];
            dyn[n++] = u;
            dyn[n++] = v;
            dyn[n++] = 0f;
        }
        return n;
    }

    private static float lerp(float a, float b, float t) {
        if (t < 0) t = 0;
        if (t > 1) t = 1;
        return a + (b - a) * t;
    }
}
