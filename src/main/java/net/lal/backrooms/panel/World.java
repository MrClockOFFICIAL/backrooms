package net.lal.backrooms.panel;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;
import java.util.function.BooleanSupplier;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.lal.backrooms.BackroomsDims;
import net.lal.backrooms.BackroomsGenerator;
import net.lal.backrooms.BackroomsTiles;
import net.lal.backrooms.LevelEvents;
import net.lal.backrooms.LevelLinks;
import net.lal.backrooms.Locator;
import net.lal.backrooms.level0.L0Check;
import net.lal.backrooms.level0.L0Style;
import net.lal.backrooms.level1.Level1;
import net.lal.backrooms.panel.api.PanelApi;
import net.lal.backrooms.panel.map.MapSource;
import net.lal.backrooms.panel.map.Maps;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.clock.WorldClock;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;

/** The levels as things to be set, looked over and built again: their clocks, Level 0's style, holes in the walls, how rare the rare places are. */
public final class World {
    private World() {}

    private static final long DAY = 24000;
    /** Work that's done a little at a time, a step a tick. */
    private static final Deque<BooleanSupplier> WORK = new ArrayDeque<>();

    private static ServerLevel level(PanelApi.Caller w, CompoundTag a) {
        Locator.Lvl v = Locator.level(a.getStringOr("level", ""));
        ServerLevel L = v == null || v.secret() && !w.rank().secrets() ? null : w.server().getLevel(v.dim());
        if (L == null) throw new PanelApi.Refused("There's no such level.");
        return L;
    }

    private static Holder<WorldClock> clock(ServerLevel L) { return L.dimensionType().defaultClock().orElseThrow(() -> new PanelApi.Refused("It's always the same time there.")); }

    /** A step of work a tick, one job after another. */
    private static <T> CompletableFuture<T> work(BooleanSupplier step, java.util.function.Supplier<T> then) {
        CompletableFuture<T> f = new CompletableFuture<>();
        WORK.add(() -> {
            try {
                if (!step.getAsBoolean()) return false;
                f.complete(then.get());
            } catch (RuntimeException e) { f.completeExceptionally(e); }
            return true;
        });
        return f;
    }

