package net.lal.backrooms.layers;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import net.lal.backrooms.BackroomsGenerator;
import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.Landmarks;
import net.lal.backrooms.Strata;
import net.lal.backrooms.level0.WaterBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/**
 * The places of the Basement and Water Damage, for {@code /backrooms locate basement|water_damage}. The Basement's kinds of ground and all the
 * stairwells are worked out from the seed; the rest is looked for in what is built, nearest section first (and up to three more sections are built to find one).
 */
public final class LayerPlaces {
    private LayerPlaces() {}

    private static final List<String> KINDS = List.of("plain_concrete", "panelled_rooms", "vaults", "unfinished_rooms");
    public static final List<String> BASEMENT = List.of("plain_concrete", "panelled_rooms", "vaults", "unfinished_rooms", "workshop", "storage_closet", "stairs_up", "stairs_down", "rotten_patch", "iron_door", "stairs_to_nowhere");
    public static final List<String> WATER = List.of("damp_edge", "peeling_rooms", "mouldy_rooms", "concrete_core", "sump", "sodden_bedroom", "stairs_up");

    /** What the ground of the Basement is at a place, for {@code /backrooms where}. */
    public static String basement(ServerLevel L, BlockPos p) {
        return switch (BasementLayer.kind(L.getSeed(), p.getX(), p.getZ())) { case 1 -> "the panelled rooms"; case 2 -> "the Vaults"; case 3 -> "the unfinished rooms"; default -> "plain concrete"; };
    }

    public static List<int[]> stairs(long seed, int layer, int i, int j) {
        List<int[]> out = new ArrayList<>();
        if (layer == Layers.BASEMENT) { int[] c = Shaft.cellCenter(seed, i, j, Shaft.SALT_SB); out.add(new int[]{c[0], c[1], 1}); }
        for (int n = 0; n < 2; n++) { int[] c = Shaft.position(seed, i, j, Shaft.SALT_BW + n); out.add(new int[]{c[0], c[1], layer == Layers.WATER ? 1 : -1}); }
        return out;
    }

    public static List<BlockPos> find(ServerLevel L, int layer, String thing, BlockPos from) {
        List<BlockPos> out = new ArrayList<>();
        int y = Layers.floorOf(layer) + 1, tx = Math.floorDiv(from.getX(), Layers.TILE), tz = Math.floorDiv(from.getZ(), Layers.TILE);
        int k = layer == Layers.BASEMENT ? KINDS.indexOf(thing) : -1;
        if (k >= 0) {
            int di = Math.floorDiv(from.getX(), 24), dj = Math.floorDiv(from.getZ(), 24);
            for (int q = 0; q <= 60 && out.isEmpty(); q++) for (int i = di - q; i <= di + q; i++) for (int j = dj - q; j <= dj + q; j++)
                if (Math.max(Math.abs(i - di), Math.abs(j - dj)) == q && BasementLayer.kind(L.getSeed(), i * 24, j * 24) == k) out.add(new BlockPos(i * 24 + 12, y, j * 24 + 12));
        } else if (thing.equals("stairs_up") || thing.equals("stairs_down")) {
            for (int i = tx - 1; i <= tx + 1; i++) for (int j = tz - 1; j <= tz + 1; j++) {
                if (layer == Layers.BASEMENT && thing.equals("stairs_up")) {                                 // to the Studio: its foot
                    int[] c = Shaft.cellCenter(L.getSeed(), i, j, Shaft.SALT_SB);
                    out.add(Shaft.footDoor(c[0], c[1], y - 1).west(2));
                } else for (int n = 0; n < 2; n++) {                                                         // the two between the Basement and Water Damage: the head, or the foot
                    int[] c = Shaft.position(L.getSeed(), i, j, Shaft.SALT_BW + n);
                    out.add(layer == Layers.WATER ? Shaft.footDoor(c[0], c[1], y - 1).west(2) : Shaft.headDoor(c[0], c[1], Strata.WATER_FLOOR, y - 1).relative(Shaft.topOut(Strata.WATER_FLOOR, y - 1), 2));
                }
            }
        } else if (thing.equals("rotten_patch") || thing.equals("stairs_to_nowhere")) {
            String mark = thing.equals("rotten_patch") ? "l0:rotten_patch" : "l0:stairs_to_nowhere";
            for (int more = 0; more <= 3 && out.isEmpty(); more++) {
                for (Landmarks.At a : Landmarks.get(L.getServer()).all(mark)) out.add(thing.equals("rotten_patch") ? a.pos().east(3) : a.pos());      // (beside it: standing on it is a fall)
                if (out.isEmpty()) buildNext(L, layer, tx, tz);
            }
        } else {
            int dy = thing.equals("mouldy_rooms") ? 2 : 1;
            List<Block> of = switch (thing) {
                case "workshop" -> List.of(Blocks.ANVIL);
                case "storage_closet" -> List.of(Blocks.BARREL);
                case "iron_door" -> List.of(BackroomsMod.BASEMENT_IRON_DOOR);
                case "damp_edge" -> List.of(WaterBlocks.DAMP_LOW);
                case "peeling_rooms" -> List.of(WaterBlocks.PEELING);
                case "mouldy_rooms" -> List.of(WaterBlocks.MOULD_PLASTER, WaterBlocks.MOULD_DOTS);
                case "concrete_core" -> List.of(WaterBlocks.CONCRETE_STAINED);
                case "sump" -> List.of(Blocks.WATER);
                case "sodden_bedroom" -> List.of(Blocks.STRAW_BED);
                default -> List.of();
            };
            if (of.isEmpty()) return out;
            java.util.Set<Long> seen = new java.util.HashSet<>();
            for (int more = 0; more <= 3 && out.isEmpty(); more++) {
                for (int q = 0; q <= 1 && out.isEmpty(); q++) for (int i = tx - q; i <= tx + q; i++) for (int j = tz - q; j <= tz + q; j++)
                    if (Math.max(Math.abs(i - tx), Math.abs(j - tz)) == q && Layers.Data.get(L, layer).hasTile(i, j) && seen.add((long) i << 32 ^ j & 0xFFFFFFFFL)) look(L, i, j, y - 1 + dy, of, from, out);
                if (out.isEmpty()) buildNext(L, layer, tx, tz);
            }
        }
        out.sort(Comparator.comparingDouble(p -> p.distSqr(from)));
        return out;
    }

    /** The nearest section not built yet, built. */
    private static void buildNext(ServerLevel L, int layer, int tx, int tz) {
        for (int q = 0; q < 12; q++) for (int i = tx - q; i <= tx + q; i++) for (int j = tz - q; j <= tz + q; j++)
            if (Math.max(Math.abs(i - tx), Math.abs(j - tz)) == q && !Layers.Data.get(L, layer).hasTile(i, j)) { Layers.ensureTile(L, layer, i, j); return; }
    }

    /** The one nearest {@code from} in a section. */
    private static void look(ServerLevel L, int tx, int tz, int y, List<Block> of, BlockPos from, List<BlockPos> out) {
        int S = BackroomsGenerator.SIZE;
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        BlockPos best = null;
        for (int x = 0; x < S; x++) for (int z = 0; z < S; z++) {
            p.set(tx * Layers.TILE + x, y, tz * Layers.TILE + z);
            if (best != null && p.distSqr(from) >= best.distSqr(from)) continue;
            if (of.contains(L.getBlockState(p).getBlock())) best = p.immutable();
        }
        if (best != null) out.add(best.atY(y));
    }
}
