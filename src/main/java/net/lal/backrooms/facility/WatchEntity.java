package net.lal.backrooms.facility;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/** Where a camera points. Everyone works its panning out from the clock, so nothing's sent while it turns. */
public class WatchEntity extends BlockEntity implements Links {
    /** How far to either side it pans, in degrees. */
    public static final double SWEEP = 42;
    private float yaw = Float.NaN, pitch = 20;
    private boolean pans = true;
    private double speed = -1;

    public WatchEntity(BlockPos p, BlockState s) { super(Facility.WATCH_TYPE, p, s); }

    private Direction facing() { return getBlockState().getValue(BlockStateProperties.FACING); }
    public boolean pans() { return pans; }

    /** Its joint, and its lens at the end of it. */
    public Vec3 joint() {
        Vec3 c = Vec3.atCenterOf(worldPosition);
        Direction f = facing();
        return f == Direction.DOWN ? c.add(0, .06, 0) : c.add(-f.getStepX() * .06, .06, -f.getStepZ() * .06);
    }

    public Vec3 eye(double time) { float[] a = aim(time); return joint().add(Vec3.directionFromRotation(a[1], a[0]).scale(.36)); }

    /** {yaw, pitch} at a time. It waits a moment at each end. */
    public float[] aim(double time) {
        float y = Float.isNaN(yaw) ? facing().getAxis() == Direction.Axis.Y ? 0 : facing().toYRot() : yaw;
        double v = speed >= 0 ? speed : FacilityConfig.get().cameraPan;
        if (pans && v > 0) {
            double half = SWEEP * 2 / v * 20, rest = 50, round = (half + rest) * 2, t = (time + (worldPosition.asLong() & 1023)) % round;
            double k = t < half ? t / half : t < half + rest ? 1 : t < half * 2 + rest ? 1 - (t - half - rest) / half : 0;
            y += (float) ((k * k * (3 - 2 * k) * 2 - 1) * SWEEP);
        }
        return new float[]{y, pitch};
    }

    void point(float y, float p) {
        yaw = Mth.wrapDegrees(y);
        if (facing().getAxis() != Direction.Axis.Y) yaw = facing().toYRot() + Math.clamp(Mth.wrapDegrees(y - facing().toYRot()), -80, 80);     // (not into its own wall)
        pitch = Math.clamp(p, -25, 80);
        tell();
    }

    public void used(Player by) {
        if (by.isShiftKeyDown()) { pans = false; point(by.getYRot(), by.getXRot()); }
        else if (pans) { float[] a = aim(level.getGameTime()); pans = false; point(a[0], a[1]); }
        else { pans = true; yaw = Float.isNaN(yaw) ? yaw : facing().getAxis() == Direction.Axis.Y ? yaw : facing().toYRot(); tell(); }
        Facility.sound(level, joint(), "camera_servo", 1);
        by.sendOverlayMessage(Component.translatable("door.backrooms.camera_" + (pans ? "pans" : "fixed")));
    }

    @Override public String link(BlockEntity o, Player by) { return null; }                                                            // (a monitor does it)

    private void tell() { setChanged(); if (level != null && !level.isClientSide()) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 2); }

    @Override
    protected void saveAdditional(ValueOutput o) {
        super.saveAdditional(o);
        if (!Float.isNaN(yaw)) o.putFloat("yaw", yaw);
        o.putFloat("pitch", pitch);
        o.putBoolean("pans", pans);
    }

    @Override
    protected void loadAdditional(ValueInput i) {
        super.loadAdditional(i);
        yaw = i.getFloatOr("yaw", Float.NaN);
        pitch = i.getFloatOr("pitch", 20);
        pans = i.getBooleanOr("pans", true);
        speed = i.getDoubleOr("speed", -1);
    }

    @Override public Packet<ClientGamePacketListener> getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }
    @Override public CompoundTag getUpdateTag(HolderLookup.Provider r) { CompoundTag t = saveCustomOnly(r); t.putDouble("speed", FacilityConfig.get().cameraPan); return t; }
}
