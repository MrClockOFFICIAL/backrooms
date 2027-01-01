package net.lal.backrooms.studio;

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
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

/**
 * The Abandoned Studio ({@code backrooms:studio}): an endless, empty complex of recording and rehearsal studios deep under Level 0, built a
 * cell at a time around whoever is in it ({@link StudioBuilder}). In: a bottomless pit in one of Level 0's pit grids (or {@code /backrooms go studio}).
 * Out: a stage door marked EXIT. Rarely a back corridor ends in a plain door onto the Hollow Suburb or the Red Street.
 */
public final class Studio {
    public static final net.lal.backrooms.LevelLinks.Link PIT = net.lal.backrooms.LevelLinks.way("studio_pit", "level0", "studio", "A pit with no visible bottom, or spiral stairs going down", "rare", false);
    public static final net.lal.backrooms.LevelLinks.Link STAIR = net.lal.backrooms.LevelLinks.way("studio_stair", "studio", "level0", "A stage door with an EXIT sign, and the stairs behind it", "several in each part of it", false);

    /** Where a player went into a special place from, "x|y|z" in the studio. */
    public static final AttachmentType<String> CAME_FROM = AttachmentRegistry.create(
            Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "studio_came_from"), b -> b.persistent(Codec.STRING));
    public static final AttachmentType<Integer> LOOPS = AttachmentRegistry.create(
            Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "street_loops"), b -> b.persistent(Codec.INT));
    /** Special places sit far out, at fixed spots. */
    public static final int SUBURB_X = 400_000, STREET_X = 500_000, STAIR_X = 600_000, STAIR_LEN = 48;
    public static final int BUILD_RADIUS = 2;
    /** Test hook: no building around players on the tick. */
    public static volatile boolean paused;
    /** Test hook: cells come out as they did before the redesign (to have an older world to join on to). */
    public static volatile boolean oldStyle;

    private static StudioBuilder builder;
    private static final Map<UUID, Long> MOVED = new HashMap<>();

    private Studio() {}

    public static void init() {
        StudioBlocks.init();
        StudioFigure.init();
        StudioNet.init();
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.SERVER_STARTING.register(s -> StudioTapes.reload());
    }

    /** The Studio is a band of the Level 0 dimension now (see {@link net.lal.backrooms.Strata}). */
    public static ServerLevel level(MinecraftServer s) {
        return Level0Dimension.level(s);
    }

    /** Whether a place in Level 0's dimension is in the Studio's band. */
    public static boolean in(net.minecraft.world.level.Level l, double y) {
        return net.lal.backrooms.Strata.of(l, y) == net.lal.backrooms.Strata.STUDIO;
    }

    public static StudioBuilder builder(ServerLevel L) {
        if (builder == null || builder.level() != L) builder = new StudioBuilder(L, L.getSeed() ^ 0x57D10L);
        return builder;
    }

    public static void clear() {
        builder = null;
        StudioRegions.clear();
        StudioLights.clear();
        StudioVisitors.clear();
        StudioSong.clear();
        StudioNoise.clear();
        StudioDock.clear();
        MOVED.clear();
    }

    /** Builds a piece that's there already over again, as it was planned; false if it isn't there. */
    public static boolean again(ServerLevel L, int level, int i, int j) {
        Data d = Data.get(L);
        if (!d.has(level, i, j)) return false;
        if (level == StudioLevels.MIDDLE && d.old(i, j)) builder(L).build(i, j); else StudioRegions.build(L, level, i, j);
        return true;
    }

    public static void ensure(ServerLevel L, int i, int j) {
        ensure(L, StudioLevels.MIDDLE, i, j);
    }

    public static void ensure(ServerLevel L, int level, int i, int j) {
        Data d = Data.get(L);
        if (d.has(level, i, j)) return;
        if (oldStyle && level == StudioLevels.MIDDLE) builder(L).build(i, j);
        else {
            StudioRegions.build(L, level, i, j);
            if (level == StudioLevels.MIDDLE) d.addKey("n|" + i + "|" + j);
        }
        d.add(level, i, j);
    }

    public static void ensureAround(ServerLevel L, int x, int z, int r) {
        ensureAround(L, StudioLevels.MIDDLE, x, z, r);
    }

    public static void ensureAround(ServerLevel L, int level, int x, int z, int r) {
        int ci = Math.floorDiv(x, StudioBuilder.CELL), cj = Math.floorDiv(z, StudioBuilder.CELL);
        for (int i = ci - r; i <= ci + r; i++) for (int j = cj - r; j <= cj + r; j++) ensure(L, level, i, j);
    }

    private static boolean cooled(ServerPlayer p) {
        long now = p.level().getGameTime();
        Long last = MOVED.get(p.getUUID());
        if (last != null && now - last < 30 && now >= last) return false;
        MOVED.put(p.getUUID(), now);
        return true;
    }

    // ------------------------------------------------------------------ in

    /** Wakes you on a studio's wooden floor among the cables, unhurt. */
    public static boolean enter(ServerPlayer p) {
        ServerLevel L = level(p.level().getServer());
        if (L == null) return false;
        ensureAround(L, 16, 16, 1);
        BlockPos at = builder(L).arrival(0, 0);
        p.fallDistance = 0;
        BackroomsDims.send(p, L, at.getX() + 0.5, at.getY(), at.getZ() + 0.5, p.getYRot());
        p.fallDistance = 0;
        return true;
    }

    /** The bottomless pit: dark, then you wake. */
    public static void fall(ServerPlayer p) {
        if (!cooled(p)) return;
        boolean walked = p.getDeltaMovement().y > -0.6 && p.onGround();      // down the stair, not through a pit
        net.lal.backrooms.LevelLinks.by(p, PIT);
        if (enter(p)) p.sendOverlayMessage(Component.literal(walked
                ? "The stairs go on longer than they should. Then you are standing on a wooden floor, among the cables."
                : "You fall for a long time. Then you are lying on a wooden floor, among the cables, and nothing hurts."));
    }

    // ------------------------------------------------------------------ out and about

    /** A stage door: onto a long concrete stair that climbs to a landing and a spiral stairwell on up into Level 0 (see {@link StudioBuilder#stair}). */
    public static void leave(ServerPlayer p) {
        net.lal.backrooms.LevelLinks.by(p, STAIR);
        ServerLevel L = level(p.level().getServer());
        if (L == null) return;
        BlockPos at = builder(L).stair();
        p.removeAttached(CAME_FROM);
        p.teleportTo(L, at.getX() + 0.5, at.getY(), at.getZ() + 0.5, Set.of(), -90, 0, false);
    }

    /** A plain door in a back corridor (kind 1 the Hollow Suburb, 2 the Red Street), or the way back out of either (kind 3). */
    public static void useDoor(ServerLevel L, BlockPos door, int kind, ServerPlayer p) {
        if (!cooled(p)) return;
        if (kind == 3) {
            String s = p.getAttached(CAME_FROM);
            BlockPos at = null;
            if (s != null) {
                String[] q = s.split("\\|");
                at = new BlockPos(Integer.parseInt(q[0]), Integer.parseInt(q[1]), Integer.parseInt(q[2]));
            }
            if (at == null) {
                leave(p);
                return;
            }
            p.removeAttached(CAME_FROM);
            p.teleportTo(L, at.getX() + 0.5, at.getY(), at.getZ() + 0.5, Set.of(), p.getYRot() + 180, 0, false);
            return;
        }
        p.setAttached(CAME_FROM, door.getX() + "|" + door.getY() + "|" + door.getZ());
        BlockPos at = kind == 1 ? builder(L).suburb() : builder(L).street(0);
        if (kind == 2) p.setAttached(LOOPS, 0);
        p.teleportTo(L, at.getX() + 0.5, at.getY(), at.getZ() + 0.5, Set.of(), kind == 1 ? 180 : -90, 0, false);
    }

    /** The Red Street's tunnel: out at the start of the same street, a little different. */
    public static void tunnel(ServerLevel L, ServerPlayer p) {
        if (!cooled(p)) return;
        int n = (p.getAttachedOrElse(LOOPS, 0)) + 1;
        p.setAttached(LOOPS, n);
        BlockPos at = builder(L).street(n);
        p.teleportTo(L, at.getX() + 0.5, at.getY(), at.getZ() + 0.5, Set.of(), -90, 0, false);
    }

    /** Sprinting near a speaker, now and then, sets it squealing (feedback): loud, from the speaker itself, and it costs a little sanity. Never explained. */
    private static void feedback(ServerLevel L) {
        if (L.getGameTime() % 20 != 0) return;
        for (ServerPlayer p : L.players()) {
            if (p.isCreative() || p.isSpectator() || p.getX() > 300_000 || !in(L, p.getY())) continue;
            // a tape through the desk: now and then a speaker squeals
            boolean tape = net.lal.backrooms.cassette.Broadcasts.deskPlayingNear(L, p.blockPosition(), 30);
            if (!(p.isSprinting() && p.getRandom().nextInt(10) == 0) && !(tape && p.getRandom().nextInt(20) == 0)) continue;
            BlockPos at = p.blockPosition(), best = null;
            double bd = 144;
            BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
            for (int dx = -12; dx <= 12; dx++) for (int dz = -12; dz <= 12; dz++) for (int dy = -3; dy <= 6; dy++) {
                if (!StudioProps.isSpeaker(L.getBlockState(m.set(at.getX() + dx, at.getY() + dy, at.getZ() + dz)))) continue;
                double d = dx * dx + dz * dz + dy * dy;
                if (d < bd) { bd = d; best = m.immutable(); }
            }
            if (best == null) continue;
            L.playSound(null, best, net.lal.backrooms.LevelSounds.STUDIO_FEEDBACK, net.minecraft.sounds.SoundSource.AMBIENT, 1.5f, 1f);
            net.lal.backrooms.sanity.Sanity.add(p, -3f);
        }
    }

    public static void tick(MinecraftServer server) {
        ServerLevel L = level(server);
        if (L == null || L.players().isEmpty()) return;
        feedback(L);
        StudioLights.tick(L);
        StudioSong.tick(L);
        StudioVisitors.tick(L);
        StudioNoise.tick(L);
        StudioDock.tick(L);
        if (paused) return;
        int built = 0;
        for (ServerPlayer p : L.players()) {
            if (!in(L, p.getY()) || Math.abs(p.getX()) > 100_000) continue;     // not down here, or in the Suburb or the Street rather than the cells
            int ci = Math.floorDiv(p.getBlockX(), StudioBuilder.CELL), cj = Math.floorDiv(p.getBlockZ(), StudioBuilder.CELL);
            int level = StudioLevels.of(p.getY());
            built = around(L, level, ci, cj, BUILD_RADIUS, built);
            // half way up a stairwell or a ladder, the level it comes out on is built before you are there (going down, you are in the lower one's heights as soon as you leave)
            if (level < StudioLevels.TOP && p.getY() > StudioLevels.floor(level) + 11 && StudioRegions.room(L, p.blockPosition()) == null) built = around(L, level + 1, ci, cj, 1, built);
        }
    }

    private static int around(ServerLevel L, int level, int ci, int cj, int r, int built) {
        Data d = Data.get(L);
        for (int i = ci - r; i <= ci + r && built < 3; i++)
            for (int j = cj - r; j <= cj + r && built < 3; j++)
                if (!d.has(level, i, j) && (i == ci && j == cj || net.lal.backrooms.Ahead.ready(L, net.lal.backrooms.Ahead.Area.cell(i, j, StudioBuilder.CELL)))) {
                    ensure(L, level, i, j);
                    built++;
                }
        return built;
    }

    // ------------------------------------------------------------------ what's built

    public static class Data extends SavedData {
        private static final Codec<Data> CODEC = Codec.STRING.listOf().xmap(Data::new, d -> d.entries);
        public static final SavedDataType<Data> TYPE = new SavedDataType<>(Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "studio_dim"), Data::new, CODEC, null);
        final List<String> entries;
        private Set<String> set;
        private Map<String, String> values;

        public Data() {
            this(new ArrayList<>());
        }

        private Data(List<String> e) {
            entries = new ArrayList<>(e);
        }

        public static Data get(ServerLevel L) {
            return L.getDataStorage().computeIfAbsent(TYPE);
        }

        private Set<String> set() {
            if (set == null) set = new HashSet<>(entries);
            return set;
        }

        public boolean has(int i, int j) {
            return set().contains("c|" + i + "|" + j);
        }

        /** The same for one of the levels (the middle one's cells are written down as they were when it was the only one). */
        public boolean has(int level, int i, int j) {
            return set().contains(cell(level, i, j));
        }

        private static String cell(int level, int i, int j) {
            return "c|" + i + "|" + j + (level == StudioLevels.MIDDLE ? "" : "|" + level);
        }

        /** Whether a cell stands from before the redesign. */
        public boolean old(int i, int j) {
            return has(i, j) && !set().contains("n|" + i + "|" + j);
        }

        /** What was written down under a key (keys of the form name|value, one of each name). */
        String find(String name) {
            if (values == null) {
                values = new HashMap<>();
                for (String e : entries) if (e.startsWith("p|")) values.put(e.substring(0, e.indexOf('=')), e.substring(e.indexOf('=') + 1));
            }
            return values.get(name);
        }

        void write(String name, String value) {
            find(name);
            values.put(name, value);
            addKey(name + "=" + value);
        }

        void add(int level, int i, int j) {
            addKey(cell(level, i, j));
        }

        public boolean hasKey(String k) {
            return set().contains(k);
        }

        public void addKey(String k) {
            if (set().add(k)) {
                entries.add(k);
                setDirty();
            }
        }

        public int count() {
            return entries.size();
        }

        /** The door at a position, if one was recorded: its kind. */
        public int door(BlockPos p) {
            String pre = "d|" + p.getX() + "|" + p.getZ() + "|";
            for (int k = 1; k <= 4; k++) if (set().contains(pre + k)) return k;
            return 0;
        }

        public void addDoor(BlockPos p, int kind) {
            addKey("d|" + p.getX() + "|" + p.getZ() + "|" + kind);
        }
    }
}
