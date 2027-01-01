package net.lal.backrooms.facility;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/**
 * "/backrooms audio room" (operators): a hall to hear the doors in by ear, high over wherever you are and only where there's nothing but air: the smallest and the
 * biggest door of each style in one long wall, each with its panel, a passage behind them all, and a mark in the floor every sixteen blocks to stand off at.
 */
public final class ListeningRoom {
    private static final int UP = 30, HIGH = 7, DEEP = 14, BACK = 4;

    private ListeningRoom() {}

    /** The doors, from left to right. */
    public static List<DoorKind> doors() {
        List<DoorKind> l = new ArrayList<>();
        for (DoorKind.Style s : DoorKind.Style.values()) {
            List<DoorKind> of = DoorKind.ALL.stream().filter(k -> k.style() == s).sorted(java.util.Comparator.comparingInt(k -> k.w() * k.h())).toList();
            if (of.isEmpty()) continue;
            l.add(of.getFirst());
            if (of.size() > 1) l.add(of.getLast());
        }
        return l;
    }

    /** Builds it and puts the player in it. Null if that's done; otherwise why it can't be. */
    public static String build(ServerPlayer p) {
        ServerLevel L = p.level();
        List<DoorKind> doors = doors();
        int wide = 3;
        for (DoorKind k : doors) wide += k.w() + 4;
        BlockPos o = p.blockPosition().offset(-4, UP, -BACK - DEEP / 2), far = o.offset(wide, HIGH, DEEP + BACK);
        if (far.getY() + 1 >= L.getMaxY()) return "There isn't room above you for it.";
        for (int x = o.getX() >> 4; x <= far.getX() >> 4; x++) for (int z = o.getZ() >> 4; z <= far.getZ() >> 4; z++) L.getChunk(x, z);
        for (BlockPos q : BlockPos.betweenClosed(o, far)) if (!L.getBlockState(q).isAir()) return "There's something in the way above you (at " + q.toShortString() + ").";
        for (BlockPos q : BlockPos.betweenClosed(o, far)) {
            int x = q.getX() - o.getX(), y = q.getY() - o.getY(), z = q.getZ() - o.getZ();
            boolean edge = x == 0 || x == wide || y == 0 || y == HIGH || z == 0 || z == DEEP + BACK, wall = z == BACK && x > 2;             // (round the left end of the wall is the way behind it)
            if (!edge && !wall) continue;
            Block b = y == 0 ? x % 16 == 0 && z > BACK ? Blocks.GOLD_BLOCK : Blocks.SMOOTH_STONE : y == HIGH && x % 5 == 2 && z % 5 == 2 ? Blocks.SEA_LANTERN : Blocks.STONE_BRICKS;
            L.setBlock(q, b.defaultBlockState(), Block.UPDATE_CLIENTS);
        }
        int x = 5;
        for (DoorKind k : doors) {
            DoorItem.put(L, o.offset(x, 1, BACK), Direction.SOUTH, k, new ItemStack(Facility.door(k)));
            x += k.w() + 4;
        }
        p.teleportTo(L, o.getX() + 6.5, o.getY() + 1, o.getZ() + BACK + 4.5, java.util.Set.of(), 180, 0, false);     // [links: stays in the level]
        return null;
    }
}