    static void init() {
        ServerTickEvents.END_SERVER_TICK.register(s -> { if (!WORK.isEmpty() && WORK.peek().getAsBoolean()) WORK.poll(); });
        ServerLifecycleEvents.SERVER_STOPPED.register(s -> { WORK.clear(); Weights.back(); });

        PanelApi.op("world", Rank.VIEWER, "The time in each level that has days and nights, and what new parts of Level 0 are built like.", (w, a) -> {
            CompoundTag d = new CompoundTag();
            ListTag l = new ListTag();
            for (Locator.Lvl v : Locator.LEVELS) {
                ServerLevel L = w.server().getLevel(v.dim());
                if (L == null || v.secret() && !w.rank().secrets() || L.dimensionType().defaultClock().isEmpty()) continue;
                var c = w.server().clockManager().getInstance(L.dimensionType().defaultClock().get());
                CompoundTag t = new CompoundTag();
                t.putString("word", v.word());
                t.putString("title", v.title());
                t.putInt("time", (int) Math.floorMod(c.totalTicks(), DAY));
                t.putBoolean("paused", c.isPaused());
                l.add(t);
            }
            d.put("times", l);
            ServerLevel z = w.server().getLevel(BackroomsDims.LEVEL0);
            if (z != null) {
                ListTag s = new ListTag();
                for (L0Style q : L0Style.values()) s.add(StringTag.valueOf(q.name().toLowerCase(Locale.ROOT)));
                d.put("styles", s);
                d.putInt("style", BackroomsTiles.get(z).style().ordinal());
            }
            return d;
        });
        PanelApi.op("time.set", Rank.ADMIN, "Sets a {level}'s clock to {time} (0 is six in the morning, 24000 a whole day).", (w, a) -> {
            ServerLevel L = level(w, a);
            time(w, L, a.getStringOr("level", ""), Math.floorMod(a.getIntOr("time", 0), DAY));
            return new CompoundTag();
        });
        PanelApi.op("time.stop", Rank.ADMIN, "Stops a {level}'s clock ({on}), or lets it go on.", (w, a) -> {
            ServerLevel L = level(w, a);
            var c = clock(L);
            boolean on = a.getBooleanOr("on", true), was = w.server().clockManager().getInstance(c).isPaused();
            w.server().clockManager().setPaused(c, on);
            if (was != on) PanelLog.add(w, "world", (on ? "Stopped" : "Started") + " the clock of " + Actions.title(a.getStringOr("level", "")), "", "", () -> w.server().clockManager().setPaused(c, was));
            return new CompoundTag();
        });
        PanelApi.op("style.set", Rank.ADMIN, "What new parts of Level 0 are built like from now on: {style}.", (w, a) -> {
            ServerLevel L = w.server().getLevel(BackroomsDims.LEVEL0);
            L0Style s = L0Style.named(a.getStringOr("style", ""));
            if (L == null || s == null) throw new PanelApi.Refused("There's no such style.");
            L0Style was = BackroomsTiles.get(L).style();
            if (s == was) return new CompoundTag();
            BackroomsTiles.get(L).setStyle(s);
            PanelLog.add(w, "world", "Level 0's style", was.name().toLowerCase(Locale.ROOT), s.name().toLowerCase(Locale.ROOT), () -> BackroomsTiles.get(L).setStyle(was));
            return new CompoundTag();
        });
        PanelApi.later("walls.check", Rank.MODERATOR, false, "Looks for holes in a {level} round {x}, {z} (you, if they're left out), {radius} sections each way: what's wrong, and where.", World::walls);
        PanelApi.later("piece.rebuild", Rank.ADMIN, false, "Builds the piece of a {level} at {x}, {z}, on a {floor}, over again as it was planned. What people built there goes.", World::rebuild);
        PanelApi.later("weights", Rank.ADMIN, false, "Every \"one in so many\" in the mod: how rare rare places are, and how rare they usually are.", (w, a) -> CompletableFuture.supplyAsync(() -> {
            ListTag l = new ListTag();
            for (Weights.Weight q : Weights.all()) {
                CompoundTag t = new CompoundTag();
                t.putString("id", q.id());
                t.putString("place", q.place());
                t.putString("title", q.title());
                t.putDouble("now", q.now());
                t.putDouble("usual", q.usual());
                l.add(t);
            }
            CompoundTag d = new CompoundTag();
            d.put("l", l);
            return d;
        }));
        PanelApi.later("weight.set", Rank.ADMIN, false, "Testing: makes something one in {n} in ground that's not built yet, until the world is closed. No {id}: everything as it was.", (w, a) -> CompletableFuture.supplyAsync(() -> Weights.all()).thenApplyAsync(q -> {
            String id = a.getStringOr("id", "");
            if (id.isEmpty()) {
                Weights.back();
                PanelLog.add(w, "world", "Rare places as rare as usual", "", "", null);
            } else {
                Weights.Weight v = Weights.get(id);
                if (v == null) throw new PanelApi.Refused("There's no such thing.");
                double was = v.now(), n = Math.clamp(a.getDoubleOr("n", v.usual()), 1, 1e6);
                v.set(n);
                PanelLog.add(w, "world", v.place() + ", " + v.title().toLowerCase(Locale.ROOT) + ": one in", "" + (int) was, "" + (int) Math.round(n), () -> { v.set(was); planAnew(); });
            }
            planAnew();
            return new CompoundTag();
        }, w.server()));
        PanelApi.op("map.things", Rank.VIEWER, "What there is on a {level} that isn't part of it: beds, where people died, and the events that are on.", (w, a) -> {
            ServerLevel L = level(w, a);
            String word = a.getStringOr("level", "");
            ListTag l = new ListTag(), on = new ListTag();
            for (ServerPlayer p : w.server().getPlayerList().getPlayers()) {
                var bed = p.getRespawnConfig();
                if (bed != null && bed.respawnData().dimension() == L.dimension()) thing(l, word, L, "bed", Actions.name(p) + "'s bed", bed.respawnData().pos());
                p.getLastDeathLocation().filter(q -> q.dimension() == L.dimension()).ifPresent(q -> thing(l, word, L, "death", "Where " + Actions.name(p) + " died", q.pos()));
            }
            for (LevelEvents.Event e : LevelEvents.in(word)) {
                long left = e.left().applyAsLong(L);
                if (left == 0 || Secrets.event(e.id()) && !w.rank().secrets()) continue;
                CompoundTag t = new CompoundTag();
                t.putString("t", e.title());
                t.putInt("left", (int) Math.clamp(left, -1, Integer.MAX_VALUE));
                on.add(t);
            }
            CompoundTag d = new CompoundTag();
            d.put("l", l);
            d.put("on", on);
            return d;
        });
    }

