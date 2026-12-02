package com.voxelville.game;

import android.graphics.Bitmap;
import android.opengl.GLES20;
import android.opengl.GLSurfaceView;
import android.opengl.GLUtils;
import android.opengl.Matrix;
import android.os.SystemClock;
import android.util.Log;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;

import javax.microedition.khronos.egl.EGLConfig;
import javax.microedition.khronos.opengles.GL10;

/** Builds a mesh per chunk and draws the world with OpenGL ES 2.0. */
final class GameRenderer implements GLSurfaceView.Renderer {
    private static final String TAG = "VoxelVille";
    private static final float[] SKY = {0.53f, 0.76f, 0.96f};
    private static final float FOG_START = 38, FOG_END = 72;
    private static final int FLOATS_PER_VERTEX = 6; // x y z u v shade

    static final String BLOCK_VS =
            "uniform mat4 uMVP;\n" +
            "uniform vec3 uCam;\n" +
            "uniform vec2 uFog;\n" +
            "attribute vec3 aPos;\n" +
            "attribute vec2 aUV;\n" +
            "attribute float aShade;\n" +
            "varying vec2 vUV;\n" +
            "varying float vShade;\n" +
            "varying float vFog;\n" +
            "void main() {\n" +
            "  gl_Position = uMVP * vec4(aPos, 1.0);\n" +
            "  vUV = aUV;\n" +
            "  vShade = aShade;\n" +
            "  float d = length(aPos - uCam);\n" +
            "  vFog = clamp((d - uFog.x) / (uFog.y - uFog.x), 0.0, 1.0);\n" +
            "}\n";

    static final String BLOCK_FS =
            "precision mediump float;\n" +
            "uniform sampler2D uTex;\n" +
            "uniform vec3 uFogColor;\n" +
            "uniform float uAlphaTest;\n" +
            "varying vec2 vUV;\n" +
            "varying float vShade;\n" +
            "varying float vFog;\n" +
            "void main() {\n" +
            "  vec4 c = texture2D(uTex, vUV);\n" +
            "  if (c.a < uAlphaTest) discard;\n" +
            "  vec3 rgb = mix(c.rgb * vShade, uFogColor * c.a, vFog);\n" +
            "  gl_FragColor = vec4(rgb, c.a);\n" +
            "}\n";

    static final String LINE_VS =
            "uniform mat4 uMVP;\n" +
            "attribute vec3 aPos;\n" +
            "void main() { gl_Position = uMVP * vec4(aPos, 1.0); }\n";

    static final String LINE_FS =
            "precision mediump float;\n" +
            "uniform vec4 uColor;\n" +
            "void main() { gl_FragColor = uColor; }\n";

    // Face order: top, bottom, +X, -X, +Z, -Z. Each corner: dx dy dz u v.
    private static final int[] FDX = {0, 0, 1, -1, 0, 0}, FDY = {1, -1, 0, 0, 0, 0}, FDZ = {0, 0, 0, 0, 1, -1};
    private static final float[] FACE_SHADE = {1.0f, 0.5f, 0.8f, 0.8f, 0.65f, 0.65f};
    private static final float[][] CORNERS = {
            {0, 1, 0, 0, 0, 1, 1, 0, 1, 0, 1, 1, 1, 1, 1, 0, 1, 1, 0, 1},
            {0, 0, 0, 0, 0, 0, 0, 1, 0, 1, 1, 0, 1, 1, 1, 1, 0, 0, 1, 0},
            {1, 1, 0, 0, 0, 1, 1, 1, 1, 0, 1, 0, 1, 1, 1, 1, 0, 0, 0, 1},
            {0, 1, 1, 0, 0, 0, 1, 0, 1, 0, 0, 0, 0, 1, 1, 0, 0, 1, 0, 1},
            {1, 1, 1, 0, 0, 0, 1, 1, 1, 0, 0, 0, 1, 1, 1, 1, 0, 1, 0, 1},
            {0, 1, 0, 0, 0, 1, 1, 0, 1, 0, 1, 0, 0, 1, 1, 0, 0, 0, 0, 1},
    };
    private static final int[] TRI = {0, 1, 2, 0, 2, 3};

    private final Game game;
    private final Bitmap atlas;
    private final int chunkCount = World.NCX * World.NCZ;
    private final int[] vboOpaque = new int[chunkCount], vboWater = new int[chunkCount];
    private final int[] cntOpaque = new int[chunkCount], cntWater = new int[chunkCount];

    private int blockProg, lineProg, texture;
    private int aPos, aUV, aShade, uMVP, uCam, uFog, uFogColor, uAlphaTest, uTex;
    private int lPos, lMVP, lColor;

