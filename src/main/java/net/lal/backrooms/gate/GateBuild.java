package net.lal.backrooms.gate;

import net.lal.backrooms.gate.GateBlocks.Kind;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** A whole machine put up at once (the creative blocks and the tests), and what a ring needs. */
public final class GateBuild {
    private GateBuild() {}

    /** How many of each piece a machine takes, in {@link Kind}'s order (conduit: what this layout uses). */
    public static int[] count() {
        int[] n = new int[Kind.values().length];
        for (int i = 0; i < 9; i++) for (int j = 0; j < 9; j++) if (GateRingShape.ring(i, j)) n[GateFrame.want(i, j).ordinal()]++;
        n[Kind.LAMP.ordinal()] = n[Kind.PUMP.ordinal()] = n[Kind.GENERATOR.ordinal()] = n[Kind.COMPUTER.ordinal()] = 1;
        n[Kind.CONDUIT.ordinal()] = wires(BlockPos.ZERO).size();
        n[Kind.TOWER.ordinal()] = 2;
        n[Kind.FRAME.ordinal()] = GateFrame.columns(BlockPos.ZERO, Direction.Axis.X).size();
        n[Kind.FOOT.ordinal()] = GateFrame.feet(BlockPos.ZERO, Direction.Axis.X).size();
        n[Kind.RAMP.ordinal()] = 12;
        return n;
    }

    /** The ring's bottom left corner at {@code o}, running east; the computer and the tanks south of it, to one side. Returns the computer. */
    public static BlockPos build(ServerLevel l, BlockPos o, int t, boolean full) {
        for (int i = 0; i < 9; i++) for (int j = 0; j < 9; j++) {
            BlockPos p = GateRingShape.at(o, Direction.Axis.X, i, j);
            if (GateRingShape.ring(i, j)) l.setBlock(p, GateBlocks.of(GateFrame.want(i, j), t).defaultBlockState(), 3);
            else if (GateRingShape.opening(i, j)) l.removeBlock(p, false);
        }
        // scaffolding each side, bolted down before and behind; a ramp up to the opening from either side of it
        for (BlockPos p : GateFrame.columns(o, Direction.Axis.X)) l.setBlock(p, GateBlocks.of(Kind.FRAME, t).defaultBlockState(), 3);
        for (BlockPos p : GateFrame.feet(o, Direction.Axis.X)) set(l, p, GateBlocks.of(Kind.FOOT, t).defaultBlockState().setValue(GateBlocks.FACING, p.getZ() > o.getZ() ? Direction.NORTH : Direction.SOUTH));
        for (int e = -1; e <= 1; e += 2) for (int d = 2; d >= 1; d--) for (int i = 3; i <= 5; i++) set(l, o.offset(i, 0, e * d), GateBlocks.of(Kind.RAMP, t).defaultBlockState().setValue(GateBlocks.FACING, e > 0 ? Direction.NORTH : Direction.SOUTH));
        // cable along the floor from the ring's feet to a coil tower each side; the generator, the pump, the light and the computer along the right-hand run
        BlockState wire = GateBlocks.of(Kind.CONDUIT, t).defaultBlockState();
        for (BlockPos p : wires(o)) set(l, p, wire);
        for (int i : new int[]{-5, 13}) { l.setBlock(o.offset(i, 0, 0), GateBlocks.of(Kind.TOWER, t).defaultBlockState(), 3 | Block.UPDATE_KNOWN_SHAPE); GateBlocks.Tower.stand(l, o.offset(i, 0, 0), GateBlocks.of(Kind.TOWER, t).defaultBlockState()); }
        BlockPos g = o.offset(7, 0, 3), w = o.offset(10, 0, 3), c = o.offset(9, 0, 5);
        set(l, g, GateBlocks.of(Kind.GENERATOR, t).defaultBlockState().setValue(GateBlocks.FACING, Direction.SOUTH));
        set(l, w, GateBlocks.of(Kind.PUMP, t).defaultBlockState().setValue(GateBlocks.FACING, Direction.SOUTH));
        GateBlocks.Tank.grow(l, g);
        GateBlocks.Tank.grow(l, w);
        set(l, o.offset(12, 0, 3), GateBlocks.of(Kind.LAMP, t).defaultBlockState());
        set(l, c, GateBlocks.of(Kind.COMPUTER, t).defaultBlockState().setValue(GateBlocks.FACING, Direction.SOUTH));
        for (BlockPos p : wires(o)) set(l, p, l.getBlockState(p));                                       // (plugs, now there's something to plug into)
        if (full) for (BlockPos p : new BlockPos[]{g, w}) if (l.getBlockEntity(p) instanceof GateBlocks.TankEntity k) k.fill(k.capacity());
        return c;
    }

    static java.util.List<BlockPos> wires(BlockPos o) {
        java.util.List<BlockPos> out = new java.util.ArrayList<>();
        for (int k = 2; k <= 4; k++) { out.add(o.offset(6, 0, k)); out.add(o.offset(2, 0, k)); }
        for (int i = 7; i <= 13; i++) { out.add(o.offset(i, 0, 4)); out.add(o.offset(8 - i, 0, 4)); }
        for (int k = 3; k >= 1; k--) { out.add(o.offset(13, 0, k)); out.add(o.offset(-5, 0, k)); }
        return out;
    }

    private static void set(ServerLevel l, BlockPos p, BlockState s) { l.setBlock(p, Block.updateFromNeighbourShapes(s, l, p), 3); }
}
