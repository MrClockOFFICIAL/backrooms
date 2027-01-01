package net.lal.backrooms.panel.map;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.Locator;
import net.lal.backrooms.panel.PanelConfig;
import net.lal.backrooms.panel.Rank;
import net.lal.backrooms.panel.Secrets;
import net.lal.backrooms.panel.api.PanelApi;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.storage.LevelResource;

/** The maps: which level has which source, and the squares of them, worked out on threads of their own and kept, in memory and in the world's folder. */
public final class Maps {
    private Maps() {}

    private static final Map<String, MapSource> SOURCES = new HashMap<>();
    public static ExecutorService pool;
    /** The squares there are already: the least looked-at go first. */
    private static final LinkedHashMap<String, byte[]> KEPT = new LinkedHashMap<>(256, .75f, true);
    private static long bytes;
    private static final Map<String, CompletableFuture<CompoundTag>> COMING = new HashMap<>();
    private static Path folder;
    private static String world = "";
    /** For the tests, and the documentation: squares worked out, and how long that took altogether. */
    public static volatile long made, nanos;

    public static void source(String level, MapSource s) { SOURCES.put(level, s); }

    /** A level's map; for one nobody has written one for, a map of what's been explored, that says it's only that. */
    public static MapSource of(String level) {
        MapSource s = SOURCES.get(level);
        return s != null || Locator.level(level) == null ? s : SOURCES.computeIfAbsent(level, PlainMap::new);
    }

    /** Whether somebody has written a map for it. */
    public static boolean planned(String level) { return of(level) != null && !(of(level) instanceof PlainMap); }

    /** Which floor of a map somebody is on: the nearest one, where the same height is several places; -1 for none. */
    public static int floorOf(List<MapSource.Floor> f, double x, double y, double z) {
        int best = -1;
        double least = Double.MAX_VALUE;
        for (int i = 0; i < f.size(); i++) {
            int[] at = f.get(i).at();
            double d = at == null ? 2500 : Math.max(Math.abs(at[0] - x), Math.abs(at[1] - z));
            if (y >= f.get(i).low() && y <= f.get(i).y1() + 1 && d < least) { best = i; least = d; }
        }
        return best;
    }

    public static void init() {
        source("level0", new Level0Map());
        SeedMaps.init();
        RoomMaps.init();
        Side.init();
        ServerLifecycleEvents.SERVER_STARTED.register(Maps::start);
        ServerLifecycleEvents.SERVER_STOPPED.register(s -> stop());
        PanelApi.op("maps", Rank.VIEWER, "Which levels have a map, their floors, and the kinds of point on each.", Maps::list);
        PanelApi.later("map.nearest", Rank.VIEWER, false, "The nearest {what} (a kind of point on that map, or anything /backrooms locate knows) to x, y, z on a level's floor: where, how far, which way.", Maps::nearest);
        Real.init();
        Live.init();
        PanelApi.later("map.tile", Rank.VIEWER, true, "One square of a map: level, floor, detail (0 from afar, 1 close to), i, j. Shapes, points and names.", Maps::tile);
    }

    private static void start(MinecraftServer s) {
        stop();
        ThreadPoolExecutor p = new ThreadPoolExecutor(2, 2, 30, TimeUnit.SECONDS, new LinkedBlockingQueue<>(), r -> {
            Thread t = new Thread(r, "Backrooms map");
            t.setDaemon(true);
            t.setPriority(Thread.MIN_PRIORITY);
            return t;
        });
        p.allowCoreThreadTimeOut(true);
        pool = p;
        folder = s.getWorldPath(LevelResource.ROOT).resolve("backrooms_map");
        fresh();
    }

    private static void stop() {
        if (pool != null) pool.shutdownNow();
        pool = null;
        synchronized (KEPT) { KEPT.clear(); bytes = 0; }
        PlanMap.forget();
        net.lal.backrooms.pools.PoolLook.forget();
        COMING.clear();
    }

