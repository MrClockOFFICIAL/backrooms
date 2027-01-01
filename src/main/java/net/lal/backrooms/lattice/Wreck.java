package net.lal.backrooms.lattice;

import net.lal.backrooms.BackroomsMod;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/**
 * Pieces of other places, lodged where two beams of the Lattice cross: about one every 1,500 blocks [ANSWER 29 Dec]. That's read as one in every square of 1,500 x 1,500 blocks, on one of the
 * four floors people walk ([DEFAULT]). Each is a corner of a room, torn off all round, its floor level with the beams; there's a barrel in it with a little of what that place has.
 */
public final class Wreck {
    private Wreck() {}

    public static final int EVERY = 1500, R = 10, UP = 9;                                     // R: how far it reaches from its middle; UP: how high its ceiling is
    /** The places they're from. */
    public static final String[] FROM = {"Level 0", "the Poolrooms", "the Fisher Mill", "the Parking Lot", "the Office Floors", "the Studio", "Motion", "the Dreamworld"};
    private static final String[][] HAS = {{"almond_water", "crackers", "wall_chalk", "old_medicine"}, {"swim_goggles", "chlorine_tablets", "chlorinated_water", "pool_noodle"}, {"old_bread", "pipe_wrench", "canned_peaches", "rope"},
            {"duct_tape", "battery", "empty_can", "road_flare"}, {"battery", "key_fob", "rubber", "crackers"}, {"battery", "fairy_light_string", "film_splicer", "duct_tape"}, {"picnic_basket", "tin_whistle", "pocket_sunbeam", "almond_milk"},
            {"hollow_feather", "humming_stone", "stillwater_vial", "pocket_sunbeam"}};

    /** One wreck: which square it's in, its middle (x and z; y is the floor you stand on) and where it's from. */
    public record Spot(int i, int k, int x, int y, int z, int kind) {}

    public static Spot in(long seed, int i, int k) {
        long h = LatticePlan.mix(i, k, seed, 700);
        int cells = EVERY / Lattice.PERIOD;
        int cx = Math.floorDiv(i * EVERY, Lattice.PERIOD) + 2 + (int) Math.floorMod(h, cells - 4L), cz = Math.floorDiv(k * EVERY, Lattice.PERIOD) + 2 + (int) Math.floorMod(h >> 12, cells - 4L);
        if (Math.abs(cx) < 3 && Math.abs(cz) < 3) cx += 5;                                       // not where you come in
        int[] den = OosnaDen.origin(seed);
        int x = cx * Lattice.PERIOD + 6, z = cz * Lattice.PERIOD + 6;
        if (x > den[0] - 40 && x < den[0] + Lair.W + 40 && z > den[2] - 40 && z < den[2] + Lair.W + 40) x += 240;
        return new Spot(i, k, x, (1 + (int) Math.floorMod(h >> 24, 4L)) * Lattice.PERIOD + 12, z, (int) Math.floorMod(h >> 32, (long) FROM.length));
    }

    public static Spot nearest(long seed, int x, int z) {
        Spot best = null;
        double bd = 1e18;
        int i = Math.floorDiv(x, EVERY), k = Math.floorDiv(z, EVERY);
        for (int a = i - 1; a <= i + 1; a++) for (int b = k - 1; b <= k + 1; b++) {
            Spot s = in(seed, a, b);
            double d = Math.hypot(s.x - x, s.z - z);
            if (d < bd) { bd = d; best = s; }
        }
        return best;
    }

