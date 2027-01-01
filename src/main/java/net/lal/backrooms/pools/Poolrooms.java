package net.lal.backrooms.pools;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import com.mojang.serialization.Codec;

import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.lal.backrooms.BackroomsDims;
import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.Level0Dimension;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

/**
 * The poolrooms dimension: the real poolrooms, of which the pools under Level 0 are only the top. Endless: one great main floor (the deck), with partial floors over and under
 * it here and there, built around you a cell at a time ({@link PoolBuilder}, {@link DeckLayout}, {@link DeckFloors}). The way in is the deep drain at the bottom of the old
 * pools under Level 0 (or {@code /backrooms go deep_pools}); the way out, a ladder up to a manhole, one in every 8 x 8 regions. Between the floors: stairs, ladders,
 * waterfalls, slides and deep basins. Ground built before the redesign keeps its old five levels.
 */
public final class Poolrooms {
    public static final net.lal.backrooms.LevelLinks.Link DRAIN = net.lal.backrooms.LevelLinks.way("pool_drain", "level0", "poolrooms", "The glowing doorway at the bottom of the old pools; back up by a manhole", "rare", true);
    public static final net.lal.backrooms.LevelLinks.Link LADDER = net.lal.backrooms.LevelLinks.way("collective_ladder", "collective", "poolrooms", "A long ladder up from a flooded place", "rare", false).hidden();