    /** The settings are part of what a map comes from: call this when they change, and every square is drawn anew. */
    public static void fresh() {
        long h = FabricLoader.getInstance().getModContainer(BackroomsMod.MOD_ID).map(m -> m.getMetadata().getVersion().getFriendlyString()).orElse("").hashCode() * 31L + FORMAT;
        try (var files = Files.list(FabricLoader.getInstance().getConfigDir())) {
            for (Path f : files.filter(q -> q.getFileName().toString().startsWith("backrooms") && q.toString().endsWith(".json")).sorted().toList())
                if (!f.getFileName().toString().equals("backrooms_panel.json")) h = h * 1000003 + java.util.Arrays.hashCode(Files.readAllBytes(f));
        } catch (IOException e) {
            BackroomsMod.LOGGER.warn("[panel] can't read the settings for the map: {}", e.toString());
        }
        world = Long.toHexString(h);
        PlanMap.forget();
        net.lal.backrooms.pools.PoolLook.forget();
    }

    /** Raised when what a square looks like changes with the code. */
    private static final int FORMAT = 1;

    private static CompoundTag list(PanelApi.Caller w, CompoundTag a) {
        ListTag l = new ListTag();
        for (Locator.Lvl v : Locator.LEVELS) {
            ServerLevel L = w.server().getLevel(v.dim());
            MapSource s = of(v.word());
            if (L == null || s == null || v.secret() && !w.rank().secrets()) continue;
            CompoundTag t = new CompoundTag();
            t.putString("word", v.word());
            t.putString("title", v.title());
            t.putString("dim", v.dim().identifier().toString());
            t.putInt("colour", 0xFF000000 | v.colour());
            t.putString("note", s.note());
            t.putInt("piece", s.piece());
            t.putIntArray("sizes", new int[]{s.size(0), s.size(1)});
            ListTag f = new ListTag(), k = new ListTag();
            for (MapSource.Floor q : s.floors(L)) {
                CompoundTag n = new CompoundTag();
                n.putString("id", q.id());
                n.putString("title", q.title());
                n.putInt("y0", q.y0());
                n.putInt("y1", q.y1());
                n.putInt("low", q.low());
                n.putBoolean("sky", q.sky());
                if (q.at() != null) n.putIntArray("at", q.at());
                f.add(n);
            }
            for (MapSource.Kind q : s.kinds()) {
                if (q.secret() && !w.rank().secrets()) continue;
                CompoundTag n = new CompoundTag();
                n.putString("id", q.id());
                n.putString("title", q.title());
                n.putString("icon", q.icon());
                n.putInt("colour", q.colour());
                n.putBoolean("near", q.near());
                k.add(n);
            }
            ListTag find = new ListTag();
            for (String q : Locator.things(v.word(), w.rank().secrets())) find.add(net.minecraft.nbt.StringTag.valueOf(q));
            t.put("find", find);
            t.putBoolean("checks", s.check(L, 0, 0, 0, 1, 1) != null);
            t.put("floors", f);
            t.put("kinds", k);
            l.add(t);
        }
        CompoundTag d = new CompoundTag();
        d.put("levels", l);
        return d;
    }

    private static CompletableFuture<CompoundTag> tile(PanelApi.Caller w, CompoundTag a) {
        String level = a.getStringOr("level", "");
        Locator.Lvl v = Locator.level(level);
        MapSource s = of(level);
        if (v == null || s == null || v.secret() && !w.rank().secrets()) throw new PanelApi.Refused("There's no map of that.");
        ServerLevel L = w.server().getLevel(v.dim());
        int floor = a.getIntOr("floor", 0), detail = a.getIntOr("detail", 0), i = a.getIntOr("i", 0), j = a.getIntOr("j", 0);
        if (L == null || detail < 0 || detail > 1 || floor < 0 || floor >= s.floors(L).size()) throw new PanelApi.Refused("There's no map of that.");
        long reach = PanelConfig.get().mapReach, size = s.size(detail);
        if (Math.abs(i * size) > reach || Math.abs(j * size) > reach) throw new PanelApi.Refused("Too far out.");
        boolean all = w.rank().secrets();
        return tile(L, level, s, floor, detail, i, j).thenApply(d -> all ? d : hide(d));
    }

