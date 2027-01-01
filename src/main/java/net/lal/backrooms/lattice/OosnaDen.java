package net.lal.backrooms.lattice;

import java.util.Map;

import net.lal.backrooms.collective.plan.Gen;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Where Oosna's lair is (one per world, 2000 or more blocks from the origin: OosnaConfig), where things are in it, and what's put in it once it's there: whatever needs its
 * neighbours (bars, doors, levers), what's in the chests, and him. What it's built of is {@link Lair}; it comes out of the ground with the rest of the Lattice ({@link LatticeGen}).
 */
public final class OosnaDen {
    private OosnaDen() {}

    /** The lair's floor of floors: its roof (80 up) is level with the top of the Lattice's beams. */
    private static final int BOTTOM = Lattice.PERIOD * 2 + 12 - Lair.H;
    /** The chest that holds the Shielded Anomalous Alloy, outside the cage [ANSWER 9 Dec] (from the lair's corner). */
    public static final int[] SPECIAL_CHEST = Lair.SPECIAL_CHEST;

    /** The lair's lowest north-west corner, from the seed. */
    public static int[] origin(long seed) {
        OosnaConfig c = OosnaConfig.get();
        long h = Gen.hash(seed, 31, 53, 5150);
        double ang = (h & 0xffff) / 65536.0 * Math.PI * 2;
        double dist = c.denMinDistance + (((h >> 16) & 0xfff) / 4096.0) * Math.max(0, c.denMaxDistance - c.denMinDistance);
        int cx = (int) Math.round((dist * Math.cos(ang) - Lair.W / 2.0) / Lattice.PERIOD), cz = (int) Math.round((dist * Math.sin(ang) - Lair.W / 2.0) / Lattice.PERIOD);
        return new int[]{cx * Lattice.PERIOD, BOTTOM, cz * Lattice.PERIOD};
    }

    /** The middle of the cage (x, z). */
    public static double[] centre(long seed) {
        int[] o = origin(seed);
        return new double[]{o[0] + Lair.CX + 3.5, o[2] + Lair.CZ + 3.5};
    }

    private static BlockPos spot(long seed, int x, int y, int z) {
        int[] o = origin(seed);
        return new BlockPos(o[0] + x, o[1] + y, o[2] + z);
    }

    /** Where a visitor should stand to look at him: in front of the door. */
    public static BlockPos doorSpot(long seed) { return spot(seed, Lair.CX - 4, Lair.CY, Lair.CZ + 3); }

    /** Where he stands. */
    public static BlockPos oosnaSpot(long seed) { return spot(seed, Lair.CX + 3, Lair.CY, Lair.CZ + 3); }

    /** Where you drop in: on the roof, beside the hole. */
    public static BlockPos entrance(long seed) { return spot(seed, 22, Lair.H, 7); }

    /** A point of the lair, from its corner, in the world. */
    public static Vec3 at(long seed, double x, double y, double z) {
        int[] o = origin(seed);
        return new Vec3(o[0] + x, o[1] + y, o[2] + z);
    }

    /** Blocks he breaks on his way out: bars, doors, levers, the ring round the cage's door and the lid on the shaft [DEFAULT]. */
    public static boolean breakable(BlockState s) {
        return !net.lal.backrooms.facility.Tough.holds(s) && (s.is(Blocks.IRON_BARS) || s.getBlock() instanceof DoorBlock || s.is(LatticeBlocks.GRAY) || s.getBlock() instanceof LeverBlock);
    }

