package net.lal.backrooms.facility;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** A roller shutter's mind: how wide and high it is, and (as any opener's) how far up. */
public class ShutterEntity extends Opener {
    private int w = 1, h = 1;

    public ShutterEntity(BlockPos p, BlockState s) { super(Facility.SHUTTER_TYPE, p, s); m.at = 1; m.want = true; m.bolts = 1; }

    public int w() { return w; }
    public int h() { return h; }
    void begin(int w, int h) { this.w = w; this.h = h; tell(); }

    @Override public Direction facing() { return getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING); }
    @Override public int ticks() { return (int) Math.max(12, h * 20 / Math.max(.1, FacilityConfig.get().shutterSpeed)); }
    @Override protected int unlock() { return 4; }

    @Override
    public Vec3 middle() {
        Direction r = DoorBlock.right(facing());
        double o = (w - 1) / 2.0;
        return new Vec3(worldPosition.getX() + .5 + r.getStepX() * o, worldPosition.getY() - h / 2.0, worldPosition.getZ() + .5 + r.getStepZ() * o);
    }

    @Override
    public List<BlockPos> cells() {
        List<BlockPos> l = new ArrayList<>();
        for (int v = 0; v <= h; v++) for (int u = 0; u < w; u++) l.add(ShutterBlock.cell(worldPosition, facing(), u, v));
        return l;
    }

    @Override
    public List<AABB> leaves(double at) {
        if (at >= 1) return List.of();
        double[] a = DoorBlock.turn(0, 7 / 16.0, facing()), b = DoorBlock.turn(w, 9 / 16.0, facing());
        return List.of(new AABB(a[0], -h + at * h, a[1], b[0], 0, b[1]).move(worldPosition));
    }

    @Override
    protected void did(DoorMotion.Did did) {
        if (!(level instanceof ServerLevel)) return;
        if (did == DoorMotion.Did.STOP_OPEN || did == DoorMotion.Did.SLAM) for (BlockPos p : cells()) {
            BlockState s = level.getBlockState(p);
            if (s.getBlock() instanceof ShutterBlock) level.setBlock(p, s.setValue(BlockStateProperties.OPEN, did == DoorMotion.Did.STOP_OPEN), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        }
        if (did == DoorMotion.Did.CRACK || did == DoorMotion.Did.SLIDE || did == DoorMotion.Did.LOCKED) return;
        Facility.sound(level, middle(), did == DoorMotion.Did.SLAM ? "shutter_bottom" : did == DoorMotion.Did.STOP_OPEN ? "shutter_top" : "shutter_chain", 1);
    }

    @Override protected void saveAdditional(ValueOutput o) { super.saveAdditional(o); o.putInt("w", w); o.putInt("h", h); }
    @Override protected void loadAdditional(ValueInput i) { super.loadAdditional(i); w = i.getIntOr("w", 1); h = i.getIntOr("h", 1); }

    @Override
    public String loop() { return "shutter_roll"; }
}
