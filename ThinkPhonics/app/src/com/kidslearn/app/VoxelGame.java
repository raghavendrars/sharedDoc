package com.kidslearn.app;

import android.app.AlertDialog;
import android.content.Context;
import android.content.pm.ActivityInfo;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.drawable.BitmapDrawable;
import android.opengl.GLES20;
import android.opengl.GLSurfaceView;
import android.opengl.GLUtils;
import android.opengl.Matrix;
import android.os.SystemClock;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

import javax.microedition.khronos.egl.EGLConfig;
import javax.microedition.khronos.opengles.GL10;

/**
 * Blockhaven 3D: the phone version of the Blockhaven PC game. A real 3D block world drawn with OpenGL ES:
 * hills, beaches, snowy peaks, trees, ores and water, the same blocks and crafting recipes as on the PC,
 * Creative (fly, every block) and Survival (collect, craft, build), day and night, and the world is saved.
 * Left thumb: move. Right thumb: drag to look, tap to break or place at the cross in the middle.
 */
final class VoxelGame {
    static final int COLOR = 0xFF2E7D32;
    static final String TITLE = "Blockhaven 3D";

    // ---- blocks (same list as the PC game) ----
    static final byte AIR = 0, GRASS = 1, DIRT = 2, STONE = 3, SAND = 4, WATER = 5, LOG = 6, LEAVES = 7, PLANKS = 8, COBBLE = 9,
            GLASS = 10, BRICK = 11, SNOW = 12, COAL = 13, IRON = 14, GEM = 15, BEDROCK = 16, GRAVEL = 17, RED = 18, BLUE = 19, YELLOW = 20, WHITE = 21;
    static final int COUNT = 22;
    static final String[] NAME = {"Air", "Grass", "Dirt", "Stone", "Sand", "Water", "Log", "Leaves", "Planks", "Cobblestone", "Glass", "Brick",
            "Snow", "Coal ore", "Iron ore", "Gem ore", "Bedrock", "Gravel", "Red block", "Blue block", "Yellow block", "White block"};
    /** Texture tile for top, sides, bottom. */
    static final int[][] TEX = {{0, 0, 0}, {0, 1, 2}, {2, 2, 2}, {3, 3, 3}, {4, 4, 4}, {5, 5, 5}, {7, 6, 7}, {8, 8, 8}, {9, 9, 9}, {10, 10, 10},
            {11, 11, 11}, {12, 12, 12}, {13, 13, 13}, {14, 14, 14}, {15, 15, 15}, {16, 16, 16}, {17, 17, 17}, {18, 18, 18}, {19, 19, 19},
            {20, 20, 20}, {21, 21, 21}, {22, 22, 22}};
    /** Seconds to break in Survival (bedrock never breaks). */
    static final float[] HARD = {0, 0.55f, 0.5f, 1.4f, 0.45f, 0, 1.0f, 0.25f, 0.9f, 1.6f, 0.35f, 1.6f, 0.3f, 1.8f, 2.2f, 2.6f, 999, 0.6f, 0.8f, 0.8f, 0.8f, 0.8f};
    static final byte[] DROP = {AIR, DIRT, DIRT, COBBLE, SAND, AIR, LOG, AIR, PLANKS, COBBLE, AIR, BRICK, SNOW, COAL, IRON, GEM, AIR, GRAVEL, RED, BLUE, YELLOW, WHITE};
    static final byte[] PALETTE = {GRASS, DIRT, STONE, COBBLE, SAND, GRAVEL, LOG, PLANKS, LEAVES, GLASS, BRICK, SNOW, RED, BLUE, YELLOW, WHITE, COAL, IRON, GEM, WATER};
    /** Crafting: output, count, then pairs of (input block, how many). */
    static final int[][] RECIPES = {{PLANKS, 4, LOG, 1}, {STONE, 1, COBBLE, 2}, {GLASS, 1, SAND, 2}, {BRICK, 2, COBBLE, 2, DIRT, 1},
            {WHITE, 2, SAND, 2, STONE, 1}, {YELLOW, 2, SAND, 2, PLANKS, 1}, {RED, 2, SAND, 2, IRON, 1}, {BLUE, 4, SAND, 2, GEM, 1}};

    static final int W = 96, H = 48, D = 96, SEA = 16, CS = 16, CX = W / CS, CZ = D / CS;

    private VoxelGame() {
    }

    static boolean solid(byte b) {
        return b != AIR && b != WATER;
    }

    static boolean opaque(byte b) {
        return b != AIR && b != WATER && b != GLASS && b != LEAVES;
    }

    // ---- menu ----

    static Runnable open(final MainActivity a) {
        return GameTime.open(a, TITLE, COLOR, () -> menu(a));
    }

    private static View menu(final MainActivity a) {
        LinearLayout page = WordPlay.page(a, "⛏️ " + TITLE, COLOR);
        TextView timer = Ui.text(a, "", 14, 0xFFC8E6C9, true);
        timer.setGravity(Gravity.CENTER);
        page.addView(timer);
        LinearLayout box = new LinearLayout(a);
        box.setOrientation(LinearLayout.VERTICAL);
        int p = Ui.dp(a, 16);
        box.setPadding(p, p, p, p);
        box.addView(Ui.text(a, "A 3D block world to explore and build. Turn the phone sideways.\nLeft thumb: walk. Right thumb: look around; tap to break or place a block at the ✚.",
                15, Color.WHITE, false));
        String[] labels = {"🎨 Creative world (fly, every block)", "⛏️ Survival world (collect & craft)", "🌱 New creative world", "🌱 New survival world"};
        for (int i = 0; i < 4; i++) {
            final boolean creative = i % 2 == 0, fresh = i >= 2;
            TextView b = Ui.button(a, labels[i], i < 2 ? Color.WHITE : 0xFFC8E6C9, Ui.INK, () -> {
                if (fresh) {
                    new AlertDialog.Builder(a).setTitle("Start a new world?").setMessage("The old " + (creative ? "creative" : "survival") + " world will be replaced.")
                            .setNegativeButton("Keep old", null)
                            .setPositiveButton("New world", (d, w) -> {
                                //noinspection ResultOfMethodCallIgnored
                                file(a, creative).delete();
                                a.prefs.edit().remove(key(creative, "pos")).remove(key(creative, "inv")).apply();
                                play(a, creative);
                            }).show();
                } else play(a, creative);
            });
            LinearLayout.LayoutParams lp = Ui.lp(Ui.MATCH, Ui.WRAP, 0);
            lp.topMargin = Ui.dp(a, 12);
            box.addView(b, lp);
        }
        page.addView(box);
        page.post(() -> GameTime.watch(a, timer, null, TITLE, COLOR, () -> menu(a)));
        return page;
    }