    private final float[] proj = new float[16], view = new float[16], mvp = new float[16];
    private FloatBuffer upload = ByteBuffer.allocateDirect(4 * 300_000).order(ByteOrder.nativeOrder()).asFloatBuffer();
    private final FloatBuffer lineBuf = ByteBuffer.allocateDirect(4 * 72).order(ByteOrder.nativeOrder()).asFloatBuffer();
    private float[] opaque = new float[60_000], water = new float[12_000];
    private int nOpaque, nWater;
    private float aspect = 1;
    private long lastFrame;

    GameRenderer(Game game, Bitmap atlas) {
        this.game = game;
        this.atlas = atlas;
    }

    @Override
    public void onSurfaceCreated(GL10 unused, EGLConfig config) {
        // Any previous context is gone, together with its buffers.
        for (int i = 0; i < chunkCount; i++) {
            vboOpaque[i] = vboWater[i] = 0;
            cntOpaque[i] = cntWater[i] = 0;
        }
        game.world.markAllDirty();

        blockProg = program(BLOCK_VS, BLOCK_FS);
        aPos = GLES20.glGetAttribLocation(blockProg, "aPos");
        aUV = GLES20.glGetAttribLocation(blockProg, "aUV");
        aShade = GLES20.glGetAttribLocation(blockProg, "aShade");
        uMVP = GLES20.glGetUniformLocation(blockProg, "uMVP");
        uCam = GLES20.glGetUniformLocation(blockProg, "uCam");
        uFog = GLES20.glGetUniformLocation(blockProg, "uFog");
        uFogColor = GLES20.glGetUniformLocation(blockProg, "uFogColor");
        uAlphaTest = GLES20.glGetUniformLocation(blockProg, "uAlphaTest");
        uTex = GLES20.glGetUniformLocation(blockProg, "uTex");

        lineProg = program(LINE_VS, LINE_FS);
        lPos = GLES20.glGetAttribLocation(lineProg, "aPos");
        lMVP = GLES20.glGetUniformLocation(lineProg, "uMVP");
        lColor = GLES20.glGetUniformLocation(lineProg, "uColor");

        int[] t = new int[1];
        GLES20.glGenTextures(1, t, 0);
        texture = t[0];
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texture);
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_NEAREST);
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_NEAREST);
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE);
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE);
        GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, atlas, 0);

        GLES20.glClearColor(SKY[0], SKY[1], SKY[2], 1);
        GLES20.glEnable(GLES20.GL_DEPTH_TEST);
        GLES20.glDisable(GLES20.GL_CULL_FACE);
        lastFrame = SystemClock.elapsedRealtime();
    }

    @Override
    public void onSurfaceChanged(GL10 unused, int w, int h) {
        GLES20.glViewport(0, 0, w, h);
        aspect = h == 0 ? 1 : w / (float) h;
    }

    @Override
    public void onDrawFrame(GL10 unused) {
        long now = SystemClock.elapsedRealtime();
        float dt = Math.min(0.05f, (now - lastFrame) / 1000f);
        lastFrame = now;
        game.update(dt);

        Player p = game.player;
        float ex = (float) p.x, ey = (float) (p.y + Player.EYE), ez = (float) p.z;
        rebuildDirtyChunks(ex, ez, now);

        float cp = (float) Math.cos(p.pitch);
        float dx = cp * (float) Math.sin(p.yaw), dy = (float) Math.sin(p.pitch), dz = -cp * (float) Math.cos(p.yaw);
        Matrix.perspectiveM(proj, 0, 70, aspect, 0.05f, 200f);
        Matrix.setLookAtM(view, 0, ex, ey, ez, ex + dx, ey + dy, ez + dz, 0, 1, 0);
        Matrix.multiplyMM(mvp, 0, proj, 0, view, 0);

        boolean underwater = game.world.get((int) Math.floor(ex), (int) Math.floor(ey), (int) Math.floor(ez)) == Blocks.WATER;
        float[] fogColor = underwater ? new float[]{0.12f, 0.25f, 0.55f} : SKY;
        GLES20.glClearColor(fogColor[0], fogColor[1], fogColor[2], 1);
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT | GLES20.GL_DEPTH_BUFFER_BIT);

        GLES20.glUseProgram(blockProg);
        GLES20.glUniformMatrix4fv(uMVP, 1, false, mvp, 0);
        GLES20.glUniform3f(uCam, ex, ey, ez);
        if (underwater) GLES20.glUniform2f(uFog, 2, 18);
        else GLES20.glUniform2f(uFog, FOG_START, FOG_END);
        GLES20.glUniform3f(uFogColor, fogColor[0], fogColor[1], fogColor[2]);
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0);
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texture);
        GLES20.glUniform1i(uTex, 0);
        GLES20.glEnableVertexAttribArray(aPos);
        GLES20.glEnableVertexAttribArray(aUV);
        GLES20.glEnableVertexAttribArray(aShade);

        // Opaque and cut-out blocks.
        GLES20.glDisable(GLES20.GL_BLEND);
        GLES20.glDepthMask(true);
        GLES20.glUniform1f(uAlphaTest, 0.5f);
        for (int i = 0; i < chunkCount; i++) {
            if (cntOpaque[i] > 0 && chunkVisible(i, ex, ez, dx, dz)) drawVbo(vboOpaque[i], cntOpaque[i]);
        }

        drawHighlight();

        // Translucent water last (texture is premultiplied by GLUtils).
        GLES20.glUseProgram(blockProg);
        GLES20.glEnable(GLES20.GL_BLEND);
        GLES20.glBlendFunc(GLES20.GL_ONE, GLES20.GL_ONE_MINUS_SRC_ALPHA);
        GLES20.glDepthMask(false);
        GLES20.glUniform1f(uAlphaTest, 0.01f);
        for (int i = 0; i < chunkCount; i++) {
            if (cntWater[i] > 0 && chunkVisible(i, ex, ez, dx, dz)) drawVbo(vboWater[i], cntWater[i]);
        }
        GLES20.glDepthMask(true);
        GLES20.glDisable(GLES20.GL_BLEND);
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0);
    }

    private boolean chunkVisible(int i, float ex, float ez, float dx, float dz) {
        float cx = (i / World.NCZ) * World.CS + World.CS / 2f - ex;
        float cz = (i % World.NCZ) * World.CS + World.CS / 2f - ez;
        float dist = (float) Math.hypot(cx, cz);
        if (dist > FOG_END + World.CS) return false;
        if (dist < World.CS * 1.5f) return true;
        float flen = (float) Math.hypot(dx, dz);
        if (flen < 0.2f) return true; // looking straight up or down
        return (cx * dx + cz * dz) / (dist * flen) > -0.35f;
    }

    private void drawVbo(int vbo, int count) {
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, vbo);
        int stride = FLOATS_PER_VERTEX * 4;
        GLES20.glVertexAttribPointer(aPos, 3, GLES20.GL_FLOAT, false, stride, 0);
        GLES20.glVertexAttribPointer(aUV, 2, GLES20.GL_FLOAT, false, stride, 12);
        GLES20.glVertexAttribPointer(aShade, 1, GLES20.GL_FLOAT, false, stride, 20);
        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, count);
    }

    private void drawHighlight() {
        if (!game.hasTarget) return;
        float x0 = game.target[0] - 0.003f, y0 = game.target[1] - 0.003f, z0 = game.target[2] - 0.003f;
        float x1 = x0 + 1.006f, y1 = y0 + 1.006f, z1 = z0 + 1.006f;
        float[] v = {
                x0, y0, z0, x1, y0, z0, x1, y0, z0, x1, y0, z1, x1, y0, z1, x0, y0, z1, x0, y0, z1, x0, y0, z0,
                x0, y1, z0, x1, y1, z0, x1, y1, z0, x1, y1, z1, x1, y1, z1, x0, y1, z1, x0, y1, z1, x0, y1, z0,
                x0, y0, z0, x0, y1, z0, x1, y0, z0, x1, y1, z0, x1, y0, z1, x1, y1, z1, x0, y0, z1, x0, y1, z1,
        };
        lineBuf.clear();
        lineBuf.put(v).position(0);
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0);
        GLES20.glUseProgram(lineProg);
        GLES20.glUniformMatrix4fv(lMVP, 1, false, mvp, 0);
        GLES20.glUniform4f(lColor, 0.05f, 0.05f, 0.05f, 1f);
        GLES20.glEnableVertexAttribArray(lPos);
        GLES20.glVertexAttribPointer(lPos, 3, GLES20.GL_FLOAT, false, 0, lineBuf);
        GLES20.glLineWidth(3f);
        GLES20.glDrawArrays(GLES20.GL_LINES, 0, 24);
        GLES20.glDisableVertexAttribArray(lPos);
    }

    // ---- Meshing -----------------------------------------------------------------------------

    /** Rebuilds the nearest dirty chunks first, within a per-frame time budget. */
    private void rebuildDirtyChunks(float ex, float ez, long frameStart) {
        boolean[] dirty = game.world.dirty;
        while (true) {
            int best = -1;
            float bestD = Float.MAX_VALUE;
            for (int i = 0; i < chunkCount; i++) {
                if (!dirty[i]) continue;
                float cx = (i / World.NCZ) * World.CS + 8 - ex, cz = (i % World.NCZ) * World.CS + 8 - ez;
                float d = cx * cx + cz * cz;
                if (d < bestD) { bestD = d; best = i; }
            }
            if (best < 0) return;
            dirty[best] = false;
            buildChunk(best);
            if (SystemClock.elapsedRealtime() - frameStart > 12) return;
        }
    }

    private static boolean faceVisible(byte b, byte n) {
        if (n == Blocks.AIR) return true;
        if (Blocks.isOpaque(n)) return false;
        if (b == Blocks.WATER) return false;           // water only shows its faces toward air
        return !(n == b && b == Blocks.GLASS);          // glass panes merge
    }

    private void buildChunk(int ci) {
        World w = game.world;
        int bx = (ci / World.NCZ) * World.CS, bz = (ci % World.NCZ) * World.CS;
        nOpaque = nWater = 0;
        byte[] blocks = w.blocks;
        for (int x = bx; x < bx + World.CS; x++) {
            for (int z = bz; z < bz + World.CS; z++) {
                int base = World.idx(x, 0, z);
                for (int y = 0; y < World.SY; y++) {
                    byte b = blocks[base + y];
                    if (b == Blocks.AIR) continue;
                    boolean isWater = b == Blocks.WATER;
                    // Lower the surface of the top water block a little so lakes look filled, not boxy.
                    float drop = isWater && w.get(x, y + 1, z) != Blocks.WATER ? 0.12f : 0f;
                    for (int f = 0; f < 6; f++) {
                        byte n = w.get(x + FDX[f], y + FDY[f], z + FDZ[f]);
                        if (faceVisible(b, n)) addFace(isWater, drop, x, y, z, f, Blocks.tile(b, f));
                    }
                }
            }
        }
        cntOpaque[ci] = uploadVbo(vboOpaque, ci, opaque, nOpaque);
        cntWater[ci] = uploadVbo(vboWater, ci, water, nWater);
    }

    private void addFace(boolean isWater, float drop, int x, int y, int z, int f, int tile) {
        float[] arr = isWater ? water : opaque;
        int n = isWater ? nWater : nOpaque;
        if (n + 36 > arr.length) {
            float[] bigger = new float[arr.length * 2];
            System.arraycopy(arr, 0, bigger, 0, n);
            arr = bigger;
            if (isWater) water = arr; else opaque = arr;
        }
        float[] c = CORNERS[f];
        float u0 = TextureAtlas.u0(tile), v0 = TextureAtlas.v0(tile), s = TextureAtlas.span();
        float shade = FACE_SHADE[f];
        for (int k = 0; k < 6; k++) {
            int o = TRI[k] * 5;
            arr[n++] = x + c[o];
            arr[n++] = y + c[o + 1] - (c[o + 1] > 0 ? drop : 0);
            arr[n++] = z + c[o + 2];
            arr[n++] = u0 + c[o + 3] * s;
            arr[n++] = v0 + c[o + 4] * s;
            arr[n++] = shade;
        }
        if (isWater) nWater = n; else nOpaque = n;
    }

    /** Uploads floats into the chunk's VBO and returns the vertex count. */
    private int uploadVbo(int[] vbos, int ci, float[] data, int n) {
        if (n == 0) return 0;
        if (vbos[ci] == 0) {
            int[] id = new int[1];
            GLES20.glGenBuffers(1, id, 0);
            vbos[ci] = id[0];
        }
        if (upload.capacity() < n) {
            upload = ByteBuffer.allocateDirect(4 * n * 2).order(ByteOrder.nativeOrder()).asFloatBuffer();
        }
        upload.clear();
        upload.put(data, 0, n).position(0);
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, vbos[ci]);
        GLES20.glBufferData(GLES20.GL_ARRAY_BUFFER, n * 4, upload, GLES20.GL_STATIC_DRAW);
        return n / FLOATS_PER_VERTEX;
    }

    // ---- Shaders -----------------------------------------------------------------------------

    private static int program(String vs, String fs) {
        int prog = GLES20.glCreateProgram();
        GLES20.glAttachShader(prog, shader(GLES20.GL_VERTEX_SHADER, vs));
        GLES20.glAttachShader(prog, shader(GLES20.GL_FRAGMENT_SHADER, fs));
        GLES20.glLinkProgram(prog);
        int[] ok = new int[1];
        GLES20.glGetProgramiv(prog, GLES20.GL_LINK_STATUS, ok, 0);
        if (ok[0] == 0) Log.e(TAG, "Link failed: " + GLES20.glGetProgramInfoLog(prog));
        return prog;
    }

    private static int shader(int type, String src) {
        int s = GLES20.glCreateShader(type);
        GLES20.glShaderSource(s, src);
        GLES20.glCompileShader(s);
        int[] ok = new int[1];
        GLES20.glGetShaderiv(s, GLES20.GL_COMPILE_STATUS, ok, 0);
        if (ok[0] == 0) Log.e(TAG, "Shader failed: " + GLES20.glGetShaderInfoLog(s));
        return s;
    }
}