    private static void thing(ListTag l, String word, ServerLevel L, String kind, String title, BlockPos p) {
        if (!LevelLinks.word(L, p.getY()).equals(word)) return;
        CompoundTag t = new CompoundTag();
        t.putString("k", kind);
        t.putString("t", title);
        t.putDouble("x", p.getX() + .5);
        t.putDouble("y", p.getY());
        t.putDouble("z", p.getZ() + .5);
        l.add(t);
    }

    /** The plans that were worked out already forget themselves, and so do the maps of them. */
    static void planAnew() {
        net.lal.backrooms.fun.FunPlan.forget();
        net.lal.backrooms.home.HomePlan.forget();
        net.lal.backrooms.offices.OfficePlan.forget();
        Maps.fresh();
    }

    private static void time(PanelApi.Caller w, ServerLevel L, String word, long t) {
        var c = clock(L);
        var m = w.server().clockManager();
        long all = m.getInstance(c).totalTicks(), was = Math.floorMod(all, DAY);
        put(L, c, all - was + t);
        PanelLog.add(w, "world", "The time in " + Actions.title(word), hours(was), hours(t), () -> { long n = m.getInstance(c).totalTicks(); put(L, c, n - Math.floorMod(n, DAY) + was); });
    }

    private static void put(ServerLevel L, Holder<WorldClock> c, long t) {
        L.getServer().clockManager().setTotalTicks(c, t);
        net.lal.backrooms.clock.TownLives.moved(L);
    }

    static String hours(long t) { long m = (t + 6000) % DAY * 60 / 1000; return String.format(Locale.ROOT, "%d:%02d", m / 60, m % 60); }

    // ------------------------------------------------------------------ holes in the walls

    private static final Pattern AT = Pattern.compile("(.*) at (-?\\d+), (-?\\d+), (-?\\d+)");
    /** A section is looked over in strips, one a tick. */
    private static final int STRIPS = 16;

    private static CompletableFuture<CompoundTag> walls(PanelApi.Caller w, CompoundTag a) {
        ServerLevel L = level(w, a);
        String word = a.getStringOr("level", "");
        if (!a.contains("x") && (w.player() == null || w.player().level() != L)) throw new PanelApi.Refused("Where?");
        int x = a.contains("x") ? a.getIntOr("x", 0) : w.player().getBlockX(), z = a.contains("x") ? a.getIntOr("z", 0) : w.player().getBlockZ(), r = Math.clamp(a.getIntOr("radius", 0), 0, 3);
        if (word.equals("parking_lot")) return Level1.builder(L).halls.validate(new BlockPos(x, 0, z), r * net.lal.backrooms.level1.halls.Halls.SIZE).thenApply(l -> {
            ListTag out = new ListTag();
            for (String s : l) { Matcher m = AT.matcher(s); if (m.matches()) fault(out, m.group(1), Integer.parseInt(m.group(2)), Integer.parseInt(m.group(3)), Integer.parseInt(m.group(4))); }
            return faults(word, l.getFirst(), out);
        });
        if (!word.equals("level0")) throw new PanelApi.Refused("Only Level 0 and the Parking Lot have a checker of their own. For the others, turn on \"Differences\" on the map.");
        BackroomsTiles tiles = BackroomsTiles.get(L);
        int S = BackroomsGenerator.TILE, tx = Math.floorDiv(x, S), tz = Math.floorDiv(z, S);
        List<int[]> todo = new ArrayList<>();
        for (int i = tx - r; i <= tx + r; i++) for (int j = tz - r; j <= tz + r; j++) {
            Integer y = tiles.floorY(i, j);
            if (y != null && tiles.hasFloor(i, j, y)) for (int k = 0; k < STRIPS; k++) todo.add(new int[]{i, j, y, k});
        }
        if (todo.isEmpty()) throw new PanelApi.Refused("Nobody has been there yet.");
        int n = todo.size() / STRIPS;
        ListTag out = new ListTag();
        int[] at = {0};
        return work(() -> {
            int[] q = todo.get(at[0]);
            for (L0Check.Fault f : L0Check.standing(L, q[0], q[1], q[2], q[3] * S / STRIPS, (q[3] + 1) * S / STRIPS)) fault(out, f.what(), f.at().getX(), f.at().getY(), f.at().getZ());
            return ++at[0] >= todo.size();
        }, () -> faults(word, "Looked at " + n + (n == 1 ? " section" : " sections") + ", as far as they're loaded", out));
    }

