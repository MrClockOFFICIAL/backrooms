package net.lal.backrooms.facility;

import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** A hatch's mind. By hand its wheel only turns while it's held: let go and it spins back. */
public class HatchEntity extends Opener {
    /** Ticks the hand on the wheel still counts for; -1 when nobody's turning it by hand. */
    private int hand = -1;
    private long last;

    public HatchEntity(BlockPos p, BlockState s) { super(Facility.HATCH_TYPE, p, s); }

    @Override public Vec3 middle() { return Vec3.atCenterOf(worldPosition); }
    @Override public List<BlockPos> cells() { return List.of(worldPosition); }
    @Override public int ticks() { return 44; }
    @Override protected int unlock() { return 26; }
    @Override public Direction facing() { return null; }
    @Override public List<AABB> leaves(double at) { return at > .5 ? List.of() : List.of(getBlockState().getValue(BlockStateProperties.HALF) == net.minecraft.world.level.block.state.properties.Half.TOP ? new AABB(.15, .72, .15, .85, .95, .85).move(worldPosition) : new AABB(.15, .05, .15, .85, .28, .85).move(worldPosition)); }

    public void used(Player by) {
        long now = level.getGameTime();
        boolean held = now - last <= 6;
        last = now;
        if (m.want && m.bolts < 1 && hand >= 0) { hand = 7; return; }                                                // still at it
        if (held && m.moving()) return;
        if (held && hand == -2) return;                                                                             // (it's just come open under their hand: they've to let go before it's shut)
        boolean was = m.want;
        from(front(by.getEyePosition()), by, By.HAND);
        hand = m.want && !was ? 7 : -1;
        if (!was && m.want) setChanged();
    }

    @Override
    protected void step(ServerLevel L) {
        super.step(L);
        if (hand >= 0 && m.want && m.bolts < 1 && --hand < 0) { m.want = false; hand = -1; tell(); }
        if (hand >= 0 && m.bolts >= 1) hand = -2;
        if (m.bolts > 0 && m.bolts < 1 && L.getGameTime() % 4 == 0) Facility.sound(L, middle(), "hatch_ratchet", 1);
    }

    @Override
    protected void did(DoorMotion.Did did) {
        if (!(level instanceof ServerLevel)) return;
        if (did == DoorMotion.Did.CRACK || did == DoorMotion.Did.SLAM) level.setBlock(worldPosition, getBlockState().setValue(BlockStateProperties.OPEN, did == DoorMotion.Did.CRACK), Block.UPDATE_ALL);
        if (did == DoorMotion.Did.CRACK) Facility.sound(level, middle(), "hatch_open", 1);
        if (did == DoorMotion.Did.SLAM) Facility.sound(level, middle(), "hatch_clang", 1);
    }
}