    /** One square; on the server's thread. */
    public static CompletableFuture<CompoundTag> tile(ServerLevel L, String level, MapSource s, int floor, int detail, int i, int j) {
        MapSource.Job job = s.ask(L, floor, detail, i, j);
        String key = level + "/" + floor + "_" + detail + "_" + i + "_" + j + "_" + Integer.toHexString((world + "|" + job.stamp()).hashCode());
        synchronized (KEPT) {
            byte[] b = KEPT.get(key);
            if (b != null) return CompletableFuture.completedFuture(open(b));
        }
        var there = COMING.get(key);
        if (there != null) return there;
        Path at = folder == null ? null : folder.resolve(key + ".nbt");
        int size = s.size(detail);
        MinecraftServer server = L.getServer();
        CompletableFuture<CompoundTag> f = CompletableFuture.supplyAsync(() -> {
            byte[] b = null;
            try { if (at != null && Files.isRegularFile(at)) { b = Files.readAllBytes(at); CompoundTag d = open(b); keep(key, b); return d; } } catch (IOException | RuntimeException e) { /* drawn again */ }
            long t = System.nanoTime();
            Canvas c = new Canvas(i * size, j * size, size);
            job.draw().accept(c);
            CompoundTag d = c.done();
            long took = System.nanoTime() - t;
            nanos += took;
            made++;
            if (took > 1_500_000_000L) BackroomsMod.LOGGER.warn("[panel] a piece of map took {} ms to draw: {}", took / 1_000_000, key);
            b = pack(d);
            keep(key, b);
            if (at != null) try {
                Files.createDirectories(at.getParent());
                Files.write(at, b);
            } catch (IOException e) {
                BackroomsMod.LOGGER.debug("[panel] can't keep a piece of map: {}", e.toString());
            }
            return d;
        }, pool);
        COMING.put(key, f);
        f.whenComplete((d, e) -> server.execute(() -> COMING.remove(key)));
        return f;
    }

    // ------------------------------------------------------------------ the nearest of something

    /** Squares looked through before giving up. */
    private static final int LOOK = 14;

    private static CompletableFuture<CompoundTag> nearest(PanelApi.Caller w, CompoundTag a) {
        String level = a.getStringOr("level", ""), what = a.getStringOr("what", "");
        Locator.Lvl v = Locator.level(level);
        boolean all = w.rank().secrets();
        if (v == null || v.secret() && !all) throw new PanelApi.Refused("There's no such level.");
        ServerLevel L = w.server().getLevel(v.dim());
        MapSource s = of(level);
        double x = a.getDoubleOr("x", 0), y = a.getDoubleOr("y", 0), z = a.getDoubleOr("z", 0);
        net.minecraft.core.BlockPos from = net.minecraft.core.BlockPos.containing(x, y, z);
        CompoundTag best = null;
        double far = Double.MAX_VALUE;
        if (Locator.things(level, all).contains(what))
            for (Locator.Place p : Locator.findThing(w.server(), level, what, a.getStringOr("dim", "").equals(v.dim().identifier().toString()) ? v.dim() : w.player() == null ? v.dim() : w.player().level().dimension(), from)) {
                double d = Math.hypot(p.pos().getX() - x, p.pos().getZ() - z) + (p.dim() == v.dim() ? 0 : 1e8);
                if (d >= far) continue;
                far = d;
                best = found(p.what(), p.pos().getX() + .5, p.pos().getY(), p.pos().getZ() + .5, p.dim().identifier().toString());
            }
        MapSource.Kind k = s == null ? null : s.kinds().stream().filter(q -> q.id().equals(what) && (all || !q.secret())).findFirst().orElse(null);
        if (k == null || L == null) {
            if (best == null) throw new PanelApi.Refused("None found.");
            return CompletableFuture.completedFuture(way(best, x, z));
        }
        CompletableFuture<CompoundTag> out = new CompletableFuture<>();
        ring(L, level, s, Math.clamp(a.getIntOr("floor", 0), 0, s.floors(L).size() - 1), k, all, x, z, 0, best, far, out);
        return out.thenApply(d -> way(d, x, z));
    }