    private static void fault(ListTag l, String what, int x, int y, int z) {
        CompoundTag t = new CompoundTag();
        t.putString("t", Character.toUpperCase(what.charAt(0)) + what.substring(1));
        t.putInt("x", x);
        t.putInt("y", y);
        t.putInt("z", z);
        l.add(t);
    }

    private static CompoundTag faults(String word, String said, ListTag l) {
        CompoundTag d = new CompoundTag();
        d.putString("level", word);
        d.putString("said", said);
        d.putInt("n", l.size());
        while (l.size() > 500) l.removeLast();
        d.put("l", l);
        return d;
    }

    // ------------------------------------------------------------------ building it again

    /** Sixteen blocks by sixteen of a piece as they were before anybody built there; not its edge, which is the next one's too. */
    private static void bare(ServerLevel L, int x0, int z0, int S, int[] y, int i, int j) {
        var g = L.getChunkSource().getGenerator();
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        int low = Math.max(L.getMinY(), y[0]), high = Math.min(L.getMaxY(), y[1]);
        for (int x = x0 + Math.max(1, i * 16); x < x0 + Math.min(S - 1, i * 16 + 16); x++) for (int z = z0 + Math.max(1, j * 16); z < z0 + Math.min(S - 1, j * 16 + 16); z++) {
            if (L.getChunkSource().getChunkNow(x >> 4, z >> 4) == null) continue;
            var c = g.getBaseColumn(x, z, L, L.getChunkSource().randomState());
            for (int h = low; h <= high; h++) {
                var b = c.getBlock(h);
                if (L.getBlockState(p.set(x, h, z)) != b) L.setBlock(p, b, net.minecraft.world.level.block.Block.UPDATE_CLIENTS | net.minecraft.world.level.block.Block.UPDATE_KNOWN_SHAPE);
            }
        }
    }

    /** Ticks for what's been done to reach everybody's own game. */
    private static final int SETTLES = 10;

    /** Whoever's in a piece while it's built again: the floor they stand on goes for a moment, so they're held where they are till there's one. */
    private static final class Held {
        private static final net.minecraft.resources.Identifier ID = net.minecraft.resources.Identifier.fromNamespaceAndPath(net.lal.backrooms.BackroomsMod.MOD_ID, "piece_held");
        private final ServerLevel L;
        private final AABB box;
        private final java.util.Map<java.util.UUID, Double> who = new java.util.HashMap<>();

        Held(ServerLevel L, AABB box) { this.L = L; this.box = box; }

