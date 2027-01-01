package net.lal.backrooms.layers;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import com.mojang.serialization.Codec;

import net.lal.backrooms.BackroomsDims;
import net.lal.backrooms.BackroomsGenerator;
import net.lal.backrooms.BackroomsGenerator.Layout;
import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.Level0Basement;
import net.lal.backrooms.Level0Dimension;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

/**
 * The layers under Level 0 (the Level 0 update), top to bottom: Level 0, the Abandoned Studio ({@link net.lal.backrooms.studio.Studio}), the
 * Basement ({@code backrooms:basement}) and Level 0.11 Water Damage ({@code backrooms:water_damage}). Each is its own dimension, endless, built a
 * section (200 blocks, Level 0's grid) at a time around whoever is in it, and every section is laid out by Level 0's own planner so that
 * neighbours join. The Basement and Water Damage are joined by flights of stairs ({@link Flight}): a flight of steps that descends from a floor
 * to a trigger (a "D" flight), and a flight that climbs from a floor to a trigger (a "U" flight). Walking to the end of a D flight puts you at the
 * foot of a U flight in the layer below, and the other way about. Each half is whole by itself, so a section never has to know what the layer next
 * to it will build.
 *
 * <p>[DEFAULT] (the author said "go ahead" to a plan that proposed this): each layer is its own dimension at the same x,z, not a band of Level 0's.
 */
public final class Layers {
    public static final net.lal.backrooms.LevelLinks.Link SPIRAL = net.lal.backrooms.LevelLinks.way("basement_stairs", "studio", "basement", "Spiral stairs; and up, an iron door that shuts for good", "rare", true);
    public static final net.lal.backrooms.LevelLinks.Link LOWER = net.lal.backrooms.LevelLinks.way("water_stairs", "basement", "water_damage", "Spiral stairs, or through rotten boards", "several in each part of it", true);

    public static final int BASEMENT = net.lal.backrooms.Strata.BASEMENT, WATER = net.lal.backrooms.Strata.WATER;
    /** The headroom of a room (the floor of each layer is {@link net.lal.backrooms.Strata#floorOf}). */
    public static final int H = 4, TILE = BackroomsGenerator.TILE;
    /** The length of a flight's steps. */
    public static final int STEPS = 10;
    /** How many sections are built around a player at once (1 = only the one they stand in, and the next when they near its edge). */
    public static final int EDGE = 40;
    public static volatile boolean paused;

    private Layers() {}

    /** The layers all live in the Level 0 dimension now. */
    public static ServerLevel level(MinecraftServer s) {
        return Level0Dimension.level(s);
    }

    public static boolean isLayer(int layer) {
        return layer == BASEMENT || layer == WATER;
    }

    public static int floorOf(int layer) {
        return net.lal.backrooms.Strata.floorOf(layer);
    }

    public static void clear() {
    }

    // ------------------------------------------------------------------ flights

    /** A flight of steps: (x, z) is the floor cell beside its first step (k = 0), {@code dir} the way along it, {@code down} whether it goes down from the floor. */
    public record Flight(int x, int z, Direction dir, boolean down, int floorY, int steps, boolean toLevel0) {
        String key() {
            return "f|" + x + "|" + z + "|" + dir.ordinal() + "|" + (down ? "D" : "U") + "|" + floorY + "|" + steps + "|" + (toLevel0 ? 1 : 0);
        }

        static Flight parse(String k) {
            String[] q = k.split("\\|");
            return new Flight(Integer.parseInt(q[1]), Integer.parseInt(q[2]), Direction.values()[Integer.parseInt(q[3])], q[4].equals("D"),
                    Integer.parseInt(q[5]), Integer.parseInt(q[6]), q.length > 7 && q[7].equals("1"));
        }

        /** Where you stand when you come out here: the floor cell beside the first step, with the flight behind you. */
        public double[] arrival() {
            Direction side = dir.getClockWise();
            return new double[]{x + 0.5 + side.getStepX() * 0.5, floorY + 1, z + 0.5 + side.getStepZ() * 0.5, dir.getOpposite().toYRot()};
        }

        /** How far along the flight (in blocks) and across it a point is. */
        double along(double px, double pz) {
            return (px - (x + 0.5)) * dir.getStepX() + (pz - (z + 0.5)) * dir.getStepZ();
        }

