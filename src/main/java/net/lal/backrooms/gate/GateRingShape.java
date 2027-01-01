package net.lal.backrooms.gate;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

/** The ring's shape on its 9 by 9 square: which cells are ring, which are the opening, and where the magnets and the core go. */
public final class GateRingShape {
    private GateRingShape() {}

    /** Cells this far from the middle are ring, nearer are the opening, further are nothing to do with it. */
    public static final double INNER = 3.3, OUTER = 4.7;
    /** Column and row, from the bottom left. */
    public static final int[][] COILS = {{1, 1}, {7, 1}, {1, 7}, {7, 7}};
    public static final int[] CORE = {4, 8};

    public static boolean opening(int i, int j) { return Math.hypot(i - 4, j - 4) < INNER; }

    public static boolean ring(int i, int j) {
        double d = Math.hypot(i - 4, j - 4);
        return d >= INNER && d < OUTER;
    }

    public static BlockPos at(BlockPos origin, Direction.Axis axis, int i, int j) { return axis == Direction.Axis.X ? origin.offset(i, j, 0) : origin.offset(0, j, i); }

    public static List<BlockPos> openingCells(BlockPos origin, Direction.Axis axis) {
        List<BlockPos> out = new ArrayList<>();
        for (int i = 0; i < 9; i++) for (int j = 0; j < 9; j++) if (opening(i, j)) out.add(at(origin, axis, i, j));
        return out;
    }
}