    /** One ring of squares after another, outwards; once there's one, only as far as anything nearer could be. */
    private static void ring(ServerLevel L, String level, MapSource s, int floor, MapSource.Kind k, boolean all, double x, double z, int r, CompoundTag best, double far, CompletableFuture<CompoundTag> out) {
        int size = s.size(k.near() ? 1 : 0), ci = Math.floorDiv((int) Math.floor(x), size), cj = Math.floorDiv((int) Math.floor(z), size);
        if (r > LOOK || best != null && (r - 1) * (double) size > far) {
            if (best == null) out.completeExceptionally(new PanelApi.Refused("None within " + LOOK * size + " blocks.")); else out.complete(best);
            return;
        }
        java.util.List<CompletableFuture<CompoundTag>> l = new java.util.ArrayList<>();
        for (int i = -r; i <= r; i++) for (int j = -r; j <= r; j++) if (Math.max(Math.abs(i), Math.abs(j)) == r) l.add(tile(L, level, s, floor, k.near() ? 1 : 0, ci + i, cj + j));
        CompletableFuture.allOf(l.toArray(CompletableFuture[]::new)).whenCompleteAsync((q, e) -> {
            if (e != null) { out.completeExceptionally(e); return; }
            CompoundTag b = best;
            double f = far;
            for (var t : l) for (CompoundTag p : (all ? t.join() : hide(t.join())).getListOrEmpty("p").compoundStream().toList()) {
                double d = Math.hypot(p.getDoubleOr("x", 0) - x, p.getDoubleOr("z", 0) - z);
                if (!p.getStringOr("k", "").equals(k.id()) && !(k.id().equals("exit") && p.getStringOr("k", "").startsWith("exit")) || d >= f) continue;
                f = d;
                b = found(p.getStringOr("t", ""), p.getDoubleOr("x", 0), p.getDoubleOr("y", 0), p.getDoubleOr("z", 0), L.dimension().identifier().toString());
            }
            ring(L, level, s, floor, k, all, x, z, r + 1, b, f, out);
        }, L.getServer());
    }

    private static CompoundTag found(String title, double x, double y, double z, String dim) {
        CompoundTag t = new CompoundTag();
        t.putString("t", title);
        t.putDouble("x", x);
        t.putDouble("y", y);
        t.putDouble("z", z);
        t.putString("dim", dim);
        return t;
    }

    private static CompoundTag way(CompoundTag t, double x, double z) {
        double dx = t.getDoubleOr("x", 0) - x, dz = t.getDoubleOr("z", 0) - z;
        t.putInt("far", (int) Math.round(Math.hypot(dx, dz)));
        t.putString("way", new String[]{"south", "south-west", "west", "north-west", "north", "north-east", "east", "south-east"}[Math.floorMod((int) Math.round(Math.toDegrees(Math.atan2(-dx, dz)) / 45), 8)]);
        return t;
    }

    static byte[] pack(CompoundTag d) {
        try {
            var out = new java.io.ByteArrayOutputStream();
            NbtIo.writeCompressed(d, out);
            return out.toByteArray();
        } catch (IOException e) { throw new java.io.UncheckedIOException(e); }
    }

    private static CompoundTag open(byte[] b) {
        try { return NbtIo.readCompressed(new java.io.ByteArrayInputStream(b), NbtAccounter.create(64L << 20)); } catch (IOException e) { throw new java.io.UncheckedIOException(e); }
    }

    private static void keep(String key, byte[] b) {
        synchronized (KEPT) {
            byte[] was = KEPT.put(key, b);
            bytes += b.length - (was == null ? 0 : was.length);
            long most = Math.max(1, PanelConfig.get().mapCacheMegabytes) * 1048576L;
            for (var it = KEPT.entrySet().iterator(); bytes > most && it.hasNext(); ) { bytes -= it.next().getValue().length; it.remove(); }
        }
    }

    /** For viewers: secret points gone, and the rest called what a viewer may know them as. */
    private static CompoundTag hide(CompoundTag d) {
        CompoundTag out = d.copy();
        ListTag l = new ListTag();
        for (CompoundTag p : d.getListOrEmpty("p").compoundStream().toList()) {
            if (p.getBooleanOr("s", false)) continue;
            CompoundTag q = p.copy();
            String v = q.getStringOr("v", "");
            if (!v.isEmpty()) { q.putString("k", v); q.putString("t", "?"); }
            q.remove("v");
            l.add(q);
        }
        out.put("p", l);
        return out;
    }
}
