package net.lal.backrooms.clock;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** The town's tall doors: opening, shutting and locking them, both leaves of a pair together. */
public final class TownDoors {
    private TownDoors() {}

    public static BlockPos foot(BlockPos p, BlockState s) { return p.below(s.getValue(TownBlocks.Door.THIRD)); }

    /** The other leaf of a pair, or null. */
    public static BlockPos twin(ServerLevel L, BlockPos foot, BlockState s) {
        Direction f = s.getValue(TownBlocks.Door.FACING);
        for (Direction d : new Direction[]{f.getClockWise(), f.getCounterClockWise()}) {
            BlockState t = L.getBlockState(foot.relative(d));
            if (t.getBlock() instanceof TownBlocks.Door && t.getValue(TownBlocks.Door.FACING) == f && t.getValue(TownBlocks.Door.HINGE) != s.getValue(TownBlocks.Door.HINGE)) return foot.relative(d);
        }
        return null;
    }

    /** Sets a door's (and its twin's) state; true if anything changed. */
    public static boolean set(ServerLevel L, BlockPos at, Boolean open, Boolean locked) {
        BlockState s = L.getBlockState(at);
        if (!(s.getBlock() instanceof TownBlocks.Door)) return false;
        BlockPos foot = foot(at, s), twin = twin(L, foot, L.getBlockState(foot).getBlock() instanceof TownBlocks.Door ? L.getBlockState(foot) : s);
        boolean did = leaf(L, foot, open, locked);
        if (twin != null) did |= leaf(L, twin, open, locked);
        return did;
    }

    private static boolean leaf(ServerLevel L, BlockPos foot, Boolean open, Boolean locked) {
        boolean did = false;
        for (int k = 0; k < 3; k++) {
            BlockState s = L.getBlockState(foot.above(k));
            if (!(s.getBlock() instanceof TownBlocks.Door)) continue;
            BlockState n = s;
            if (open != null) n = n.setValue(TownBlocks.Door.OPEN, open);
            if (locked != null) n = n.setValue(TownBlocks.Door.LOCKED, locked);
            if (n != s) { L.setBlock(foot.above(k), n, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE); did = true; }
        }
        return did;
    }

    public static void swing(ServerLevel L, BlockPos at, boolean open) {
        if (set(L, at, open, null)) L.playSound(null, at, open ? SoundEvents.WOODEN_DOOR_OPEN : SoundEvents.WOODEN_DOOR_CLOSE, SoundSource.BLOCKS, .7f, .95f + L.getRandom().nextFloat() * .1f);
    }

    static void use(ServerLevel L, BlockPos at, BlockState s, ServerPlayer p) {
        boolean open = s.getValue(TownBlocks.Door.OPEN);
        if (!open && s.getValue(TownBlocks.Door.LOCKED) && !mayOpen(L, foot(at, s), p)) {
            L.playSound(null, at, SoundEvents.CHEST_LOCKED, SoundSource.BLOCKS, .8f, .9f);
            return;
        }
        swing(L, at, !open);
    }

    /** From the inside a locked door always opens; from outside only with a key to it. */
    static boolean mayOpen(ServerLevel L, BlockPos foot, ServerPlayer p) {
        Direction f = L.getBlockState(foot).getValue(TownBlocks.Door.FACING);
        double in = (p.getX() - foot.getX() - .5) * f.getStepX() + (p.getZ() - foot.getZ() - .5) * f.getStepZ();
        return in > 0 || TownTalk.key(L, foot, p);
    }
}