    static File file(Context c, boolean creative) {
        return new File(c.getFilesDir(), creative ? "voxel_creative.dat" : "voxel_survival.dat");
    }

    static String key(boolean creative, String k) {
        return "vox_" + (creative ? "c_" : "s_") + k;
    }

    private static void play(final MainActivity a, boolean creative) {
        final Play game = new Play(a, creative);
        View v = game.build();
        a.onLeave(game::pause);
        a.show(v, false, COLOR, MainActivity.GAME);
        a.resumeHook = game::resume;
        a.setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE);
        v.post(() -> GameTime.watch(a, game.timer, game::save, TITLE, COLOR, () -> menu(a)));
    }

    // ---- the world ----

    static final class World {
        final byte[] b = new byte[W * H * D];

        static int idx(int x, int y, int z) {
            return (y * D + z) * W + x;
        }

        byte get(int x, int y, int z) {
            if (x < 0 || z < 0 || x >= W || z >= D || y >= H) return AIR;
            if (y < 0) return BEDROCK;
            return b[idx(x, y, z)];
        }

        void set(int x, int y, int z, byte v) {
            if (x >= 0 && z >= 0 && y >= 0 && x < W && z < D && y < H) b[idx(x, y, z)] = v;
        }

        // value noise
        private int seed;

        private float hash(int x, int z) {
            int h = x * 374761393 + z * 668265263 + seed * 982451653;
            h = (h ^ (h >>> 13)) * 1274126177;
            return ((h ^ (h >>> 16)) & 0xFFFF) / 65535f;
        }

        private float noise(float x, float z) {
            int ix = (int) Math.floor(x), iz = (int) Math.floor(z);
            float fx = x - ix, fz = z - iz;
            fx = fx * fx * (3 - 2 * fx);
            fz = fz * fz * (3 - 2 * fz);
            float a = hash(ix, iz), b2 = hash(ix + 1, iz), c = hash(ix, iz + 1), d = hash(ix + 1, iz + 1);
            return (a + (b2 - a) * fx + (c - a) * fz + (a - b2 - c + d) * fx * fz) * 2 - 1;
        }

        private float fbm(float x, float z, int oct) {
            float s = 0, amp = 0.5f, f = 1;
            for (int i = 0; i < oct; i++) {
                s += noise(x * f, z * f) * amp;
                f *= 2;
                amp *= 0.5f;
            }
            return s;
        }

        int height(int x, int z) {
            float c = fbm(x * 0.018f, z * 0.018f, 4), h = fbm(x * 0.06f + 40, z * 0.06f, 3);
            float m = Math.max(0, fbm(x * 0.03f + 90, z * 0.03f, 3) - 0.05f);
            // a gentle bowl at the edges keeps the island inside the world
            float ex = Math.min(x, W - 1 - x), ez = Math.min(z, D - 1 - z), edge = Math.min(1f, Math.min(ex, ez) / 10f);
            float v = 15 + (c * 14 + h * 5 + m * m * 70 + 4) * edge;
            return Math.max(3, Math.min(H - 8, (int) v));
        }

        void generate(int seed) {
            this.seed = seed;
            Random r = new Random(seed);
            int[] hm = new int[W * D];
            for (int z = 0; z < D; z++)
                for (int x = 0; x < W; x++) {
                    int h = height(x, z);
                    hm[z * W + x] = h;
                    boolean beach = h <= SEA + 1, snowy = h >= 34, rocky = h >= 30;
                    for (int y = 0; y <= Math.max(h, SEA); y++) {
                        byte v;
                        if (y == 0) v = BEDROCK;
                        else if (y > h) v = WATER;
                        else if (y == h) v = h < SEA - 4 ? GRAVEL : beach ? SAND : snowy ? SNOW : rocky ? STONE : GRASS;
                        else if (y >= h - 3) v = beach ? SAND : (rocky || snowy) ? STONE : DIRT;
                        else {
                            v = STONE;
                            int o = r.nextInt(1000);
                            if (o < 14) v = COAL;
                            else if (o < 22 && y < 14) v = IRON;
                            else if (o < 26 && y < 8) v = GEM;
                        }
                        set(x, y, z, v);
                    }
                }
            for (int z = 3; z < D - 3; z++)
                for (int x = 3; x < W - 3; x++) {
                    int h = hm[z * W + x];
                    if (h <= SEA + 1 || h >= 30 || get(x, h, z) != GRASS) continue;
                    float dens = 4 + 30 * Math.max(0, fbm(x * 0.04f + 7, z * 0.04f, 2) + 0.1f);
                    if (r.nextInt(1000) >= dens) continue;
                    int th = 4 + r.nextInt(3);
                    for (int dy = th - 2; dy <= th + 1; dy++) {
                        int rad = dy < th ? 2 : 1;
                        for (int dz = -rad; dz <= rad; dz++)
                            for (int dx = -rad; dx <= rad; dx++) {
                                if (Math.abs(dx) == rad && Math.abs(dz) == rad && (rad == 1 || r.nextBoolean())) continue;
                                if (get(x + dx, h + dy, z + dz) == AIR) set(x + dx, h + dy, z + dz, LEAVES);
                            }
                    }
                    for (int dy = 1; dy <= th; dy++) set(x, h + dy, z, LOG);
                }
        }

        boolean load(File f) {
            if (!f.exists()) return false;
            try (DataInputStream in = new DataInputStream(new GZIPInputStream(new FileInputStream(f)))) {
                if (in.readInt() != 0x424C4B33 || in.readInt() != W || in.readInt() != H || in.readInt() != D) return false;
                in.readFully(b);
                return true;
            } catch (Exception e) {
                return false;
            }
        }

        void save(File f) {
            File tmp = new File(f.getPath() + ".tmp");
            try (DataOutputStream out = new DataOutputStream(new GZIPOutputStream(new FileOutputStream(tmp)))) {
                out.writeInt(0x424C4B33);
                out.writeInt(W);
                out.writeInt(H);
                out.writeInt(D);
                out.write(b);
            } catch (Exception e) {
                return;
            }
            //noinspection ResultOfMethodCallIgnored
            tmp.renameTo(f);
        }
    }

    // ---- textures, made in code like the PC game's TextureGen ----

    static Bitmap atlas() {
        Bitmap bm = Bitmap.createBitmap(128, 64, Bitmap.Config.ARGB_8888);
        int[][] base = {{0x5DA03A}, {0x8B5A2B}, {0x8B5A2B}, {0x8C8C8C}, {0xE3D49A}, {0x3F76E4}, {0x6B4E2E}, {0xA0824B}, {0x3A8A2A}, {0xB8945A},
                {0x7A7A7A}, {0xDDEEFF}, {0xA0442E}, {0xF4F8FF}, {0x8C8C8C}, {0x8C8C8C}, {0x8C8C8C}, {0x3A3A3A}, {0x8A8580}, {0xC62828},
                {0x1E5FC8}, {0xF2C81E}, {0xEDEDED}};
        for (int t = 0; t < 23; t++) {
            Random r = new Random(t * 31 + 5);
            int ox = (t % 8) * 16, oy = (t / 8) * 16;
            for (int y = 0; y < 16; y++)
                for (int x = 0; x < 16; x++) {
                    int c = base[t][0];
                    int alpha = 255;
                    float k = 0.86f + r.nextFloat() * 0.26f;
                    switch (t) {
                        case 1: // grass side: green top over dirt
                            if (y < 3 || (y == 3 && r.nextBoolean())) c = 0x5DA03A;
                            break;
                        case 5:
                            alpha = 170;
                            k = 0.92f + 0.1f * (float) Math.sin((x + y * 2) * 0.8);
                            break;
                        case 6:
                            if (x % 4 == 0) k *= 0.75f;
                            break;
                        case 7: {
                            float d = (float) Math.hypot(x - 7.5, y - 7.5);
                            if (((int) d) % 3 == 0) k *= 0.78f;
                            if (d > 7) c = 0x6B4E2E;
                            break;
                        }
                        case 8:
                            if (r.nextInt(6) == 0) alpha = 0;
                            break;
                        case 9:
                            if (y % 4 == 3) k *= 0.72f;
                            if ((y / 4) % 2 == 0 ? x == 5 : x == 12) k *= 0.75f;
                            break;
                        case 10:
                            if (r.nextInt(5) == 0 || x % 5 == 0 && y % 3 == 0) k *= 0.7f;
                            break;
                        case 11:
                            if (x == 0 || y == 0 || x == 15 || y == 15) alpha = 255;
                            else if (x == y + 3 || x == y + 4) {
                                alpha = 120;
                                c = 0xFFFFFF;
                            } else alpha = 0;
                            break;
                        case 12:
                            if (y % 4 == 3 || ((y / 4) % 2 == 0 ? x % 8 == 0 : x % 8 == 4)) {
                                c = 0xD8D0C0;
                                k = 1;
                            }
                            break;
                        case 14:
                        case 15:
                        case 16:
                            if (r.nextInt(6) == 0 && x > 1 && y > 1 && x < 14 && y < 14) {
                                c = t == 14 ? 0x202020 : t == 15 ? 0xD8AF93 : 0x4FE0D0;
                                k = 1;
                            }
                            break;
                        case 17:
                            k = 0.6f + r.nextFloat() * 0.8f;
                            break;
                        case 18:
                            k = 0.7f + r.nextFloat() * 0.5f;
                            break;
                        default:
                            break;
                    }
                    int rr = Math.min(255, (int) (((c >> 16) & 255) * k)), gg = Math.min(255, (int) (((c >> 8) & 255) * k)), bb = Math.min(255, (int) ((c & 255) * k));
                    bm.setPixel(ox + x, oy + y, Color.argb(alpha, rr, gg, bb));
                }
        }
        return bm;
    }

    // ---- the game ----

    static final class Play implements GLSurfaceView.Renderer {
        final MainActivity a;
        final boolean creative;
        final World world = new World();
        TextView timer, hud, modeBtn, flyBtn;
        private GLSurfaceView gl;
        private Bitmap atlasBmp;
        private LinearLayout hotbar;
        private final List<TextView> slots = new ArrayList<>();
        final int[] inv = new int[COUNT];
        volatile int selected;
        volatile boolean placeMode, flying, jumpHeld, downHeld;
        volatile float moveX, moveY, lookDX, lookDY;
        volatile boolean tapPending, holding;
        // player (feet position)
        float px = W / 2f, py = 40, pz = D / 2f, vy, yaw, pitch = -0.2f;
        boolean onGround;
        float breakProgress;
        int breakX = -1, breakY, breakZ;
        // GL objects
        private int prog, tex, aPos, aUv, aShade, uMvp, uCam, uFog, uFar, uLight, uColor, uSolid;
        private final int[][] vbo = new int[CX * CZ][2];
        private final int[][] count = new int[CX * CZ][2];
        private final boolean[] dirty = new boolean[CX * CZ];
        private final float[] proj = new float[16], view = new float[16], mvp = new float[16];
        private int sw = 1, sh = 1;
        private long last;
        private float dayTime = 0.3f;
        private String msg = "";
        private float msgT;
        private long lastSave = SystemClock.uptimeMillis();

        Play(MainActivity a, boolean creative) {
            this.a = a;
            this.creative = creative;
            flying = creative;
            if (!world.load(file(a, creative))) world.generate(creative ? 4242 : 777);
            String pos = a.prefs.getString(key(creative, "pos"), "");
            String[] ps = pos.split(",");
            if (ps.length == 5) {
                try {
                    px = Float.parseFloat(ps[0]);
                    py = Float.parseFloat(ps[1]);
                    pz = Float.parseFloat(ps[2]);
                    yaw = Float.parseFloat(ps[3]);
                    pitch = Float.parseFloat(ps[4]);
                } catch (NumberFormatException ignored) {
                }
            } else {
                py = topY((int) px, (int) pz) + 0.01f;
            }
            String iv = a.prefs.getString(key(creative, "inv"), "");
            if (!iv.isEmpty()) {
                String[] s = iv.split(",");
                for (int i = 0; i < Math.min(COUNT, s.length); i++) {
                    try {
                        inv[i] = Integer.parseInt(s[i]);
                    } catch (NumberFormatException ignored) {
                    }
                }
            }
            for (int i = 0; i < dirty.length; i++) dirty[i] = true;
            msg = creative ? "Creative: tap ⛏️/🧱 to switch between breaking and building" : "Survival: hold on a block to dig it, then build with what you collect";
            msgT = 6;
        }

        int topY(int x, int z) {
            for (int y = H - 1; y > 0; y--) if (solid(world.get(x, y, z))) return y + 1;
            return SEA + 1;
        }

        View build() {
            FrameLayout frame = new FrameLayout(a);
            frame.setBackgroundColor(Color.BLACK);
            gl = new GLSurfaceView(a);
            gl.setEGLContextClientVersion(2);
            gl.setPreserveEGLContextOnPause(true);
            gl.setRenderer(this);
            gl.setOnTouchListener(new Look());
            frame.addView(gl, new FrameLayout.LayoutParams(Ui.MATCH, Ui.MATCH));
            atlasBmp = atlas();

            TextView cross = Ui.text(a, "✚", 22, 0xCCFFFFFF, false);
            frame.addView(cross, new FrameLayout.LayoutParams(Ui.WRAP, Ui.WRAP, Gravity.CENTER));

            LinearLayout top = new LinearLayout(a);
            top.setGravity(Gravity.CENTER_VERTICAL);
            top.setPadding(Ui.dp(a, 6), Ui.dp(a, 4), Ui.dp(a, 6), 0);
            TextView back = Ui.circleButton(a, "←", 20, a::onBackPressed);
            top.addView(back, Ui.lp(a, Ui.dp(a, 44), Ui.dp(a, 44), 0, 2));
            hud = Ui.text(a, "", 13, Color.WHITE, true);
            hud.setShadowLayer(4, 0, 1, Color.BLACK);
            top.addView(hud, Ui.lp(0, Ui.WRAP, 1));
            timer = Ui.text(a, "", 12, Color.WHITE, true);
            timer.setShadowLayer(4, 0, 1, Color.BLACK);
            top.addView(timer);
            frame.addView(top, new FrameLayout.LayoutParams(Ui.MATCH, Ui.WRAP, Gravity.TOP));

            Stick stick = new Stick(a);
            FrameLayout.LayoutParams slp = new FrameLayout.LayoutParams(Ui.dp(a, 170), Ui.dp(a, 170), Gravity.BOTTOM | Gravity.START);
            slp.leftMargin = Ui.dp(a, 12);
            slp.bottomMargin = Ui.dp(a, 12);
            frame.addView(stick, slp);

            LinearLayout right = new LinearLayout(a);
            right.setOrientation(LinearLayout.VERTICAL);
            right.setGravity(Gravity.END);
            modeBtn = pad("⛏️", () -> {
                placeMode = !placeMode;
                modeBtn.setText(placeMode ? "🧱" : "⛏️");
                say(placeMode ? "Build mode: tap to place" : "Dig mode: " + (creative ? "tap" : "hold") + " to break");
            });
            right.addView(modeBtn, Ui.lp(a, Ui.dp(a, 56), Ui.dp(a, 56), 0, 4));
            if (creative) {
                flyBtn = pad("🕊️", () -> {
                    flying = !flying;
                    flyBtn.setAlpha(flying ? 1f : 0.55f);
                    say(flying ? "Flying" : "Walking");
                });
                right.addView(flyBtn, Ui.lp(a, Ui.dp(a, 56), Ui.dp(a, 56), 0, 4));
                TextView down = pad("⤓", null);
                down.setOnTouchListener((v, e) -> {
                    downHeld = e.getActionMasked() != MotionEvent.ACTION_UP && e.getActionMasked() != MotionEvent.ACTION_CANCEL;
                    return true;
                });
                right.addView(down, Ui.lp(a, Ui.dp(a, 56), Ui.dp(a, 56), 0, 4));
            } else {
                right.addView(pad("🎒", this::craft), Ui.lp(a, Ui.dp(a, 56), Ui.dp(a, 56), 0, 4));
            }
            TextView jump = pad("⤒", null);
            jump.setOnTouchListener((v, e) -> {
                jumpHeld = e.getActionMasked() != MotionEvent.ACTION_UP && e.getActionMasked() != MotionEvent.ACTION_CANCEL;
                return true;
            });
            right.addView(jump, Ui.lp(a, Ui.dp(a, 64), Ui.dp(a, 64), 0, 4));
            FrameLayout.LayoutParams rlp = new FrameLayout.LayoutParams(Ui.WRAP, Ui.WRAP, Gravity.BOTTOM | Gravity.END);
            rlp.rightMargin = Ui.dp(a, 10);
            rlp.bottomMargin = Ui.dp(a, 70);
            frame.addView(right, rlp);

            HorizontalScrollView hs = new HorizontalScrollView(a);
            hs.setHorizontalScrollBarEnabled(false);
            hotbar = new LinearLayout(a);
            hotbar.setPadding(Ui.dp(a, 4), Ui.dp(a, 4), Ui.dp(a, 4), Ui.dp(a, 4));
            hotbar.setBackground(Ui.round(0x66000000, Ui.dp(a, 10)));
            hs.addView(hotbar);
            FrameLayout.LayoutParams hlp = new FrameLayout.LayoutParams(Ui.WRAP, Ui.WRAP, Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
            hlp.bottomMargin = Ui.dp(a, 6);
            hlp.leftMargin = Ui.dp(a, 190);
            hlp.rightMargin = Ui.dp(a, 80);
            frame.addView(hs, hlp);
            fillHotbar();
            return frame;
        }

        private TextView pad(String s, Runnable r) {
            TextView t = Ui.text(a, s, 24, Color.WHITE, true);
            t.setGravity(Gravity.CENTER);
            t.setBackground(Ui.round(0x77000000, Ui.dp(a, 30)));
            if (r != null) Ui.click(t, r);
            return t;
        }

        private void say(String s) {
            msg = s;
            msgT = 2.5f;
        }

        /** Hotbar: every block in Creative; in Survival only what you have, with counts. */
        void fillHotbar() {
            hotbar.removeAllViews();
            slots.clear();
            for (final byte blk : PALETTE) {
                if (!creative && inv[blk] <= 0) continue;
                if (blk == WATER && !creative) continue;
                int t = TEX[blk][1];
                Bitmap icon = Bitmap.createScaledBitmap(Bitmap.createBitmap(atlasBmp, (t % 8) * 16, (t / 8) * 16, 16, 16), 48, 48, false);
                TextView s = Ui.text(a, creative ? "" : String.valueOf(inv[blk]), 12, Color.WHITE, true);
                s.setGravity(Gravity.BOTTOM | Gravity.END);
                s.setShadowLayer(3, 0, 1, Color.BLACK);
                s.setPadding(0, 0, Ui.dp(a, 3), 0);
                BitmapDrawable d = new BitmapDrawable(a.getResources(), icon);
                d.setFilterBitmap(false);
                s.setBackground(d);
                s.setTag((int) blk);
                s.setOnClickListener(v -> {
                    selected = blk;
                    placeMode = true;
                    modeBtn.setText("🧱");
                    highlight();
                    say(NAME[blk]);
                });
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(Ui.dp(a, 40), Ui.dp(a, 40));
                lp.setMargins(Ui.dp(a, 3), 0, Ui.dp(a, 3), 0);
                hotbar.addView(s, lp);
                slots.add(s);
            }
            if (slots.isEmpty()) hotbar.addView(Ui.text(a, "  Dig blocks to collect them  ", 13, Color.WHITE, true));
            else if (selected == 0 || (!creative && inv[selected] <= 0)) selected = (Integer) slots.get(0).getTag();
            highlight();
        }

        private void highlight() {
            for (TextView s : slots) {
                boolean on = (Integer) s.getTag() == selected;
                s.setScaleX(on ? 1.15f : 1f);
                s.setScaleY(on ? 1.15f : 1f);
                s.setAlpha(on ? 1f : 0.75f);
            }
        }

        private void craft() {
            final List<int[]> can = new ArrayList<>();
            List<String> labels = new ArrayList<>();
            for (int[] r : RECIPES) {
                boolean ok = true;
                StringBuilder need = new StringBuilder();
                for (int i = 2; i < r.length; i += 2) {
                    if (inv[r[i]] < r[i + 1]) ok = false;
                    need.append(need.length() > 0 ? " + " : "").append(r[i + 1]).append(" ").append(NAME[r[i]]);
                }
                labels.add((ok ? "✅ " : "▫️ ") + r[1] + " " + NAME[r[0]] + "  ←  " + need);
                can.add(ok ? r : null);
            }
            StringBuilder have = new StringBuilder();
            for (int i = 1; i < COUNT; i++) if (inv[i] > 0) have.append(NAME[i]).append(" ").append(inv[i]).append(", ");
            new AlertDialog.Builder(a).setTitle("🎒 Craft  (you have: " + (have.length() == 0 ? "nothing yet" : have.substring(0, have.length() - 2)) + ")")
                    .setItems(labels.toArray(new String[0]), (d, w) -> {
                        int[] r = can.get(w);
                        if (r == null) {
                            a.speaker.say("You need more blocks for that.");
                            return;
                        }
                        for (int i = 2; i < r.length; i += 2) inv[r[i]] -= r[i + 1];
                        inv[r[0]] += r[1];
                        selected = r[0];
                        fillHotbar();
                        a.speaker.say("You made " + r[1] + " " + NAME[r[0]] + ".");
                        a.addStars(1);
                    }).setNegativeButton("Close", null).show();
        }

        void save() {
            world.save(file(a, creative));
            StringBuilder s = new StringBuilder();
            for (int i = 0; i < COUNT; i++) s.append(inv[i]).append(i < COUNT - 1 ? "," : "");
            a.prefs.edit().putString(key(creative, "pos"), px + "," + py + "," + pz + "," + yaw + "," + pitch)
                    .putString(key(creative, "inv"), s.toString()).apply();
        }

        void pause() {
            save();
            if (gl != null) gl.onPause();
            a.setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_PORTRAIT);
        }

        void resume() {
            a.setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE);
            if (gl != null) gl.onResume();
        }

        // ---- touch ----

        /** Right side of the screen: drag to look around, tap (Creative) or hold (Survival) to act at the cross. */
        final class Look implements View.OnTouchListener {
            float lx, ly, sx, sy;
            long down;
            int id = -1;

            @Override
            public boolean onTouch(View v, MotionEvent e) {
                int act = e.getActionMasked();
                if (act == MotionEvent.ACTION_DOWN || act == MotionEvent.ACTION_POINTER_DOWN) {
                    if (id != -1) return true;
                    int i = e.getActionIndex();
                    id = e.getPointerId(i);
                    lx = sx = e.getX(i);
                    ly = sy = e.getY(i);
                    down = SystemClock.uptimeMillis();
                    holding = !placeMode;
                } else if (act == MotionEvent.ACTION_MOVE && id != -1) {
                    int i = e.findPointerIndex(id);
                    if (i < 0) return true;
                    lookDX += e.getX(i) - lx;
                    lookDY += e.getY(i) - ly;
                    lx = e.getX(i);
                    ly = e.getY(i);
                    if (Math.hypot(lx - sx, ly - sy) > Ui.dp(a, 14)) holding = false;
                } else if (act == MotionEvent.ACTION_UP || act == MotionEvent.ACTION_CANCEL
                        || (act == MotionEvent.ACTION_POINTER_UP && e.getPointerId(e.getActionIndex()) == id)) {
                    int i = act == MotionEvent.ACTION_POINTER_UP ? e.getActionIndex() : Math.max(0, e.findPointerIndex(id));
                    boolean tap = SystemClock.uptimeMillis() - down < 300 && Math.hypot(e.getX(i) - sx, e.getY(i) - sy) < Ui.dp(a, 14);
                    if (tap && (placeMode || creative)) tapPending = true;
                    holding = false;
                    id = -1;
                }
                return true;
            }
        }

        /** The walking stick under the left thumb. */
        final class Stick extends View {
            private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
            private float kx, ky;

            Stick(Context c) {
                super(c);
            }

            @Override
            public boolean onTouchEvent(MotionEvent e) {
                float r = getWidth() / 2f;
                if (e.getActionMasked() == MotionEvent.ACTION_UP || e.getActionMasked() == MotionEvent.ACTION_CANCEL) {
                    kx = ky = 0;
                } else {
                    kx = (e.getX() - r) / r;
                    ky = (e.getY() - r) / r;
                    float len = (float) Math.hypot(kx, ky);
                    if (len > 1) {
                        kx /= len;
                        ky /= len;
                    }
                }
                moveX = kx;
                moveY = -ky;
                invalidate();
                return true;
            }

            @Override
            protected void onDraw(Canvas c) {
                float r = getWidth() / 2f;
                p.setColor(0x44FFFFFF);
                c.drawCircle(r, r, r * 0.95f, p);
                p.setColor(0x99FFFFFF);
                c.drawCircle(r + kx * r * 0.6f, r + ky * r * 0.6f, r * 0.35f, p);
            }
        }

        // ---- GL ----

        private static final String VS = "uniform mat4 uMvp; uniform vec3 uCam;"
                + "attribute vec3 aPos; attribute vec2 aUv; attribute float aShade;"
                + "varying vec2 vUv; varying float vShade; varying float vDist;"
                + "void main(){ gl_Position = uMvp * vec4(aPos, 1.0); vUv = aUv; vShade = aShade; vDist = length(aPos - uCam); }";
        private static final String FS = "precision mediump float;"
                + "uniform sampler2D uTex; uniform vec3 uFog; uniform float uFar; uniform float uLight; uniform vec4 uColor; uniform float uSolid;"
                + "varying vec2 vUv; varying float vShade; varying float vDist;"
                + "void main(){ if (uSolid > 0.5) { gl_FragColor = uColor; return; }"
                + " vec4 c = texture2D(uTex, vUv); if (c.a < 0.1) discard;"
                + " float f = clamp((vDist - uFar * 0.5) / (uFar * 0.5), 0.0, 1.0);"
                + " gl_FragColor = vec4(mix(c.rgb * vShade * uLight, uFog, f), c.a); }";

        private int shader(int type, String src) {
            int s = GLES20.glCreateShader(type);
            GLES20.glShaderSource(s, src);
            GLES20.glCompileShader(s);
            return s;
        }

        @Override
        public void onSurfaceCreated(GL10 unused, EGLConfig config) {
            prog = GLES20.glCreateProgram();
            GLES20.glAttachShader(prog, shader(GLES20.GL_VERTEX_SHADER, VS));
            GLES20.glAttachShader(prog, shader(GLES20.GL_FRAGMENT_SHADER, FS));
            GLES20.glLinkProgram(prog);
            aPos = GLES20.glGetAttribLocation(prog, "aPos");
            aUv = GLES20.glGetAttribLocation(prog, "aUv");
            aShade = GLES20.glGetAttribLocation(prog, "aShade");
            uMvp = GLES20.glGetUniformLocation(prog, "uMvp");
            uCam = GLES20.glGetUniformLocation(prog, "uCam");
            uFog = GLES20.glGetUniformLocation(prog, "uFog");
            uFar = GLES20.glGetUniformLocation(prog, "uFar");
            uLight = GLES20.glGetUniformLocation(prog, "uLight");
            uColor = GLES20.glGetUniformLocation(prog, "uColor");
            uSolid = GLES20.glGetUniformLocation(prog, "uSolid");
            int[] t = new int[1];
            GLES20.glGenTextures(1, t, 0);
            tex = t[0];
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, tex);
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_NEAREST);
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_NEAREST);
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE);
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE);
            GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, atlasBmp, 0);
            for (int i = 0; i < vbo.length; i++) {
                int[] ids = new int[2];
                GLES20.glGenBuffers(2, ids, 0);
                vbo[i] = ids;
                dirty[i] = true;
            }
            GLES20.glEnable(GLES20.GL_DEPTH_TEST);
            last = SystemClock.uptimeMillis();
        }

        @Override
        public void onSurfaceChanged(GL10 unused, int w, int h) {
            sw = w;
            sh = Math.max(1, h);
            GLES20.glViewport(0, 0, w, h);
        }

        private float[] buf = new float[60000];
        private float[] wbuf = new float[20000];
        private int n, wn;

        private void mesh(int ci) {
            int cx = ci % CX, cz = ci / CX;
            n = 0;
            wn = 0;
            for (int y = 0; y < H; y++)
                for (int z = cz * CS; z < cz * CS + CS; z++)
                    for (int x = cx * CS; x < cx * CS + CS; x++) {
                        byte bl = world.b[World.idx(x, y, z)];
                        if (bl == AIR) continue;
                        for (int f = 0; f < 6; f++) {
                            byte nb = world.get(x + DX[f], y + DY[f], z + DZ[f]);
                            if (bl == WATER) {
                                if (nb != AIR) continue;
                            } else if (opaque(nb) || (nb == bl && (bl == GLASS || bl == LEAVES))) continue;
                            if (y == 0 && f == 5) continue;
                            face(bl, x, y, z, f, bl == WATER);
                        }
                    }
            upload(vbo[ci][0], buf, n);
            upload(vbo[ci][1], wbuf, wn);
            count[ci][0] = n / 6;
            count[ci][1] = wn / 6;
        }

        private void upload(int id, float[] data, int len) {
            GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, id);
            if (len == 0) {
                GLES20.glBufferData(GLES20.GL_ARRAY_BUFFER, 4, null, GLES20.GL_STATIC_DRAW);
                return;
            }
            FloatBuffer fb = ByteBuffer.allocateDirect(len * 4).order(ByteOrder.nativeOrder()).asFloatBuffer();
            fb.put(data, 0, len).position(0);
            GLES20.glBufferData(GLES20.GL_ARRAY_BUFFER, len * 4, fb, GLES20.GL_STATIC_DRAW);
        }

        static final int[] DX = {1, -1, 0, 0, 0, 0}, DY = {0, 0, 0, 0, 1, -1}, DZ = {0, 0, 1, -1, 0, 0};
        static final float[] SHADE = {0.8f, 0.8f, 0.68f, 0.68f, 1f, 0.55f};
        /** Four corners per face (x, y, z offsets); the last two are the top edge for side faces. */
        static final float[][] CORNERS = {
                {1, 0, 1, 1, 0, 0, 1, 1, 0, 1, 1, 1}, {0, 0, 0, 0, 0, 1, 0, 1, 1, 0, 1, 0},
                {0, 0, 1, 1, 0, 1, 1, 1, 1, 0, 1, 1}, {1, 0, 0, 0, 0, 0, 0, 1, 0, 1, 1, 0},
                {0, 1, 1, 1, 1, 1, 1, 1, 0, 0, 1, 0}, {0, 0, 0, 1, 0, 0, 1, 0, 1, 0, 0, 1}};

        private void face(byte bl, int x, int y, int z, int f, boolean water) {
            int t = TEX[bl][f == 4 ? 0 : f == 5 ? 2 : 1];
            float e = 0.5f / 128f, u0 = (t % 8) / 8f + e, u1 = (t % 8 + 1) / 8f - e, v0 = (t / 8) / 4f + e / 2, v1 = (t / 8 + 1) / 4f - e / 2;
            float[] uv = {u0, v1, u1, v1, u1, v0, u0, v0};
            float[] c = CORNERS[f];
            boolean lower = water && world.get(x, y + 1, z) != WATER;
            if (water && wn + 36 > wbuf.length) wbuf = java.util.Arrays.copyOf(wbuf, wbuf.length * 2);
            if (!water && n + 36 > buf.length) buf = java.util.Arrays.copyOf(buf, buf.length * 2);
            float[] out = water ? wbuf : buf;
            int at = water ? wn : n;
            int[] order = {0, 1, 2, 0, 2, 3};
            for (int k : order) {
                out[at++] = x + c[k * 3];
                out[at++] = y + c[k * 3 + 1] - (lower && c[k * 3 + 1] > 0 ? 0.12f : 0);
                out[at++] = z + c[k * 3 + 2];
                out[at++] = uv[k * 2];
                out[at++] = uv[k * 2 + 1];
                out[at++] = SHADE[f];
            }
            if (water) wn = at;
            else n = at;
        }

        private void markAround(int x, int z) {
            for (int dz = -1; dz <= 1; dz++)
                for (int dx = -1; dx <= 1; dx++) {
                    int cx = (x + dx) / CS, cz = (z + dz) / CS;
                    if (x + dx >= 0 && z + dz >= 0 && cx < CX && cz < CZ) dirty[cz * CX + cx] = true;
                }
        }

        @Override
        public void onDrawFrame(GL10 unused) {
            long now = SystemClock.uptimeMillis();
            float dt = Math.min(0.05f, (now - last) / 1000f);
            last = now;
            update(dt);
            int built = 0;
            for (int i = 0; i < dirty.length && built < 4; i++)
                if (dirty[i]) {
                    dirty[i] = false;
                    mesh(i);
                    built++;
                }
            // day and night: a full day lasts 8 minutes
            dayTime = (dayTime + dt / 480f) % 1f;
            float sun = (float) Math.max(0, Math.sin(dayTime * 2 * Math.PI));
            float light = 0.35f + 0.65f * Math.min(1f, sun * 2.5f);
            float fr = 0.53f * light, fg = 0.75f * light, fb = 0.98f * light;
            GLES20.glClearColor(fr, fg, fb, 1f);
            GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT | GLES20.GL_DEPTH_BUFFER_BIT);

            float far = 56f;
            Matrix.perspectiveM(proj, 0, 70f, sw / (float) sh, 0.08f, far + 8);
            float ex = px, ey = py + 1.6f, ez = pz;
            float fx = (float) (Math.sin(yaw) * Math.cos(pitch)), fy = (float) Math.sin(pitch), fz = (float) (-Math.cos(yaw) * Math.cos(pitch));
            Matrix.setLookAtM(view, 0, ex, ey, ez, ex + fx, ey + fy, ez + fz, 0, 1, 0);
            Matrix.multiplyMM(mvp, 0, proj, 0, view, 0);

            GLES20.glUseProgram(prog);
            GLES20.glUniformMatrix4fv(uMvp, 1, false, mvp, 0);
            GLES20.glUniform3f(uCam, ex, ey, ez);
            GLES20.glUniform3f(uFog, fr, fg, fb);
            GLES20.glUniform1f(uFar, far);
            GLES20.glUniform1f(uLight, light);
            GLES20.glUniform1f(uSolid, 0);
            GLES20.glUniform4f(uColor, 1, 1, 1, 1);
            GLES20.glActiveTexture(GLES20.GL_TEXTURE0);
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, tex);
            GLES20.glDisable(GLES20.GL_BLEND);
            GLES20.glDepthMask(true);
            for (int pass = 0; pass < 2; pass++) {
                if (pass == 1) {
                    GLES20.glEnable(GLES20.GL_BLEND);
                    GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA);
                    GLES20.glDepthMask(false);
                }
                for (int i = 0; i < vbo.length; i++) {
                    if (count[i][pass] == 0) continue;
                    float ccx = (i % CX) * CS + CS / 2f, ccz = (i / CX) * CS + CS / 2f;
                    if (Math.hypot(ccx - ex, ccz - ez) > far + CS) continue;
                    GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, vbo[i][pass]);
                    GLES20.glEnableVertexAttribArray(aPos);
                    GLES20.glVertexAttribPointer(aPos, 3, GLES20.GL_FLOAT, false, 24, 0);
                    GLES20.glEnableVertexAttribArray(aUv);
                    GLES20.glVertexAttribPointer(aUv, 2, GLES20.GL_FLOAT, false, 24, 12);
                    GLES20.glEnableVertexAttribArray(aShade);
                    GLES20.glVertexAttribPointer(aShade, 1, GLES20.GL_FLOAT, false, 24, 20);
                    GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, count[i][pass]);
                }
            }
            GLES20.glDepthMask(true);
            GLES20.glDisable(GLES20.GL_BLEND);
            outline();
        }

        private final float[] lines = new float[24 * 6];
        private FloatBuffer lineBuf;

        /** A dark frame round the block under the cross. */
        private void outline() {
            int[] hit = ray();
            if (hit == null) return;
            float x0 = hit[0] - 0.004f, y0 = hit[1] - 0.004f, z0 = hit[2] - 0.004f, x1 = hit[0] + 1.004f, y1 = hit[1] + 1.004f, z1 = hit[2] + 1.004f;
            float[][] p = {{x0, y0, z0}, {x1, y0, z0}, {x1, y0, z1}, {x0, y0, z1}, {x0, y1, z0}, {x1, y1, z0}, {x1, y1, z1}, {x0, y1, z1}};
            int[] e = {0, 1, 1, 2, 2, 3, 3, 0, 4, 5, 5, 6, 6, 7, 7, 4, 0, 4, 1, 5, 2, 6, 3, 7};
            int k = 0;
            for (int i : e) {
                lines[k++] = p[i][0];
                lines[k++] = p[i][1];
                lines[k++] = p[i][2];
                lines[k++] = 0;
                lines[k++] = 0;
                lines[k++] = 1;
            }
            if (lineBuf == null) lineBuf = ByteBuffer.allocateDirect(lines.length * 4).order(ByteOrder.nativeOrder()).asFloatBuffer();
            lineBuf.position(0);
            lineBuf.put(lines).position(0);
            GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0);
            GLES20.glUniform1f(uSolid, 1);
            GLES20.glUniform4f(uColor, breakProgress > 0 ? 1f : 0.1f, breakProgress > 0 ? 0.9f : 0.1f, 0.1f, 1f);
            GLES20.glLineWidth(3f);
            lineBuf.position(0);
            GLES20.glVertexAttribPointer(aPos, 3, GLES20.GL_FLOAT, false, 24, lineBuf);
            GLES20.glDisableVertexAttribArray(aUv);
            GLES20.glDisableVertexAttribArray(aShade);
            GLES20.glDrawArrays(GLES20.GL_LINES, 0, 24);
            GLES20.glUniform1f(uSolid, 0);
        }

        /** Block under the cross within reach: x, y, z, then the empty cell in front of it. */
        private int[] ray() {
            float ox = px, oy = py + 1.6f, oz = pz;
            float dx = (float) (Math.sin(yaw) * Math.cos(pitch)), dy = (float) Math.sin(pitch), dz = (float) (-Math.cos(yaw) * Math.cos(pitch));
            int lx = (int) Math.floor(ox), ly = (int) Math.floor(oy), lz = (int) Math.floor(oz);
            for (float t = 0; t < 6f; t += 0.02f) {
                int x = (int) Math.floor(ox + dx * t), y = (int) Math.floor(oy + dy * t), z = (int) Math.floor(oz + dz * t);
                if (x == lx && y == ly && z == lz) continue;
                byte b = world.get(x, y, z);
                if (b != AIR && b != WATER && y >= 0) return new int[]{x, y, z, lx, ly, lz};
                lx = x;
                ly = y;
                lz = z;
            }
            return null;
        }

        private boolean blocked(float x, float y, float z) {
            float r = 0.3f;
            for (int bx = (int) Math.floor(x - r); bx <= (int) Math.floor(x + r); bx++)
                for (int by = (int) Math.floor(y); by <= (int) Math.floor(y + 1.7f); by++)
                    for (int bz = (int) Math.floor(z - r); bz <= (int) Math.floor(z + r); bz++)
                        if (solid(world.get(bx, by, bz)) || bx < 0 || bz < 0 || bx >= W || bz >= D) return true;
            return false;
        }

        private void update(float dt) {
            // look
            float k = 0.0045f;
            yaw += lookDX * k;
            pitch = Math.max(-1.5f, Math.min(1.5f, pitch - lookDY * k));
            lookDX = lookDY = 0;
            // walk
            boolean inWater = world.get((int) px, (int) (py + 0.5f), (int) pz) == WATER;
            float speed = (flying ? 8f : 4.3f) * (inWater ? 0.55f : 1f);
            float fx = (float) Math.sin(yaw), fz = (float) -Math.cos(yaw), rx = (float) Math.cos(yaw), rz = (float) Math.sin(yaw);
            float mx = (fx * moveY + rx * moveX) * speed * dt, mz = (fz * moveY + rz * moveX) * speed * dt;
            if (!blocked(px + mx, py, pz)) px += mx;
            else if (onGround && !blocked(px + mx, py + 1.05f, pz) && !blocked(px, py + 1.05f, pz) && !flying) py += 1.05f; // step up one block
            if (!blocked(px, py, pz + mz)) pz += mz;
            else if (onGround && !blocked(px, py + 1.05f, pz + mz) && !blocked(px, py + 1.05f, pz) && !flying) py += 1.05f;
            // up and down
            if (flying) {
                vy = jumpHeld ? 7f : downHeld ? -7f : 0f;
            } else if (inWater) {
                vy = jumpHeld ? 3.5f : Math.max(vy - 9f * dt, -2.5f);
            } else {
                vy -= 24f * dt;
                if (jumpHeld && onGround) vy = 8.2f;
            }
            float ny = py + vy * dt;
            if (blocked(px, ny, pz)) {
                if (vy < 0) {
                    onGround = true;
                    py = (float) Math.floor(ny) + 1;
                    if (blocked(px, py, pz)) py = ny - vy * dt;
                }
                vy = 0;
            } else {
                py = ny;
                onGround = false;
            }
            if (py < -10) {
                py = topY((int) px, (int) pz) + 1;
                vy = 0;
            }
            if (py > H + 10) py = H + 10;
            // dig and build
            if (tapPending) {
                tapPending = false;
                int[] hit = ray();
                if (hit != null) {
                    if (placeMode) place(hit);
                    else dig(hit[0], hit[1], hit[2]);
                }
            }
            if (holding && !creative && !placeMode) {
                int[] hit = ray();
                if (hit == null) breakProgress = 0;
                else {
                    if (hit[0] != breakX || hit[1] != breakY || hit[2] != breakZ) {
                        breakProgress = 0;
                        breakX = hit[0];
                        breakY = hit[1];
                        breakZ = hit[2];
                    }
                    breakProgress += dt / HARD[world.get(hit[0], hit[1], hit[2])];
                    if (breakProgress >= 1) {
                        dig(hit[0], hit[1], hit[2]);
                        breakProgress = 0;
                    }
                }
            } else breakProgress = 0;
            // heads-up text
            if (msgT > 0) msgT -= dt;
            final String text = (creative ? "🎨 Creative" : "⛏️ Survival") + "   📍 " + (int) px + ", " + (int) py + ", " + (int) pz
                    + (breakProgress > 0 ? "   ⛏️ " + (int) (breakProgress * 100) + "%" : "")
                    + (msgT > 0 ? "\n" + msg : "");
            if (!text.equals(lastHud)) {
                lastHud = text;
                hud.post(() -> hud.setText(text));
            }
            if (SystemClock.uptimeMillis() - lastSave > 60000) {
                lastSave = SystemClock.uptimeMillis();
                hud.post(this::save);
            }
        }

        private String lastHud = "";

        private void dig(int x, int y, int z) {
            byte b = world.get(x, y, z);
            if (b == AIR || b == WATER || b == BEDROCK) return;
            world.set(x, y, z, AIR);
            // water next to the hole flows in
            for (int f = 0; f < 5; f++) if (f != 5 && world.get(x + DX[f], y + DY[f], z + DZ[f]) == WATER) {
                world.set(x, y, z, WATER);
                break;
            }
            markAround(x, z);
            if (!creative && DROP[b] != AIR) {
                inv[DROP[b]]++;
                final byte d = DROP[b];
                hud.post(() -> {
                    fillHotbar();
                    say("+1 " + NAME[d]);
                });
            }
        }

        private void place(int[] hit) {
            int x = hit[3], y = hit[4], z = hit[5];
            byte s = (byte) selected;
            if (s == AIR || y < 0 || y >= H || x < 0 || z < 0 || x >= W || z >= D) return;
            if (!creative && inv[s] <= 0) {
                hud.post(() -> say("You have no " + NAME[s] + " left"));
                return;
            }
            // not inside yourself
            if (s != WATER && x >= Math.floor(px - 0.3f) && x <= Math.floor(px + 0.3f) && z >= Math.floor(pz - 0.3f) && z <= Math.floor(pz + 0.3f)
                    && y >= Math.floor(py) && y <= Math.floor(py + 1.7f)) return;
            byte here = world.get(x, y, z);
            if (here != AIR && here != WATER) return;
            world.set(x, y, z, s);
            markAround(x, z);
            if (!creative) {
                inv[s]--;
                hud.post(this::fillHotbar);
            }
        }
    }
}