    /** Whether any bar or the door of his cage has been opened, broken or removed [ANSWER 9 Dec: "any iron bar or the door is opened/broken/removed"]. */
    public static boolean cageBroken(ServerLevel L) {
        int[] o = origin(L.getSeed());
        int cx = Math.floorDiv(o[0] + Lair.CX, 16), cz = Math.floorDiv(o[2] + Lair.CZ, 16);
        if (!L.hasChunk(cx, cz) || !Lattice.Data.get(L).has(key(cx, cz))) return false;
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int x = Lair.CX; x < Lair.CX + 7; x++) for (int z = Lair.CZ; z < Lair.CZ + 7; z++) for (int y = Lair.CY; y < Lair.CY + 6; y++) {
            BlockState want = Lair.wanted(x, y, z);
            if (!want.is(Blocks.IRON_BARS) && !(want.getBlock() instanceof DoorBlock)) continue;
            BlockState have = L.getBlockState(p.set(o[0] + x, o[1] + y, o[2] + z));
            if (have.getBlock() != want.getBlock() || have.getBlock() instanceof DoorBlock && have.getValue(DoorBlock.OPEN)) return true;
        }
        return false;
    }

    // ------------------------------------------------------------------ what's put in it

    private static String key(int cx, int cz) { return "lair" + cx + "," + cz; }

    /** Finishes the part of the lair in a chunk that's there, once. */
    static void finish(ServerLevel L, int cx, int cz) {
        int[] o = origin(L.getSeed());
        int x0 = cx * 16 - o[0], z0 = cz * 16 - o[2];
        if (x0 + 15 < -Lair.M || x0 >= Lair.W + Lair.M || z0 + 15 < -Lair.M || z0 >= Lair.W + Lair.M) return;
        Lattice.Data d = Lattice.Data.get(L);
        if (d.has(key(cx, cz))) return;
        for (int i = -1; i <= 1; i++) for (int k = -1; k <= 1; k++) if (!L.hasChunk(cx + i, cz + k)) return;
        d.add(key(cx, cz));
        for (Map.Entry<Integer, BlockState> e : new java.util.TreeMap<>(Lair.late()).entrySet()) {
            int[] at = Lair.place(e.getKey());
            if (at[0] < x0 || at[0] > x0 + 15 || at[2] < z0 || at[2] > z0 + 15) continue;
            BlockPos p = new BlockPos(o[0] + at[0], o[1] + at[1], o[2] + at[2]);
            boolean whole = e.getValue().getBlock() instanceof DoorBlock || e.getValue().getBlock() instanceof net.minecraft.world.level.block.BedBlock;   // (the two halves would take each other away)
            L.setBlock(p, e.getValue(), whole ? 2 | 16 : 3);
            if (L.getBlockEntity(p) instanceof Container) fill(L, p, L.getSeed(), at);
        }
        BlockPos at = oosnaSpot(L.getSeed());
        if (Math.floorDiv(at.getX(), 16) != cx || Math.floorDiv(at.getZ(), 16) != cz || !L.getEntitiesOfClass(OosnaEntity.class, new AABB(at).inflate(16)).isEmpty()) return;
        OosnaEntity e = Oosna.TYPE.create(L, EntitySpawnReason.TRIGGERED);
        e.setPos(at.getX() + .5, at.getY(), at.getZ() + .5);
        e.setYRot(90f);                                                                       // facing the door, west
        e.yBodyRot = e.yHeadRot = 90f;
        L.addFreshEntity(e);
    }

    /** The alloy in the special chest, odds and ends in the rest. */
    private static void fill(ServerLevel L, BlockPos pos, long seed, int[] at) {
        if (!(L.getBlockEntity(pos) instanceof Container box)) return;
        int rx = at[0], rz = at[2];
        boolean special = rx == SPECIAL_CHEST[0] && at[1] == SPECIAL_CHEST[1] && rz == SPECIAL_CHEST[2];
        Item[] junk = {Items.PAPER, Items.BONE, Items.STRING, Items.BOWL, Items.STICK, Items.LEATHER, Items.FLINT, Items.CLAY_BALL, Items.GLASS_BOTTLE, Items.BOOK,
                Items.WHEAT_SEEDS, Items.ROTTEN_FLESH, Items.FEATHER, Items.IRON_NUGGET, Items.BREAD, Items.CHARCOAL, Items.COBWEB, Items.SPIDER_EYE};
        int n = 3 + (int) Math.floorMod(Gen.hash(seed, rx, rz, 5161), 4L);
        for (int i = 0; i < n; i++) {
            int slot = (int) Math.floorMod(Gen.hash(seed, rx + i * 7, rz, 5162), 27L);
            box.setItem(slot, new ItemStack(junk[(int) Math.floorMod(Gen.hash(seed, rx, rz + i * 3, 5163), (long) junk.length)], 1 + (int) Math.floorMod(Gen.hash(seed, rx, i, 5164), 4L)));
        }
        // the Lattice's papers: one or two in every box in the den [ANSWER 9 Dec: papers in the den's chests]
        java.util.List<ItemStack> sheets = new java.util.ArrayList<>();
        int np = 1 + (int) Math.floorMod(Gen.hash(seed, rx, rz, 5170), 2L);
        for (int i = 0; i < np; i++) net.lal.backrooms.rdd.Lore.pick(net.lal.backrooms.rdd.Lore.LATTICE, L.getRandom(), sheets);
        for (int i = 0; i < sheets.size(); i++) box.setItem(21 + i, sheets.get(i));
        if (special) box.setItem(13, new ItemStack(net.lal.backrooms.clock.ClockBlocks.SHIELDED_ALLOY.asItem()));
    }
}