    private static BlockState b(String id) {
        Block k = BuiltInRegistries.BLOCK.getValue(Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, id));
        return k.defaultBlockState();
    }

    private static BlockState b(String id, Direction d) {
        BlockState s = b(id);
        return s.hasProperty(BlockStateProperties.HORIZONTAL_FACING) ? s.setValue(BlockStateProperties.HORIZONTAL_FACING, d) : s;
    }

    /** What a wreck has at a place (from its middle, y from the floor you stand on), or null for "not the wreck's". */
    public static BlockState state(Spot s, int x, int y, int z) {
        if (Math.abs(x) > R || Math.abs(z) > R || y < -3 || y > UP) return null;
        long h = LatticePlan.mix(s.x + x, y, s.z + z, 701);
        // torn: further from the corner (north-west) it's more and more likely gone, in lumps
        double lump = Math.sin((s.x + x) * .9 + y * .5) + Math.sin((s.z + z) * .8 - y * .7) + Math.floorMod(h, 100L) / 100.0, far = Math.max((x + R) / 20.0, (z + R) / 20.0);
        boolean wallX = x == -R + 1, wallZ = z == -R + 1, wall = (wallX || wallZ) && x > -R && z > -R, floor = y < 0, roof = y == 6;
        boolean kept = floor ? far * 3.4 + lump * .45 < 3.1 + (y + 1) * .45 : roof ? far * 4 + lump * .6 < 2.2 : wall && y < 6 && (wallX ? z : x) / 10.0 * 2.4 + y * .22 + lump * .35 < 2.0;
        BlockState air = Blocks.AIR.defaultBlockState();
        if (!kept) return y >= 0 && x > -R && z > -R ? air : null;
        if (x == -R || z == -R) return null;
        int run = wallX ? z : x;
        Direction in = wallX ? Direction.EAST : Direction.SOUTH;
        if (floor && y < -1) return Blocks.CONCRETE.pick(net.minecraft.world.item.DyeColor.LIGHT_GRAY).defaultBlockState();
        return switch (s.kind) {
            case 0 -> floor ? b("level0_carpet") : roof ? Math.floorMod(x, 4) == 1 && Math.floorMod(z, 4) < 2 ? b("level0_light") : b("level0_ceiling_tile") : b(y == 0 ? "level0_wallpaper_baseboard" : y == 5 ? "level0_wallpaper_crown" : "level0_wallpaper", in);
            case 1 -> floor ? b("pt_tile") : roof ? b("pt_tile_large") : y == 4 && Math.floorMod(run, 5) == 0 ? b("pool_light") : b(Math.floorMod(h, 23L) == 0 ? "pt_tile_cracked" : Math.floorMod(h, 17L) == 0 ? "pt_tile_stained" : "pt_tile");
            case 2 -> floor ? b("mill_floor") : roof ? b("mill_timber") : y >= 1 && y <= 3 && Math.floorMod(run, 5) < 3 && run < 6 ? b("mill_pane", in) : b(y < 1 ? "mill_grey" : "mill_white");
            case 3 -> floor ? b("l1_concrete") : roof ? b(Math.floorMod(z, 6) == 0 ? "l1_beam" : "l1_ceiling") : b(Math.floorMod(h, 19L) == 0 ? "l1_wall_cracked" : "l1_wall");
            case 4 -> floor ? b(Math.floorMod(h, 13L) == 0 ? "office_carpet_blue_dirty" : "office_carpet_blue") : roof ? Math.floorMod(x, 4) == 1 && Math.floorMod(z, 4) == 1 ? b("office_troffer") : b(Math.floorMod(h, 11L) == 0 ? "office_ceiling_stained" : "office_ceiling")
                    : b(y == 0 ? "office_wall_white_base" : Math.floorMod(h, 17L) == 0 ? "office_wall_white_peeling" : "office_wall_white", in);
            case 5 -> floor ? b("studio_floor") : roof ? Math.floorMod(x, 5) == 1 && Math.floorMod(z, 3) == 1 ? b("studio_light") : b("studio_ceiling") : b(y == 0 ? "studio_wall_base" : "studio_wall", in);
            case 6 -> floor ? b("motion_floor") : roof ? b("motion_ceiling") : wallZ && x >= 2 && x <= 3 && (y == 1 || y == 2) ? b("motion_glass") : b("motion_paper_rose");
            default -> floor ? b("dream_oak_floor") : roof ? b("dream_plaster") : y >= 1 && y <= 3 && run >= -4 && run <= -2 ? b("dream_window_black") : b("dream_plaster_blue");
        };
    }

    /** What stands in it (one thing or another, and the barrel). */
    private static void furnish(ServerLevel L, Spot s) {
        String[] thing = {"level0_chair", "pr_deck_chair", "mill_litter", "l1_debris", "of_chair_down", "studio_chair_fallen", "home_dining_chair", "home_bentwood_chair"};
        set(L, s, -5, -4, b(thing[s.kind], Direction.EAST));
        if (s.kind == 3) for (int y = 0; y < 6; y++) set(L, s, -3, -3, y, b("l1_pillar_painted"));
        BlockPos p = set(L, s, -7, -7, Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING, Direction.UP));
        if (!(L.getBlockEntity(p) instanceof Container box)) return;
        long h = LatticePlan.mix(s.i, s.k, s.kind, 702);
        String[] has = HAS[s.kind];
        for (int i = 0; i < 3; i++) {
            var item = BuiltInRegistries.ITEM.getValue(Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, has[(int) Math.floorMod((h >> i * 5) + i, (long) has.length)]));
            ItemStack st = new ItemStack(item);
            st.setCount(Math.min(st.getMaxStackSize(), 1 + (int) Math.floorMod(h >> 20 + i * 3, 3L)));
            box.setItem((int) Math.floorMod(h >> 30 + i * 4, 9L) + i * 9, st);
        }
    }

    private static BlockPos set(ServerLevel L, Spot s, int x, int z, BlockState b) { return set(L, s, x, z, 0, b); }

    private static BlockPos set(ServerLevel L, Spot s, int x, int z, int y, BlockState b) {
        BlockPos p = new BlockPos(s.x + x, s.y + y, s.z + z);
        L.setBlock(p, b, 3);
        return p;
    }

    /** Puts what's in it in it, once, when it's there. */
    static void finish(ServerLevel L, Spot s) {
        Lattice.Data d = Lattice.Data.get(L);
        String key = "wreck" + s.i + "," + s.k;
        if (d.has(key)) return;
        for (int a = -1; a <= 1; a++) for (int c = -1; c <= 1; c++) if (!L.hasChunk(Math.floorDiv(s.x + a * 12, 16), Math.floorDiv(s.z + c * 12, 16))) return;
        d.add(key);
        furnish(L, s);
    }
}