        void hold() {
            for (ServerPlayer p : L.players()) {
                Double y = who.get(p.getUUID());
                if (y == null) {
                    if (p.isSpectator() || p.isPassenger() || !p.isAlive() || !box.contains(p.position())) continue;
                    who.put(p.getUUID(), y = p.getY());
                }
                var g = p.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.GRAVITY);
                if (g != null && !g.hasModifier(ID)) g.addTransientModifier(new net.minecraft.world.entity.ai.attributes.AttributeModifier(ID, -1, net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
                p.fallDistance = 0;
                if (p.getY() < y - .3) to(p, p.getX(), y, p.getZ());
            }
        }

        void release() {
            for (java.util.UUID id : who.keySet()) {
                ServerPlayer p = L.getServer().getPlayerList().getPlayer(id);
                if (p == null) continue;
                var g = p.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.GRAVITY);
                if (g != null) g.removeModifier(ID);
                p.fallDistance = 0;
                if (p.level() != L || !p.isAlive()) continue;
                BlockPos at = BlockPos.containing(p.getX(), who.get(id) + .01, p.getZ()), q = Locator.settle(L, at, 20, 5, x -> "");      // (there may be a wall where they were, or nothing)
                if (!q.equals(at)) to(p, q.getX() + .5, q.getY(), q.getZ() + .5);
            }
            who.clear();
        }

        private void to(ServerPlayer p, double x, double y, double z) {
            p.teleportTo(L, x, y, z, java.util.Set.of(net.minecraft.world.entity.Relative.X_ROT, net.minecraft.world.entity.Relative.Y_ROT), 0, 0, false);    // [links: stays in the level]
        }
    }

    private static CompletableFuture<CompoundTag> rebuild(PanelApi.Caller w, CompoundTag a) {
        ServerLevel L = level(w, a);
        String word = a.getStringOr("level", "");
        MapSource s = Maps.of(word);
        int k = a.getIntOr("floor", 0), x = a.getIntOr("x", 0), z = a.getIntOr("z", 0);
        if (s == null || k < 0 || k >= s.floors(L).size()) throw new PanelApi.Refused("There's no such floor.");
        BlockPos at = new BlockPos(x, s.floors(L).get(k).y0() + 1, z);
        if (!L.isLoaded(at)) throw new PanelApi.Refused("Nobody is near there.");
        BooleanSupplier step = s.rebuild(L, k, x, z);
        if (step == null) throw new PanelApi.Refused(Actions.title(word) + " can't be built again a piece at a time.");
        int S = s.piece(), x0 = Math.floorDiv(x, S) * S, z0 = Math.floorDiv(z, S) * S;
        int[] y = s.span(L, k);
        List<Entity> were = new ArrayList<>();
        boolean[] begun = {false};
        int n = Math.ceilDiv(S, 16);
        int[] at2 = {0}, wait = {0};
        boolean[] built = {false};
        Held held = new Held(L, new AABB(x0, y[0] - 1, z0, x0 + S, y[1] + 2, z0 + S));
        return work(() -> {                                                    // (what the builder puts there itself would be there twice)
            try {
            held.hold();
            if (wait[0]++ < SETTLES) return false;                              // (their own game has to know it before the floor goes)
            if (built[0]) { if (++at2[0] < n * n + SETTLES) return false; held.release(); return true; }
            if (!begun[0]) were.addAll(L.getEntities((Entity) null, new AABB(x0, y[0], z0, x0 + S, y[1] + 1, z0 + S), q -> !(q instanceof Player) && !q.hasPassenger(r -> r instanceof Player)));
            begun[0] = true;
            if (at2[0] < n * n && s.bare()) { bare(L, x0, z0, S, y, at2[0] % n, at2[0] / n); if (++at2[0] < n * n) return false; }
            built[0] = step.getAsBoolean();
            at2[0] = n * n;
            were.forEach(Entity::discard);
            were.clear();
            return false;
            } catch (RuntimeException e) { held.release(); throw e; }
        }, () -> {
            PanelLog.add(w, "world", "Built a piece of " + Actions.title(word) + " again at " + x + ", " + z, "", s.floors(L).get(k).title(), null);
            CompoundTag d = new CompoundTag();
            d.putIntArray("box", new int[]{x0, y[0], z0, x0 + S - 1, y[1], z0 + S - 1});
            return d;
        });
    }
}