        double across(double px, double pz) {
            Direction side = dir.getClockWise();
            return (px - (x + 0.5)) * side.getStepX() + (pz - (z + 0.5)) * side.getStepZ();
        }

        boolean triggered(ServerPlayer p) {
            double a = along(p.getX(), p.getZ()), c = across(p.getX(), p.getZ());
            return a >= steps - 0.3 && a <= steps + 1.2 && c >= -0.2 && c <= 1.2 + 0.8;
        }
    }

    /** Builds a flight into the world (see the class comment for the geometry). */
    public static void buildFlight(ServerLevel L, Flight f) {
        int flags = Block.UPDATE_CLIENTS;
        Direction dir = f.dir(), side = dir.getClockWise();
        int F = f.floorY();                       // the floor block's y
        BlockState wall = BackroomsMod.BASEMENT_WALL.defaultBlockState(), air = Blocks.AIR.defaultBlockState(), roof = BackroomsMod.BASEMENT_CEILING.defaultBlockState();
        BlockState step = BackroomsMod.FISHER_MILL_CONCRETE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, f.down() ? dir.getOpposite() : dir);
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        int n = f.steps();
        for (int k = 1; k <= n + 1; k++) {
            for (int q = -1; q <= 2; q++) {
                int x = f.x() + dir.getStepX() * k + side.getStepX() * q, z = f.z() + dir.getStepZ() * k + side.getStepZ() * q;
                boolean inside = q == 0 || q == 1;
                if (f.down()) {
                    int top = F - k + 1;                                     // the step k blocks along (k = 1 is level with the floor)
                    int low = F - n - 1;
                    if (k == n + 1) {                                         // a wall across the end
                        for (int y = low; y <= F + H + 1; y++) L.setBlock(p.set(x, y, z), y >= F - n + 1 && y <= F && inside ? air : wall, flags);
                        continue;
                    }
                    for (int y = low; y < top; y++) L.setBlock(p.set(x, y, z), wall, flags);
                    if (inside) {
                        L.setBlock(p.set(x, top, z), step, flags);
                        for (int y = top + 1; y <= F + H; y++) L.setBlock(p.set(x, y, z), air, flags);
                    } else {
                        for (int y = top; y <= F + H; y++) L.setBlock(p.set(x, y, z), wall, flags);
                    }
                } else {
                    int top = F + k;                                         // the step k blocks along rises to F + k
                    if (k == n + 1) {                                         // a wall across the end, up to the cap
                        for (int y = F + 1; y <= F + n + 4; y++) L.setBlock(p.set(x, y, z), wall, flags);
                        continue;
                    }
                    for (int y = F + 1; y < top; y++) L.setBlock(p.set(x, y, z), wall, flags);
                    if (inside) {
                        L.setBlock(p.set(x, top, z), step, flags);
                        for (int y = top + 1; y <= top + 3; y++) L.setBlock(p.set(x, y, z), air, flags);
                        L.setBlock(p.set(x, top + 4, z), roof, flags);
                        // anything of the room's ceiling above the cap is left alone; the cap itself closes the shaft
                    } else {
                        for (int y = F + 1; y <= top + 4; y++) L.setBlock(p.set(x, y, z), wall, flags);
                    }
                }
            }
        }
        // a bare bulb over the flight, so it can be found in the dark
        int mid = Math.max(2, n / 2);
        int bx = f.x() + dir.getStepX() * mid, bz = f.z() + dir.getStepZ() * mid;
        int by = f.down() ? F - mid + 1 + 3 : F + mid + 3;
        L.setBlock(p.set(bx, by, bz), BackroomsMod.FISHER_MILL_BULB.defaultBlockState(), flags);
    }

    // ------------------------------------------------------------------ what's built

    public static class Data extends SavedData {
        private static final Codec<Data> CODEC = Codec.STRING.listOf().xmap(Data::new, d -> d.entries);
        /** One store per layer: they share one dimension now, so each keeps its own list. */
        public static final SavedDataType<Data> TYPE_BASEMENT = new SavedDataType<>(Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "layer_basement"), Data::new, CODEC, null);
        public static final SavedDataType<Data> TYPE_WATER = new SavedDataType<>(Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "layer_water"), Data::new, CODEC, null);
        final List<String> entries;
        private Set<String> set;
        private List<Flight> flights;

        public Data() {
            this(new ArrayList<>());
        }

        private Data(List<String> e) {
            entries = new ArrayList<>(e);
        }

        public static Data get(ServerLevel L, int layer) {
            return L.getDataStorage().computeIfAbsent(layer == WATER ? TYPE_WATER : TYPE_BASEMENT);
        }

        private Set<String> set() {
            if (set == null) set = new HashSet<>(entries);
            return set;
        }

        public boolean hasTile(int tx, int tz) {
            return set().contains("t|" + tx + "|" + tz);
        }

        void add(String k) {
            if (set().add(k)) {
                entries.add(k);
                if (k.startsWith("f|") && flights != null) flights.add(Flight.parse(k));
                setDirty();
            }
        }

        public List<Flight> flights() {
            if (flights == null) {
                flights = new ArrayList<>();
                for (String e : entries) if (e.startsWith("f|")) flights.add(Flight.parse(e));
            }
            return flights;
        }

        public int tiles() {
            int n = 0;
            for (String e : entries) if (e.startsWith("t|")) n++;
            return n;
        }

        /** The open floor cell recorded for a section: {x, z}, or null. */
        public int[] spot(int tx, int tz) {
            String pre = "o|" + tx + "|" + tz + "|";
            for (String e : entries) if (e.startsWith(pre)) {
                String[] q = e.split("\\|");
                return new int[]{Integer.parseInt(q[3]), Integer.parseInt(q[4])};
            }
            return null;
        }
    }

    // ------------------------------------------------------------------ building

    public static long mix(long seed, int tx, int tz, long salt) {
        long h = seed ^ salt ^ (tx * 0x9E3779B97F4A7C15L) ^ (tz * 0xC2B2AE3D27D4EB4FL);
        h ^= h >>> 33;
        h *= 0xFF51AFD7ED558CCDL;
        h ^= h >>> 33;
        return h;
    }

    /** A section's plan, flattened to a single floor of headroom {@link #H} (3 where it was low), edges as planned so neighbours join. */
    static Layout plan(ServerLevel L, int layer, int tx, int tz, long salt, RandomSource r) { return plan(L.getSeed(), layer, tx, tz, salt, r); }

    /** The rooms and walls of a section of the Basement or of Water Damage, before anything's put in it: the seed alone decides. */
    public static Layout foresee(long seed, int layer, int tx, int tz) {
        boolean b = layer == BASEMENT;
        return plan(seed, layer, tx, tz, b ? 0xBA5E3E00L : 0x5eedba5eL, RandomSource.create(mix(seed, tx, tz, b ? 0xBA5E3EL : 0xA7E5D4L)));
    }

    private static Layout plan(long seed, int layer, int tx, int tz, long salt, RandomSource r) {
        int S = BackroomsGenerator.SIZE;
        Layout P = BackroomsGenerator.plan(r, false, -1, -1, tx * TILE, tz * TILE, seed ^ salt);
        for (int x = 0; x < S; x++)
            for (int z = 0; z < S; z++) {
                P.pit[x][z] = false;
                int a = P.airTop[x][z];
                P.airTop[x][z] = a >= 2 ? Math.min(a, a >= BackroomsGenerator.NORMAL ? H : 3) : 0;
                P.ceil[x][z] = H;
            }
        P.extras.clear();
        P.arches.clear();
        P.origin = new BlockPos(tx * TILE, floorOf(layer), tz * TILE);
        P.tileX = tx;
        P.tileZ = tz;
        return P;
    }

    /** The open cell of a plan nearest its middle. */
    static int[] middle(Layout P) {
        int S = BackroomsGenerator.SIZE, c = S / 2;
        for (int d = 0; d < S; d++)
            for (int dx = -d; dx <= d; dx++)
                for (int dz = -d; dz <= d; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != d) continue;
                    int x = c + dx, z = c + dz;
                    if (x > 2 && z > 2 && x < S - 3 && z < S - 3 && P.airTop[x][z] >= H) return new int[]{x, z};
                }
        return new int[]{c, c};
    }

    /** Finds room for a flight in a plan: an open stretch, away from the others. */
    static Flight findFlight(Layout P, RandomSource r, boolean down, int floorY, List<Flight> others, int ox, int oz, boolean toLevel0) {
        return findFlight(P, r, down, floorY, others, ox, oz, toLevel0, STEPS);
    }

    /** As above, with its own length (a skip stair is long, a fake one short): null if no open stretch is that long. */
    static Flight findFlight(Layout P, RandomSource r, boolean down, int floorY, List<Flight> others, int ox, int oz, boolean toLevel0, int steps) {
        int S = BackroomsGenerator.SIZE;
        for (int t = 0; t < 3000; t++) {
            Direction dir = Direction.Plane.HORIZONTAL.getRandomDirection(r);
            int x0 = 8 + r.nextInt(S - 16), z0 = 8 + r.nextInt(S - 16);
            if (!Level0Basement.stretch(P, x0, z0, dir, -2, steps + 3)) continue;
            boolean near = false;
            for (Flight o : others) if (Math.abs(o.x() - (ox + x0)) + Math.abs(o.z() - (oz + z0)) < 30) near = true;
            if (near) continue;
            return new Flight(ox + x0, oz + z0, dir, down, floorY, steps, toLevel0);
        }
        return null;
    }

    /** Builds a section of a layer if it is not built. */
    public static void ensureTile(ServerLevel L, int layer, int tx, int tz) {
        Data d = Data.get(L, layer);
        if (d.hasTile(tx, tz)) return;
        d.add("t|" + tx + "|" + tz);                                  // first, so a layer that reaches back into this one finds it "built"
        if (layer == WATER) WaterLayer.build(L, d, tx, tz);
        else BasementLayer.build(L, d, tx, tz);
    }

    /** Builds a piece that's there already over again, as it was planned; false if it isn't there. */
    public static boolean again(ServerLevel L, int layer, int tx, int tz) {
        Data d = Data.get(L, layer);
        if (!d.hasTile(tx, tz)) return false;
        if (layer == WATER) WaterLayer.build(L, d, tx, tz); else BasementLayer.build(L, d, tx, tz);
        return true;
    }

    public static void ensureAround(ServerLevel L, int layer, double x, double z, int r) {
        int tx = Math.floorDiv((int) Math.floor(x), TILE), tz = Math.floorDiv((int) Math.floor(z), TILE);
        for (int i = tx - r; i <= tx + r; i++) for (int j = tz - r; j <= tz + r; j++) ensureTile(L, layer, i, j);
    }

    // ------------------------------------------------------------------ in and out

    /**
     * Puts you on the floor of a layer ({@code /backrooms go}): in the open middle of its first section. Nothing about the way there is real: it is a command;
     * the real ways are the stairwells and the chutes.
     */
    public static boolean enter(ServerPlayer p, int layer) {
        ServerLevel L = level(p.level().getServer());
        if (L == null) return false;
        ensureTile(L, layer, 0, 0);
        int[] s = Data.get(L, layer).spot(0, 0);
        int fy = floorOf(layer);
        double[] at = s == null ? new double[]{TILE / 2.0, fy + 1, TILE / 2.0, 0} : new double[]{s[0] + 0.5, fy + 1, s[1] + 0.5, 0};
        p.fallDistance = 0;
        BackroomsDims.send(p, L, at[0], at[1], at[2], (float) at[3]);    // [links: the caller says]
        p.fallDistance = 0;
        return true;
    }

    // ------------------------------------------------------------------ tick

    /** How far from the edge of a layer's band you must be to have the next layer's section built under (or over) you. */
    static final int PREBUILD = 70;

    public static void tick(MinecraftServer server) {
        ServerLevel L = level(server);
        if (L == null || L.players().isEmpty()) return;
        for (ServerPlayer p : new ArrayList<>(L.players())) {
            if (p.isSpectator()) continue;
            int layer = net.lal.backrooms.Strata.at(p.getY());
            if (layer == net.lal.backrooms.Strata.LEVEL0 || layer == net.lal.backrooms.Strata.STUDIO) {
                // above the layers: a stairwell or chute down that is about to arrive in the Basement has it built
                if (!paused && layer == net.lal.backrooms.Strata.STUDIO && p.getY() < net.lal.backrooms.studio.StudioLevels.floor(net.lal.backrooms.studio.StudioLevels.BOTTOM) - 3) buildHere(L, BASEMENT, p, p.tickCount);
                if (!paused && layer == net.lal.backrooms.Strata.LEVEL0 && p.tickCount % 40 == 0) {          // every section round you has its stairwell down, even if it was built earlier
                    int ptx = Math.floorDiv(p.getBlockX(), TILE), ptz = Math.floorDiv(p.getBlockZ(), TILE);
                    for (int ddx = -1; ddx <= 1; ddx++) for (int ddz = -1; ddz <= 1; ddz++) net.lal.backrooms.studio.StudioLinks.ensureStair(L, ptx + ddx, ptz + ddz);
                }
                if (!paused && layer == net.lal.backrooms.Strata.LEVEL0 && p.getY() < net.lal.backrooms.Strata.STUDIO_TOP + PREBUILD && p.getY() > net.lal.backrooms.Strata.STUDIO_TOP - 10 && p.tickCount % 10 == 0)
                    net.lal.backrooms.studio.Studio.ensureAround(L, net.lal.backrooms.studio.StudioLevels.TOP, p.getBlockX(), p.getBlockZ(), 1);       // going down a stairwell or a chute: the Studio is built before you reach it
                continue;
            }
            int tx = Math.floorDiv(p.getBlockX(), TILE), tz = Math.floorDiv(p.getBlockZ(), TILE);
            Data d = Data.get(L, layer);
            if (!paused) {
                buildHere(L, layer, p, p.tickCount);
                if (layer == BASEMENT && p.getY() > net.lal.backrooms.Strata.BASEMENT_TOP - PREBUILD) net.lal.backrooms.studio.Studio.ensureAround(L, net.lal.backrooms.studio.StudioLevels.BOTTOM, p.getBlockX(), p.getBlockZ(), 1);
                if (layer == BASEMENT && p.getY() < net.lal.backrooms.Strata.WATER_TOP + PREBUILD) buildHere(L, WATER, p, p.tickCount);
                if (layer == WATER && p.getY() > net.lal.backrooms.Strata.WATER_TOP - PREBUILD) buildHere(L, BASEMENT, p, p.tickCount);
            }
            if (layer == BASEMENT && p.tickCount % 20 == 0) BasementFigure.tick(L, p, false);
            if (layer == WATER) LayerExtras.tickWater(L, p);
        }
    }

    /** Builds the sections of a layer a player is in or about to reach: the one they stand over, and a neighbour once they are near its edge. */
    static void buildHere(ServerLevel L, int layer, ServerPlayer p, int tick) {
        Data d = Data.get(L, layer);
        int tx = Math.floorDiv(p.getBlockX(), TILE), tz = Math.floorDiv(p.getBlockZ(), TILE);
        for (int i = -1; i <= 1; i++)
            for (int j = -1; j <= 1; j++) {
                int x = tx + i, z = tz + j;
                if (d.hasTile(x, z)) continue;
                int lx = p.getBlockX() - tx * TILE, lz = p.getBlockZ() - tz * TILE;
                boolean near = (i == 0 && j == 0) || (i < 0 ? lx < EDGE : i > 0 ? lx > TILE - EDGE : true) && (j < 0 ? lz < EDGE : j > 0 ? lz > TILE - EDGE : true);
                if (!near) continue;
                // its ground first, in the background; but never leave anyone who is already down there with nothing under them
                if (!net.lal.backrooms.Ahead.ready(L, net.lal.backrooms.Ahead.Area.tile(x, z)) && !(i == 0 && j == 0 && net.lal.backrooms.Strata.at(p.getY()) == layer)) continue;
                ensureTile(L, layer, x, z);
                return;
            }
    }

    /** Where to wake in Level 0 after a long way up. */
    public static BlockPos level0Spot(ServerPlayer p) {
        ServerLevel to = Level0Dimension.level(p.level().getServer());
        return to == null ? p.level().getServer().overworld().getRespawnData().pos() : Level0Dimension.randomSpot(to, p.getRandom(), 25);
    }
}
