package net.lal.backrooms.facility.client;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import com.mojang.blaze3d.platform.NativeImage;

import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.facility.FacilityConfig;
import net.lal.backrooms.facility.WatchEntity;
import net.lal.backrooms.momo.MomoApparition;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.DataLayer;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.chunk.PalettedContainer;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * What the facility's cameras see. The game's own renderer isn't run again for them: the blocks round a camera are copied a couple of times a second, and one
 * worker thread sends a ray through them for every pixel of a small black and white picture, with the blocks' own textures. So it costs the game's
 * main thread hardly anything, and only cameras somebody has on a screen in front of them are worked out at all, the nearest screens first.
 */
public final class Feeds {
    private Feeds() {}

    /** Blocks a camera sees, and how wide (degrees). */
    static final int SIGHT = 44;
    private static final double FOV = 74;
    private static final int R = 3, N = R * 2 + 1;

    /** One camera's picture. */
    static final class Feed {
        final BlockPos cam;
        final Identifier id;
        DynamicTexture tex;
        int w, h;
        long wanted = -100, begun = -100, copied = -100;
        double near;
        boolean signal, drawn;
        Scene scene;
        volatile byte[] done;
        volatile boolean busy;

        Feed(BlockPos p) { cam = p; id = Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "camera_feed/" + Long.toHexString(p.asLong())); }
    }

    /** The blocks and the light near a camera, as they were. */
    private static final class Scene {
        int sx, sy, sz, dark;
        @SuppressWarnings("unchecked") final PalettedContainer<BlockState>[] at = new PalettedContainer[N * N * N];
        final DataLayer[] block = new DataLayer[N * N * N], sky = new DataLayer[N * N * N];
        boolean hasSky;
    }

    /** Somebody or something in the picture: boxes in its own space, turned to face its way, and a tone for each. */
    private record Body(AABB all, double x, double y, double z, double sin, double cos, double[][] parts) {}

    private static final Map<BlockPos, Feed> ALL = new HashMap<>();
    private static ExecutorService worker;
    /** For the tests and for telling what it costs: pictures made, and nanoseconds spent on them by the worker and by the main thread. */
    public static volatile long made, workerNanos;
    public static long mainNanos;
    public static int live;
    /** Pixels of the last picture with somebody in them. */
    public static volatile int figures;

    /** A screen wants this camera, this frame. Its picture, or null if there isn't one yet (or it's one too many). */
    static Feed want(BlockPos cam, double away) {
        Minecraft mc = Minecraft.getInstance();
        Feed f = ALL.computeIfAbsent(cam, Feed::new);
        long now = mc.level.getGameTime();
        f.near = f.wanted == now ? Math.min(f.near, away) : away;
        f.wanted = now;
        return f;
    }

    static void tick(Minecraft mc) {
        if (ALL.isEmpty()) return;
        long t0 = System.nanoTime();
        if (mc.level == null) { clear(); return; }
        long now = mc.level.getGameTime();
        ALL.values().removeIf(f -> { if (now - f.wanted < 100 && now >= f.wanted || f.busy) return false; drop(f); return true; });
        FacilityConfig c = FacilityConfig.get();
        List<Feed> on = new ArrayList<>(ALL.values().stream().filter(f -> now - f.wanted <= 4).sorted(Comparator.comparingDouble(f -> f.near)).toList());
        int most = Math.max(0, c.cameraFeeds), every = (int) Math.max(1, Math.round(20 / Math.clamp(c.cameraFrames, .2, 20)));
        int good = 0;
        for (int i = 0; i < on.size(); i++) {
            Feed f = on.get(i);
            byte[] d = f.done;
            if (d != null) { f.done = null; show(f, d, now); }
            if (i >= most) { f.signal = false; continue; }
            if (!(mc.level.isLoaded(f.cam) && mc.level.getBlockEntity(f.cam) instanceof WatchEntity w)) { f.signal = false; continue; }
            f.signal = true;
            good++;
            if (f.busy || now - f.begun < every) continue;
            f.begun = now;
            begin(mc.level, f, w, now, Math.clamp(c.cameraWidth, 32, 320), Math.clamp(c.cameraHeight, 24, 240));
        }
        live = good;
        mainNanos += System.nanoTime() - t0;
    }

    private static void drop(Feed f) { if (f.tex != null) Minecraft.getInstance().getTextureManager().release(f.id); f.tex = null; }

    static void clear() { ALL.values().forEach(Feeds::drop); ALL.clear(); }

    // ---- on the main thread --------------------------------------------------------------------------------------------------------------

    private static void begin(ClientLevel L, Feed f, WatchEntity cam, long now, int w, int h) {
        Vec3 eye = cam.eye(now);
        float[] aim = cam.aim(now);
        if (f.scene == null || now - f.copied >= 10) { f.scene = copy(L, eye); f.copied = now; }
        List<Body> who = new ArrayList<>();
        for (Entity e : L.getEntities((Entity) null, new AABB(eye, eye).inflate(SIGHT), e -> e instanceof LivingEntity && !e.isSpectator() && !e.isInvisible())) {
            if (e.getId() < 0 || e instanceof MomoApparition) continue;                                                       // what only one person sees isn't there
            who.add(body((LivingEntity) e));
        }
        f.busy = true;
        Scene s = f.scene;
        if (worker == null) worker = Executors.newSingleThreadExecutor(r -> { Thread t = new Thread(r, "Backrooms cameras"); t.setDaemon(true); t.setPriority(Thread.MIN_PRIORITY); return t; });
        worker.execute(() -> {
            long t0 = System.nanoTime();
            try { f.done = draw(s, eye, aim, who, w, h); f.w = w; f.h = h; }
            catch (Throwable x) { BackroomsMod.LOGGER.warn("A camera's picture went wrong: {}", x.toString()); }
            finally { workerNanos += System.nanoTime() - t0; made++; f.busy = false; }
        });
    }

    private static Scene copy(ClientLevel L, Vec3 eye) {
        Scene s = new Scene();
        BlockPos b = BlockPos.containing(eye);
        s.sx = (b.getX() >> 4) - R;
        s.sy = (b.getY() >> 4) - R;
        s.sz = (b.getZ() >> 4) - R;
        s.dark = L.getSkyDarken();
        s.hasSky = L.dimensionType().hasSkyLight();
        for (int x = 0; x < N; x++) for (int z = 0; z < N; z++) {
            LevelChunk c = L.getChunkSource().getChunk(s.sx + x, s.sz + z, net.minecraft.world.level.chunk.status.ChunkStatus.FULL, false);
            if (c == null) continue;
            for (int y = 0; y < N; y++) {
                int k = c.getSectionIndexFromSectionY(s.sy + y), i = (y * N + z) * N + x;
                if (k < 0 || k >= c.getSectionsCount()) continue;
                LevelChunkSection q = c.getSection(k);
                SectionPos p = SectionPos.of(s.sx + x, s.sy + y, s.sz + z);
                DataLayer a = L.getLightEngine().getLayerListener(LightLayer.BLOCK).getDataLayerData(p), d = s.hasSky ? L.getLightEngine().getLayerListener(LightLayer.SKY).getDataLayerData(p) : null;
                s.block[i] = a == null ? null : a.copy();
                s.sky[i] = d == null ? null : d.copy();
                if (!q.hasOnlyAir()) s.at[i] = q.getStates().copy();
            }
        }
        return s;
    }

    private static Body body(LivingEntity e) {
        AABB b = e.getBoundingBox();
        double h = b.getYsize(), w = Math.max(b.getXsize(), b.getZsize()), yaw = Math.toRadians(e.yBodyRot), go = Math.sin(e.walkAnimation.position() * .66) * Math.min(1, e.walkAnimation.speed()) * h * .13;
        int seed = e.getType().toString().hashCode() & 7;
        double tone = e instanceof Player ? .5 : e instanceof net.lal.backrooms.momo.MomoEntity ? .10 : .2 + seed * .045;
        double[][] p;
        if (h / w > 2.1) p = new double[][]{                                                                                   // {x0, y0, z0, x1, y1, z1, tone}: on two legs
                {-.13 * h, .76 * h, -.13 * h, .13 * h, h, .13 * h, tone * 1.35}, {-.14 * h, .38 * h, -.07 * h, .14 * h, .76 * h, .07 * h, tone},
                {-.21 * h, .38 * h, -.06 * h - go, -.14 * h, .76 * h, .06 * h - go, tone * 1.15}, {.14 * h, .38 * h, -.06 * h + go, .21 * h, .76 * h, .06 * h + go, tone * 1.15},
                {-.14 * h, 0, -.07 * h + go, 0, .38 * h, .07 * h + go, tone * .7}, {0, 0, -.07 * h - go, .14 * h, .38 * h, .07 * h - go, tone * .7}};
        else p = new double[][]{{-.36 * w, .3 * h, -.5 * w, .36 * w, .9 * h, .42 * w, tone}, {-.26 * w, .5 * h, .42 * w, .26 * w, h, .75 * w, tone * 1.3}, {-.34 * w, 0, -.44 * w, -.12 * w, .3 * h, -.2 * w, tone * .7}, {.12 * w, 0, -.44 * w, .34 * w, .3 * h, -.2 * w, tone * .7},
                {-.34 * w, 0, .14 * w, -.12 * w, .3 * h, .38 * w, tone * .7}, {.12 * w, 0, .14 * w, .34 * w, .3 * h, .38 * w, tone * .7}};
        return new Body(b.inflate(.45), e.getX(), b.minY, e.getZ(), Math.sin(yaw), Math.cos(yaw), p);
    }

    private static void show(Feed f, byte[] d, long now) {
        int w = f.w, h = f.h;
        if (f.tex == null || f.tex.getPixels() == null || f.tex.getPixels().getWidth() != w || f.tex.getPixels().getHeight() != h) {
            drop(f);
            f.tex = new DynamicTexture(f.id::toString, new NativeImage(w, h, false));
            Minecraft.getInstance().getTextureManager().register(f.id, f.tex);
        }
        NativeImage im = f.tex.getPixels();
        int seed = (int) now * 73856093 | 1, roll = (int) (now * 3 % (h + 24)) - 12;
        for (int y = 0; y < h; y++) {
            float line = (y & 1) == 0 ? 1.04f : .80f, bar = Math.abs(y - roll) < 7 ? 9 : 0, vy = (y + .5f) / h - .5f;
            for (int x = 0; x < w; x++) {
                seed ^= seed << 13; seed ^= seed >>> 17; seed ^= seed << 5;                                                  // grain
                float vx = (x + .5f) / w - .5f, v = ((d[y * w + x] & 255) * (1 - (vx * vx + vy * vy) * 1.1f) + (seed & 31) - 15 + bar) * line + 5;
                int g = Math.clamp((int) v, 0, 255);
                im.setPixel(x, y, 0xFF000000 | g << 16 | Math.min(255, g + 3) << 8 | g);
            }
        }
        f.tex.upload();
        f.drawn = true;
    }

    // ---- on the worker --------------------------------------------------------------------------------------------------------------------

    /** How a block looks to it: nothing, a whole block, or boxes; and its texture in grey, with holes as -1. */
    private record Look(boolean none, boolean full, double[][] boxes, byte[] grey, boolean[] hole, boolean bright) {}

    private static final Look NONE = new Look(true, false, null, null, null, false);
    private static final IdentityHashMap<BlockState, Look> LOOKS = new IdentityHashMap<>();
    private static final Map<Identifier, Object[]> GREYS = new HashMap<>();

    private static Look look(BlockState s) {
        Look k = LOOKS.get(s);
        if (k != null) return k;
        k = NONE;
        if (!s.isAir()) {
            VoxelShape v;
            try { v = s.getShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO, CollisionContext.empty()); } catch (RuntimeException e) { v = net.minecraft.world.phys.shapes.Shapes.block(); }
            if (!s.getFluidState().isEmpty() && v.isEmpty()) v = net.minecraft.world.phys.shapes.Shapes.box(0, 0, 0, 1, .88, 1);
            if (!v.isEmpty()) {
                Object[] g = grey(s);
                boolean full = net.minecraft.world.level.block.Block.isShapeFullBlock(v);
                double[][] b = full ? null : v.toAabbs().stream().map(a -> new double[]{a.minX, a.minY, a.minZ, a.maxX, a.maxY, a.maxZ}).toArray(double[][]::new);
                k = new Look(false, full, b, (byte[]) g[0], (boolean[]) g[1], s.getLightEmission() > 9);
            }
        }
        LOOKS.put(s, k);
        return k;
    }

    private static Object[] grey(BlockState s) {
        Minecraft mc = Minecraft.getInstance();
        int col = s.getMapColor(EmptyBlockGetter.INSTANCE, BlockPos.ZERO).col, flat = (int) (.299 * (col >> 16 & 255) + .587 * (col >> 8 & 255) + .114 * (col & 255));
        Object[] plain = {new byte[256], new boolean[256]};
        Arrays.fill((byte[]) plain[0], (byte) flat);
        try {
            Identifier n = mc.getModelManager().getBlockStateModelSet().getParticleMaterial(s).sprite().contents().name();
            Object[] had = GREYS.get(n);
            if (had == null) {
                had = plain;
                var r = mc.getResourceManager().getResource(n.withPath(p -> "textures/" + p + ".png"));
                if (r.isPresent()) try (InputStream in = r.get().open(); NativeImage im = NativeImage.read(in)) {
                    int w = im.getWidth(), h = Math.min(im.getHeight(), w);
                    byte[] g = new byte[256];
                    boolean[] o = new boolean[256];
                    for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
                        int a = im.getPixel(x * w / 16, y * h / 16);
                        g[y * 16 + x] = (byte) (int) (.299 * (a >> 16 & 255) + .587 * (a >> 8 & 255) + .114 * (a & 255));
                        o[y * 16 + x] = (a >>> 24) < 100;
                    }
                    had = new Object[]{g, o};
                }
                GREYS.put(n, had);
            }
            return had;
        } catch (Exception e) { return plain; }
    }

    static byte[] draw(Scene s, Vec3 eye, float[] aim, List<Body> who, int w, int h) {
        byte[] out = new byte[w * h];
        Vec3 f = Vec3.directionFromRotation(aim[1], aim[0]), r = new Vec3(-Math.cos(Math.toRadians(aim[0])), 0, -Math.sin(Math.toRadians(aim[0]))), u = r.cross(f);
        double th = Math.tan(Math.toRadians(FOV / 2)), tv = th * h / w;
        int seen = 0;
        double[] hit = new double[2];
        for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) {
            double a = (2 * (x + .5) / w - 1) * th, b = (1 - 2 * (y + .5) / h) * tv;
            double dx = f.x + r.x * a + u.x * b, dy = f.y + r.y * a + u.y * b, dz = f.z + r.z * a + u.z * b, n = 1 / Math.sqrt(dx * dx + dy * dy + dz * dz);
            dx *= n; dy *= n; dz *= n;
            ray(s, eye.x, eye.y, eye.z, dx, dy, dz, hit);
            double far = hit[0], lum = hit[1];
            for (Body q : who) {
                double t = slab(q.all.minX, q.all.minY, q.all.minZ, q.all.maxX, q.all.maxY, q.all.maxZ, eye.x, eye.y, eye.z, dx, dy, dz, null);
                if (t < 0 || t >= far) continue;
                double ox = eye.x - q.x, oz = eye.z - q.z, ex = ox * q.cos + oz * q.sin, ez = -ox * q.sin + oz * q.cos, ey = eye.y - q.y, vx = dx * q.cos + dz * q.sin, vz = -dx * q.sin + dz * q.cos;
                for (double[] p : q.parts) {
                    int[] face = new int[1];
                    double d = slab(p[0], p[1], p[2], p[3], p[4], p[5], ex, ey, ez, vx, dy, vz, face);
                    if (d < 0 || d >= far) continue;
                    far = d;
                    lum = p[6] * (face[0] == 1 ? 1.1 : face[0] == 0 ? .75 : .92) * (.3 + .85 * light(s, eye.x + dx * d, eye.y + dy * d, eye.z + dz * d)) * fade(d);
                    seen++;
                }
            }
            out[y * w + x] = (byte) Math.clamp((int) (Math.pow(Math.max(0, lum), .8) * 250), 0, 255);
        }
        figures = seen;
        return out;
    }

    private static double fade(double d) { double k = Math.max(0, 1 - d / SIGHT); return .2 + .8 * k; }

    /** How lit a spot is, 0 to 1. */
    private static double light(Scene s, double x, double y, double z) {
        int bx = (int) Math.floor(x), by = (int) Math.floor(y), bz = (int) Math.floor(z), i = cell(s, bx, by, bz);
        if (i < 0) return 0;
        int b = s.block[i] == null ? 0 : s.block[i].get(bx & 15, by & 15, bz & 15), k = !s.hasSky ? 0 : (s.sky[i] == null ? 15 : s.sky[i].get(bx & 15, by & 15, bz & 15)) - s.dark;
        double v = Math.max(b, k) / 15.0;
        return .06 + .94 * v * v * (2 - v) ;
    }

    private static int cell(Scene s, int bx, int by, int bz) {
        int x = (bx >> 4) - s.sx, y = (by >> 4) - s.sy, z = (bz >> 4) - s.sz;
        return x < 0 || y < 0 || z < 0 || x >= N || y >= N || z >= N ? -1 : (y * N + z) * N + x;
    }

    /** Along a ray to the first thing it meets: how far that is, and how bright. */
    private static void ray(Scene s, double ox, double oy, double oz, double dx, double dy, double dz, double[] hit) {
        int x = (int) Math.floor(ox), y = (int) Math.floor(oy), z = (int) Math.floor(oz), ix = dx > 0 ? 1 : -1, iy = dy > 0 ? 1 : -1, iz = dz > 0 ? 1 : -1;
        double tx = dx == 0 ? 1e9 : ((ix > 0 ? x + 1 - ox : ox - x) / Math.abs(dx)), ty = dy == 0 ? 1e9 : ((iy > 0 ? y + 1 - oy : oy - y) / Math.abs(dy)), tz = dz == 0 ? 1e9 : ((iz > 0 ? z + 1 - oz : oz - z) / Math.abs(dz));
        double ax = dx == 0 ? 1e9 : 1 / Math.abs(dx), ay = dy == 0 ? 1e9 : 1 / Math.abs(dy), az = dz == 0 ? 1e9 : 1 / Math.abs(dz), t = 0, through = 1;
        int face = 1;
        int[] of = new int[1];
        BlockState last = null;
        Look k = NONE;
        while (t < SIGHT) {
            int c = cell(s, x, y, z);
            if (c < 0) break;
            if (s.at[c] != null) {
                BlockState b = s.at[c].get(x & 15, y & 15, z & 15);
                if (b != last) { k = look(b); last = b; }
                if (!k.none) {
                    double d = -1;
                    if (k.full) { if (t > 0) { d = t; of[0] = face; } }
                    else {
                        int side = 0;
                        for (double[] q : k.boxes) { double e = slab(x + q[0], y + q[1], z + q[2], x + q[3], y + q[4], z + q[5], ox, oy, oz, dx, dy, dz, of); if (e > .02 && (d < 0 || e < d)) { d = e; side = of[0]; } }
                        of[0] = side;
                    }
                    if (d >= 0) {
                        double px = ox + dx * d, py = oy + dy * d, pz = oz + dz * d, fu = of[0] == 0 ? pz - z : px - x, fv = of[0] == 1 ? pz - z : 1 - (py - y);
                        int m = Math.clamp((int) (fv * 16), 0, 15) * 16 + Math.clamp((int) (fu * 16), 0, 15);
                        if (k.hole[m]) through *= .985;                                                                 // glass, a grate, leaves: on through it
                        else {
                            double e = .04, shade = of[0] == 1 ? dy < 0 ? 1 : .6 : of[0] == 0 ? .82 : .7;
                            double lit = k.bright ? 1.25 : light(s, of[0] == 0 ? px - ix * e : px, of[0] == 1 ? py - iy * e : py, of[0] == 2 ? pz - iz * e : pz) * shade;
                            hit[0] = d;
                            hit[1] = ((k.grey[m] & 255) / 255.0 * .92 + .05) * lit * fade(d) * through;
                            return;
                        }
                    }
                }
            }
            if (tx < ty && tx < tz) { t = tx; tx += ax; x += ix; face = 0; }
            else if (ty < tz) { t = ty; ty += ay; y += iy; face = 1; }
            else { t = tz; tz += az; z += iz; face = 2; }
        }
        hit[0] = SIGHT;
        hit[1] = s.hasSky && dy > .02 && s.dark < 4 ? .7 * through : .02;
    }

    /** Where a ray goes into a box (or -1), and through which pair of its sides. */
    private static double slab(double x0, double y0, double z0, double x1, double y1, double z1, double ox, double oy, double oz, double dx, double dy, double dz, int[] face) {
        double a = -1e9, b = 1e9;
        int f = 1;
        if (Math.abs(dx) < 1e-9) { if (ox < x0 || ox > x1) return -1; }
        else { double p = (x0 - ox) / dx, q = (x1 - ox) / dx; if (p > q) { double t = p; p = q; q = t; } if (p > a) { a = p; f = 0; } b = Math.min(b, q); }
        if (Math.abs(dy) < 1e-9) { if (oy < y0 || oy > y1) return -1; }
        else { double p = (y0 - oy) / dy, q = (y1 - oy) / dy; if (p > q) { double t = p; p = q; q = t; } if (p > a) { a = p; f = 1; } b = Math.min(b, q); }
        if (Math.abs(dz) < 1e-9) { if (oz < z0 || oz > z1) return -1; }
        else { double p = (z0 - oz) / dz, q = (z1 - oz) / dz; if (p > q) { double t = p; p = q; q = t; } if (p > a) { a = p; f = 2; } b = Math.min(b, q); }
        if (a > b || b < 0) return -1;
        if (face != null) face[0] = f;
        return Math.max(a, 0);
    }
}