    public static final ResourceKey<Level> KEY = ResourceKey.create(Registries.DIMENSION, Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "poolrooms"));
    public static final AttachmentType<String> CAME_FROM = AttachmentRegistry.create(
            Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "poolrooms_came_from"), b -> b.persistent(Codec.STRING));
    /** Cells are built this many cells out from anyone, on their level and the levels next to it. */
    public static final int BUILD_RADIUS = 1;
    public static volatile boolean pauseBuilding;
    /** How many of the game's own drips were stopped (for tests; on the client). */
    public static volatile int dripsStopped;

    private static PoolBuilder building;
    private static Stack stack;
    /** The builder at work: the one floor's, or one of the stack's. */
    private static PoolBuilder working;
    private static int workingOn;
    private static final Map<UUID, Long> MOVED = new HashMap<>();

    private Poolrooms() {}

    public static void init() {
        PayloadTypeRegistry.clientboundPlay().register(PoolPayload.TYPE, PoolPayload.CODEC);
        PoolBlocks.init();
        PoolStyle.init();
        PoolProps.init();
        FloorBlocks.init();
        PoolItems.init();
        PoolSounds.init();
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.SERVER_STARTED.register(server -> {
            ServerLevel L = level(server);
            if (L != null) Data.get(L).noteOldStairs();
        });
    }

    /** Whatever was built before the round stairs were level, near someone: one cell of a level at a time. */
    private static void mendStairs(ServerLevel L, Data d) {
        if (d.uneven().isEmpty()) return;
        for (ServerPlayer p : L.players()) {
            int ci = PoolBuilder.cellOf(p.getX()), cj = PoolBuilder.cellOf(p.getZ());
            for (int i = ci - BUILD_RADIUS; i <= ci + BUILD_RADIUS; i++) for (int j = cj - BUILD_RADIUS; j <= cj + BUILD_RADIUS; j++)
                for (String e : d.unevenAt(i, j)) {
                    mendStairs(L, i, j, Integer.parseInt(e.substring(e.lastIndexOf('|') + 1)));
                    d.level(e);
                    return;
                }
        }
    }

    /** One cell of a level's round stairs put right: how many blocks that changed. */
    public static int mendStairs(ServerLevel L, int i, int j, int lv) {
        return (lv >= FLOOR ? stack(L).floor(lv - FLOOR) : builder(L)).mendStairs(i, j, lv);
    }

    /** For tests: whether what is built from now on has the round stairs as they used to be. */
    public static void oldStairs(boolean old) {
        RoundStair.OLD.set(old);
    }

    public static ServerLevel level(MinecraftServer server) {
        return server.getLevel(KEY);
    }

    /** Set while something on this thread only wants to look at the plans ({@link PoolLook}): it has notes and plans of its own, and the real ones are left alone. */
    static final ThreadLocal<PoolLook> LOOKING = new ThreadLocal<>();

    public static PoolBuilder builder(ServerLevel L) {
        PoolLook look = LOOKING.get();
        if (look != null) return look.builder;
        if (building == null || building.level() != L) building = new PoolBuilder(L, L.getSeed() ^ 0x37L);
        return building;
    }

    /** The stack of floors [23 Dec]. Its number of floors is written down with the first of it that is built. */
    public static Stack stack(ServerLevel L) {
        PoolLook look = LOOKING.get();
        if (look != null) return look.stack;
        if (stack == null || stack.level != L) {
            String n = Data.get(L).find("n|");
            stack = new Stack(L, L.getSeed() ^ 0x37L, n == null ? PoolConfig.get().floors.count : Integer.parseInt(n));
        }
        return stack;
    }

    /** Whether this cell is part of the stack of floors. */
    public static boolean isStack(ServerLevel L, int i, int j) {
        return isDeck(L, i, j) && Data.get(L).isStack(i, j);
    }

    /** The builder of whatever floor a place is on. Give it heights less its {@link PoolBuilder#dy}. */
    public static PoolBuilder at(ServerLevel L, double x, double y, double z) {
        if (!isStack(L, PoolBuilder.cellOf(x), PoolBuilder.cellOf(z))) return builder(L);
        Stack s = stack(L);
        return s.floor(Floors.at(s.count, y));
    }

    /**
     * Whether this cell (all its heights) is on the new main floor: yes if it was started that way; no if anything of it was built the old way (old worlds keep what
     * they have); otherwise decided now, by the config ({@code layout}), and kept.
     */
    /** Which kind of zone a region of the main floor is (0 pool hall, 1 flooded hall, 2 court); for tests. */
    public static int zoneOf(ServerLevel L, int rx, int rz) {
        return DeckLayout.zone(builder(L), rx, rz);
    }

    public static boolean isDeck(ServerLevel L, int i, int j) {
        Data d = Data.get(L);
        if (d.isDeck(i, j)) return true;
        if (d.isOld(i, j) || !PoolConfig.newLayout()) return false;
        if (d.version(i, j) == 3)                                                            // (before it counts as built)
            for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) builder(L).note(Math.floorDiv(i, 2) + x, Math.floorDiv(j, 2) + z);
        if (d.version(i, j) == 4) {
            Stack s = stack(L);
            if (d.find("n|") == null) d.write("n|" + s.count);
            d.addStack(i, j);
            for (int f = 0; f < s.count; f++) s.floor(f).forgetVersion(i, j);
        } else d.addDeck(i, j, PoolConfig.mazeLayout());
        builder(L).forgetVersion(i, j);
        return true;
    }

    /** Builds a cell of a level now, if it isn't yet (a cell of the new main floor is one piece: its level is ignored). */
    public static void ensure(ServerLevel L, int i, int j, int lv) {
        Data d = Data.get(L);
        if (isStack(L, i, j)) {
            if (lv < FLOOR) lv = FLOOR + stack(L).main();
        } else if (isDeck(L, i, j)) lv = PoolBuilder.MAIN;
        else if (lv >= FLOOR) lv = 0;
        if (d.has(i, j, lv)) return;
        if (lv >= FLOOR) stack(L).floor(lv - FLOOR).build(i, j, PoolBuilder.MAIN);
        else builder(L).build(i, j, lv);
        d.add(i, j, lv);
    }

    /** Builds a piece that's there already over again, as it was planned; false if it isn't there. */
    public static boolean again(ServerLevel L, BlockPos p) {
        int i = PoolBuilder.cellOf(p.getX()), j = PoolBuilder.cellOf(p.getZ());
        int lv = isStack(L, i, j) ? FLOOR + Floors.at(stack(L).count, p.getY()) : isDeck(L, i, j) ? PoolBuilder.MAIN : PoolBuilder.levelOf(p.getY());
        if (!Data.get(L).has(i, j, lv)) return false;
        if (lv >= FLOOR) stack(L).floor(lv - FLOOR).build(i, j, PoolBuilder.MAIN); else builder(L).build(i, j, lv);
        return true;
    }

    /** Builds what is at a place, and the floors a way through it leads to, if it is not built. */
    public static void ensureAt(ServerLevel L, BlockPos p) {
        int i = PoolBuilder.cellOf(p.getX()), j = PoolBuilder.cellOf(p.getZ());
        ensure(L, i, j, 0);
        if (isStack(L, i, j)) ensure(L, i, j, FLOOR + Floors.at(stack(L).count, p.getY()));
    }

    /** The nearest places of a kind there are, by the seed, built or not. */
    public static java.util.List<BlockPos> find(ServerLevel L, String thing, int x, int z) {
        return find(L, thing, x, DeckLayout.D, z);
    }

    public static java.util.List<BlockPos> find(ServerLevel L, String thing, int x, int y, int z) {
        if (PoolPlaces.words().contains(thing)) return PoolPlaces.find(L, thing, new BlockPos(x, y, z));
        java.util.List<BlockPos> out = new java.util.ArrayList<>(DeckFloors.find(builder(L), thing, x, z));
        if (PoolConfig.floorLayout()) out.addAll(DeckFloors.find(stack(L).floor(stack(L).main()), thing, x, z));
        out.sort(java.util.Comparator.comparingDouble(q -> q.distToCenterSqr(x, q.getY(), z)));
        return out;
    }

    /** What the levels of the stack are numbered from, in what is built: this for its top floor, and so on down. */
    public static final int FLOOR = 10;

    /** Test hook: every cell within this many cells of (x, z), on these levels, now. */
    public static PoolBuilder buildAround(ServerLevel L, int x, int z, int radius, int... levels) {
        int ci = PoolBuilder.cellOf(x), cj = PoolBuilder.cellOf(z);
        for (int lv : levels)
            for (int i = ci - radius; i <= ci + radius; i++)
                for (int j = cj - radius; j <= cj + radius; j++) ensure(L, i, j, lv);
        return builder(L);
    }

    private static int[] next(ServerLevel L, Data d) {
        int[] best = null;
        double bd = Double.MAX_VALUE;
        for (ServerPlayer p : L.players()) {
            int pl = PoolBuilder.levelOf(p.getY()), ci = PoolBuilder.cellOf(p.getX()), cj = PoolBuilder.cellOf(p.getZ());
            for (int i = ci - BUILD_RADIUS; i <= ci + BUILD_RADIUS; i++)
                for (int j = cj - BUILD_RADIUS; j <= cj + BUILD_RADIUS; j++) {
                    double dx = (i + 0.5) * PoolBuilder.CELL - p.getX(), dz = (j + 0.5) * PoolBuilder.CELL - p.getZ();
                    if (isStack(L, i, j)) {                                      // the stack: the floor you are on, then those over and under it, and all that an atrium shows you
                        Stack s = stack(L);
                        int on = Floors.at(s.count, p.getY());
                        for (int f = 0; f < s.count; f++) {
                            if (d.has(i, j, FLOOR + f) || Math.abs(f - on) > 1 && !shows(s, i, j, on, f)) continue;
                            double cost = dx * dx + dz * dz + Math.abs(f - on) * 5000;
                            if (cost < bd) { bd = cost; best = new int[]{i, j, FLOOR + f}; }
                        }
                        continue;
                    }
                    if (isDeck(L, i, j)) {                                       // the new main floor: one piece a cell
                        if (d.has(i, j, PoolBuilder.MAIN)) continue;
                        double cost = dx * dx + dz * dz;
                        if (cost < bd) { bd = cost; best = new int[]{i, j, PoolBuilder.MAIN}; }
                        continue;
                    }
                    for (int lv = Math.max(0, pl - 1); lv <= Math.min(PoolBuilder.LEVELS - 1, pl + 1); lv++) {
                        if (d.has(i, j, lv)) continue;
                        double cost = dx * dx + dz * dz + Math.abs(lv - pl) * 6000;
                        if (cost < bd) { bd = cost; best = new int[]{i, j, lv}; }
                    }
                }
        }
        return best;
    }

    /** Whether something in this cell's region is open from one floor to another. */
    private static boolean shows(Stack s, int i, int j, int on, int f) {
        for (Stack.Feature q : s.of(Math.floorDiv(i, 2), Math.floorDiv(j, 2))) if (q.on(on) && q.on(f)) return true;
        return false;
    }

    // ------------------------------------------------------------------ getting in, about, and out

    /** Somewhere to stand on a level near (x, z): dry floor if there is any; in the water if wet is wanted and there's a pool. */
    public static BlockPos spot(ServerLevel L, int lv, int x, int z, boolean wet) {
        PoolBuilder b = builder(L);
        BlockPos dry = null;
        for (int r = 0; r <= 72; r++)
            for (int dx = -r; dx <= r; dx++)
                for (int dz = -r; dz <= r; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != r) continue;
                    int i = PoolBuilder.cellOf(x + dx), j = PoolBuilder.cellOf(z + dz);
                    PoolBuilder q = isStack(L, i, j) ? stack(L).floor(lv >= FLOOR ? lv - FLOOR : stack(L).main()) : b;
                    if (q.stack != null && q.stack.at(q.floor, x + dx, z + dz) != null) continue;
                    PoolBuilder.Col c = q.column(isDeck(L, i, j) ? PoolBuilder.MAIN : lv, x + dx, z + dz);
                    if (c.kind != PoolBuilder.Col.OPEN || c.ceil - c.floor < 4) continue;
                    if (wet && c.water != Integer.MIN_VALUE && c.water - c.floor >= 2) return new BlockPos(x + dx, c.water + q.dy, z + dz);
                    if ((c.water == Integer.MIN_VALUE || c.water - c.floor <= 1) && dry == null) {
                        dry = new BlockPos(x + dx, c.floor + 1 + q.dy, z + dz);
                        if (!wet) return dry;
                    }
                }
        return dry != null ? dry : new BlockPos(x, lv >= FLOOR ? stack(L).walk(lv - FLOOR) : PoolBuilder.WALK[lv], z);
    }

    /** Where you come in: the bright pool halls on the top level. */
    public static BlockPos arrival(ServerLevel L) {
        return spot(L, 0, 20, 20, isDeck(L, PoolBuilder.cellOf(20), PoolBuilder.cellOf(20)));      // on the new main floor you come up in a pool (the way in is the doorway at the bottom of an old one)
    }

    /** From the deep drain at the bottom of the old pools under Level 0. */
    public static void enterFromDrain(ServerLevel from, ServerPlayer p, BlockPos drain) {
        if (!cooled(p)) return;
        net.lal.backrooms.LevelLinks.by(p, DRAIN);
        p.setAttached(CAME_FROM, from.dimension().identifier() + "|" + drain.getX() + "|" + (drain.getY() + 3) + "|" + drain.getZ());
        enter(p);
    }

    public static boolean enter(ServerPlayer p) {
        ServerLevel L = level(p.level().getServer());
        if (L == null) {
            p.sendOverlayMessage(Component.literal("The drain gurgles. Nothing else."));
            return false;
        }
        for (int i = -1; i <= 0; i++)
            for (int j = -1; j <= 0; j++) ensure(L, i, j, 0);
        BlockPos at = arrival(L);
        L.playSound(null, at, PoolSounds.DRAIN, SoundSource.BLOCKS, 1.2f, 0.8f);
        BackroomsDims.send(p, L, at.getX() + 0.5, at.getY(), at.getZ() + 0.5, -45);
        p.sendOverlayMessage(Component.literal("The water pulls you down, and down, and lets you go somewhere bright. White tile, still water, the hum. The poolrooms, the real ones."));
        return true;
    }

    /** Up the long ladder from the flooded place under The Collective: out of a drain at the edge of a pool. */
    public static boolean enterFromBelow(ServerPlayer p) {
        ServerLevel L = level(p.level().getServer());
        if (L == null || !cooled(p)) return false;
        net.lal.backrooms.LevelLinks.by(p, LADDER);
        for (int t = 0; t < 6; t++) {
            int x = 20 + (p.getRandom().nextInt(1600) - 800), z = 20 + (p.getRandom().nextInt(1600) - 800), i = PoolBuilder.cellOf(x), j = PoolBuilder.cellOf(z);
            int lv = isDeck(L, i, j) ? PoolBuilder.MAIN : 0;
            for (int di = -1; di <= 1; di++) for (int dj = -1; dj <= 1; dj++) ensure(L, i + di, j + dj, lv);
            BlockPos wet = spot(L, lv, x, z, true), at = edge(L, wet);
            if (at == null) continue;
            var floor = PoolBlocks.DRAIN.defaultBlockState();
            L.setBlock(at.below(), floor, net.minecraft.world.level.block.Block.UPDATE_ALL);
            L.playSound(null, at, PoolSounds.DRAIN, SoundSource.BLOCKS, 0.9f, 1.2f);
            BackroomsDims.send(p, L, at.getX() + 0.5, at.getY(), at.getZ() + 0.5, p.getYRot());
            p.sendOverlayMessage(Component.literal("You put your shoulder to the cover and it lifts. Light. Wet tile. You climb out beside a pool."));
            return true;
        }
        return enter(p);
    }

    /** The nearest whole tile floor beside a pool to a place in its water, or null. */
    private static BlockPos edge(ServerLevel L, BlockPos wet) {
        for (int r = 1; r <= 14; r++) for (int dx = -r; dx <= r; dx++) for (int dz = -r; dz <= r; dz++) {
            if (Math.max(Math.abs(dx), Math.abs(dz)) != r) continue;
            for (int dy = 2; dy >= -1; dy--) {
                BlockPos q = wet.offset(dx, dy, dz);
                if (!L.getBlockState(q).isAir() || !L.getBlockState(q.above()).isAir() || !L.getFluidState(q.below()).isEmpty() || !L.getBlockState(q.below()).isCollisionShapeFullBlock(L, q.below())) continue;
                for (var d : net.minecraft.core.Direction.Plane.HORIZONTAL) if (!L.getFluidState(q.below().relative(d)).isEmpty() || !L.getFluidState(q.below(2).relative(d)).isEmpty()) return q;
            }
        }
        return null;
    }

    /** A drain or a slide: down to the level below, into its water if it has any near. */
    public static void down(ServerLevel L, ServerPlayer p, BlockPos from, String how) {
        if (L.dimension() != KEY || !cooled(p)) return;
        if (how.equals("slide")) net.lal.backrooms.achieve.Feats.fire(net.lal.backrooms.achieve.Feats.INTERACTED, p, "slide");
        if (how.equals("slide") && net.lal.backrooms.fun.FunWays.slid(L, p, from)) return;
        if (isDeck(L, PoolBuilder.cellOf(from.getX()), PoolBuilder.cellOf(from.getZ()))) {      // (the new main floor has no levels under it, and its own ways down)
            p.sendOverlayMessage(Component.literal("It doesn't go any further down."));
            return;
        }
        int lv = PoolBuilder.levelOf(from.getY() + 1);
        if (lv + 1 >= PoolBuilder.LEVELS) {
            p.sendOverlayMessage(Component.literal("It doesn't go any further down."));
            return;
        }
        int i = PoolBuilder.cellOf(from.getX()), j = PoolBuilder.cellOf(from.getZ());
        for (int di = -1; di <= 1; di++) for (int dj = -1; dj <= 1; dj++) ensure(L, i + di, j + dj, lv + 1);
        BlockPos at = spot(L, lv + 1, from.getX(), from.getZ(), true);
        L.playSound(null, from, how.equals("slide") ? PoolSounds.SLIDE : PoolSounds.DRAIN, SoundSource.BLOCKS, 1.4f, 1.0f);
        p.teleportTo(L, at.getX() + 0.5, at.getY(), at.getZ() + 0.5, java.util.Set.of(), p.getYRot(), 0, false);
        L.playSound(null, at, net.minecraft.sounds.SoundEvents.PLAYER_SPLASH_HIGH_SPEED, SoundSource.PLAYERS, 1.0f, 1.0f);
        p.sendOverlayMessage(Component.literal((how.equals("slide") ? "Down the slide, round and round in the dark, and out with a splash into "
                : "The drain sucks you down a long pipe, and spits you out into ") + PoolBuilder.AREA_TITLES[builder(L).area(lv + 1, at.getX(), at.getZ())] + "."));
    }

    /** Where in the poolrooms a player is, in words ({@code /backrooms where}). */
    public static String areaOf(ServerLevel L, ServerPlayer p) {
        return areaOf(L, p.blockPosition());
    }

    public static String areaOf(ServerLevel L, BlockPos p) {
        PoolBuilder b = at(L, p.getX(), p.getY(), p.getZ());
        if (b.stack != null) {
            Stack.Feature f = b.stack.within(p.getX(), p.getY(), p.getZ());
            String what = f != null ? f.type.title != null ? f.type.title : "a stairwell" : b.placeName(p.getX(), p.getZ());
            if (what == null) what = DeckLayout.title(DeckLayout.zone(b, Math.floorDiv(p.getX(), PoolBuilder.REGION), Math.floorDiv(p.getZ(), PoolBuilder.REGION)));
            return what + ", on " + b.kind.title;
        }
        if (!isDeck(L, PoolBuilder.cellOf(p.getX()), PoolBuilder.cellOf(p.getZ())))
            return PoolBuilder.AREA_TITLES[b.area(PoolBuilder.levelOf(p.getY()), p.getX(), p.getZ())];
        int under = b.under(p.getX(), p.getY(), p.getZ());
        String own = under == 0 ? b.placeName(p.getX(), p.getZ()) : null;
        if (own != null) return own;
        return under < 0 ? "a deep basin" : under > 0 ? DeckFloors.LOWER_TITLES[under]
                : DeckLayout.title(DeckLayout.zone(b, Math.floorDiv(p.getX(), PoolBuilder.REGION), Math.floorDiv(p.getZ(), PoolBuilder.REGION)));
    }

    private static boolean cooled(ServerPlayer p) {
        long now = p.level().getGameTime();
        Long last = MOVED.get(p.getUUID());
        if (last != null && now - last < 40 && now >= last) return false;
        MOVED.put(p.getUUID(), now);
        return true;
    }

    /** Up the ladder and out through the manhole: back where you came in, or somewhere in Level 0. */
    public static void leave(ServerPlayer p) {
        MinecraftServer server = p.level().getServer();
        String s = p.getAttached(CAME_FROM);
        ServerLevel to = null;
        BlockPos at = null;
        if (s != null) {
            String[] q = s.split("\\|");
            to = server.getLevel(ResourceKey.create(Registries.DIMENSION, Identifier.parse(q[0])));
            at = new BlockPos(Integer.parseInt(q[1]), Integer.parseInt(q[2]), Integer.parseInt(q[3]));
        }
        if (to == null) {
            to = Level0Dimension.level(server);
            if (to == null) to = server.overworld();
            at = to.dimension() == BackroomsDims.LEVEL0 ? Level0Dimension.randomSpot(to, p.getRandom(), 25) : to.getRespawnData().pos();
        }
        net.lal.backrooms.LevelLinks.by(p, DRAIN);
        p.removeAttached(CAME_FROM);
        BackroomsDims.send(p, to, at.getX() + 0.5, at.getY(), at.getZ() + 0.5, p.getYRot());
        p.sendOverlayMessage(Component.literal("You shove the manhole cover aside and climb out, dripping."));
    }

    // ------------------------------------------------------------------ every tick

    public static void tick(MinecraftServer server) {
        ServerLevel L = level(server);
        long now = server.getTickCount();
        if (L != null && !L.players().isEmpty()) {
            Data d = Data.get(L);
            if (!pauseBuilding) {
                if (working == null || !working.busy()) {
                    int[] c = next(L, d);
                    if (c != null && net.lal.backrooms.Ahead.ready(L, net.lal.backrooms.Ahead.Area.cell(c[0], c[1], PoolBuilder.CELL))) {
                        working = c[2] >= FLOOR ? stack(L).floor(c[2] - FLOOR) : builder(L);
                        workingOn = c[2];
                        working.start(c[0], c[1], Math.min(c[2], PoolBuilder.MAIN));
                    }
                }
                if (working != null && working.busy()) {
                    int[] c = working.current();
                    if (working.run(12_000_000L)) d.add(c[0], c[1], workingOn);
                }
            }
            PoolLife.tick(L, now);
            PoolFog.tick(L, now);
            if (now % 5 == 0 && !pauseBuilding) mendStairs(L, d);
            if (now % 20 == 0)
                for (ServerPlayer p : L.players()) {
                    boolean deck = isDeck(L, PoolBuilder.cellOf(p.getX()), PoolBuilder.cellOf(p.getZ()));
                    PoolBuilder b = at(L, p.getX(), p.getY(), p.getZ());
                    int x = p.getBlockX(), y = p.getBlockY() - b.dy, z = p.getBlockZ(), lv = deck ? PoolBuilder.MAIN : PoolBuilder.levelOf(p.getY());
                    int under = deck && b.stack == null ? b.under(x, p.getY(), z) : 0, tint = deck ? b.tint(x, y, z) : 0;
                    int area = under != 0 ? DeckFloors.area(under) : deck && b.ambience(x, y, z) >= 0 ? b.ambience(x, y, z) : b.area(lv, x, z);
                    int mint = deck && (b.stack == null || b.stack.within(x, p.getBlockY(), z) == null) && DeckLayout.zone(b, Math.floorDiv(x, 128), Math.floorDiv(z, 128)) == DeckLayout.MINT ? 1 : 0;
                    ServerPlayNetworking.send(p, new PoolPayload(area, deck ? 0 : lv, deck && b.stack == null && DeckFloors.inBasin(b, x, p.getY(), z) ? 4 : under >= DeckFloors.UNDERCROFT ? 3 : under > 0 ? 2 : tint != 0 ? tint : mint,
                            b.kind == null ? 0 : b.kind.ordinal() + 1, PoolFog.at(L, p)));
                }
        }
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            PoolItems.tickFloat(p);
            if (now % 20 == 0) PoolItems.second(p);
        }
    }

    public static boolean firstAidUsed(ServerLevel L, BlockPos p) {
        return L.dimension() == KEY ? Data.get(L).entries.contains("aid|" + p.asLong()) : USED_ELSEWHERE.contains(p.asLong());
    }

    private static final Set<Long> USED_ELSEWHERE = new HashSet<>();

    public static void useFirstAid(ServerLevel L, BlockPos p) {
        if (L.dimension() != KEY) {
            USED_ELSEWHERE.add(p.asLong());
            return;
        }
        Data d = Data.get(L);
        d.entries.add("aid|" + p.asLong());
        d.setDirty();
    }

    /** Whether something that gives what it holds only once (a bag, a shelf, a logbook) has been gone through. */
    static boolean used(ServerLevel L, BlockPos p) {
        return firstAidUsed(L, p);
    }

    static void use(ServerLevel L, BlockPos p) {
        useFirstAid(L, p);
    }

    /** For tests. */
    public static void forgetUsed(ServerLevel L, BlockPos p) {
        USED_ELSEWHERE.remove(p.asLong());
    }

    public static void clear() {
        building = working = null;
        stack = null;
        MOVED.clear();
        PoolFog.clear();
    }

    // ------------------------------------------------------------------ what's built

    public static class Data extends SavedData {
        private static final Codec<Data> CODEC = Codec.STRING.listOf().xmap(Data::new, d -> d.entries);
        public static final SavedDataType<Data> TYPE = new SavedDataType<>(Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "poolrooms_dim"), Data::new, CODEC, null);
        final List<String> entries;
        private Set<String> units;

        public Data() {
            this(new ArrayList<>());
        }

        private Data(List<String> e) {
            entries = new ArrayList<>(e);
        }

        /** The same notes, to be looked at (and scribbled on) somewhere else: never saved. */
        Data copy() { return new Data(entries); }

        public static Data get(ServerLevel L) {
            PoolLook look = LOOKING.get();
            if (look != null) return look.notes;
            return L.getDataStorage().computeIfAbsent(TYPE);
        }

        private Set<String> units() {
            if (units == null) {
                units = new HashSet<>();
                for (String e : entries) if (e.startsWith("u|")) units.add(e);
            }
            return units;
        }

        private Set<String> decks;

        private Set<String> decks() {
            if (decks == null) {
                decks = new HashSet<>();
                for (String e : entries) if (e.startsWith("v2|") || e.startsWith("v3|") || e.startsWith("v4|")) decks.add(e);
            }
            return decks;
        }

        /** Whether this cell column was started on the new main floor. */
        public boolean isDeck(int i, int j) {
            return decks().contains("v2|" + i + "|" + j) || decks().contains("v3|" + i + "|" + j) || isStack(i, j);
        }

        boolean isStack(int i, int j) {
            return decks().contains("v4|" + i + "|" + j);
        }

        void addStack(int i, int j) {
            if (decks().add("v4|" + i + "|" + j)) {
                entries.add("v4|" + i + "|" + j);
                setDirty();
            }
        }

        /** How a cell was built, or would be now: 1 the old five levels, 2 the open main floor, 3 the maze, 4 the stack of floors. */
        int version(int i, int j) {
            if (isStack(i, j)) return 4;
            if (decks().contains("v3|" + i + "|" + j)) return 3;
            if (decks().contains("v2|" + i + "|" + j)) return 2;
            if (isOld(i, j) || !PoolConfig.newLayout()) return 1;
            if (!PoolConfig.floorLayout()) return PoolConfig.mazeLayout() ? 3 : 2;
            int x = Math.floorDiv(i, 2) * 2, z = Math.floorDiv(j, 2) * 2;                      // a region begun as one floor of maze is finished as one: its rooms run across its cells
            for (int k = 0; k < 4; k++) if (decks().contains("v3|" + (x + (k & 1)) + "|" + (z + (k >> 1)))) return 3;
            return 4;
        }

        private Map<String, String> notes;

        private Map<String, String> notes() {
            if (notes == null) {
                notes = new HashMap<>();
                for (String e : entries) if (e.startsWith("m|") || e.startsWith("o|") || e.startsWith("s|") || e.startsWith("n|")) note(e);
            }
            return notes;
        }

        private void note(String e) {
            int k = e.lastIndexOf('|') + 1;
            notes.put(e.substring(0, k), e.substring(k));
        }

        /** What was written down under a key ("m|x|z|": a region of the maze; "o|x|z|": whether it is an open one), or null. */
        String find(String key) {
            return notes().get(key);
        }

        void write(String e) {
            notes();
            note(e);
            entries.add(e);
            setDirty();
        }

        boolean isMaze(int i, int j) {
            return decks().contains("v3|" + i + "|" + j);
        }

        void addDeck(int i, int j, boolean maze) {
            String v = maze ? "v3|" : "v2|";
            if (decks().add(v + i + "|" + j)) {
                entries.add(v + i + "|" + j);
                setDirty();
            }
        }

        /** Whether any of the old five levels of this cell column was built. */
        public boolean isOld(int i, int j) {
            for (int lv = 0; lv < PoolBuilder.LEVELS; lv++) if (has(i, j, lv)) return true;
            return false;
        }

        public boolean has(int i, int j, int lv) {
            return units().contains("u|" + i + "|" + j + "|" + lv);
        }

        void add(int i, int j, int lv) {
            String k = "u|" + i + "|" + j + "|" + lv;
            if (units().add(k)) {
                entries.add(k);
                setDirty();
            }
        }

        private Set<String> uneven;

        /** The first time a world is opened with level round stairs: everything in it so far may have the old ones. */
        void noteOldStairs() {
            if (entries.contains("stairs")) return;
            for (String u : new ArrayList<>(units())) entries.add("rs" + u.substring(1));
            entries.add("stairs");
            uneven = null;
            setDirty();
        }

        Set<String> uneven() {
            if (uneven == null) {
                uneven = new HashSet<>();
                for (String e : entries) if (e.startsWith("rs|")) uneven.add(e);
            }
            return uneven;
        }

        List<String> unevenAt(int i, int j) {
            List<String> out = new ArrayList<>();
            for (int lv = 0; lv < FLOOR + 8; lv++) if (uneven().contains("rs|" + i + "|" + j + "|" + lv)) out.add("rs|" + i + "|" + j + "|" + lv);
            return out;
        }

        void level(String e) {
            uneven().remove(e);
            entries.remove(e);
            setDirty();
        }

        public int count() {
            return units().size();
        }
    }
}
