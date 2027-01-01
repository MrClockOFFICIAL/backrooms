package net.lal.backrooms.facility;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** What keeps an emergency light on: a signal, its battery, or a lockdown. */
public class LampEntity extends BlockEntity implements Links, LockdownEntity.Alarmed {
    private boolean alarm;
    /** Its battery, from here; null if it hasn't one. */
    private BlockPos battery;

    public LampEntity(BlockPos p, BlockState s) { super(Facility.LAMP_TYPE, p, s); }

    public LampBlock.Kind kind() { return ((LampBlock) getBlockState().getBlock()).kind; }
    public boolean lit() { return getBlockState().getValue(LampBlock.LIT); }

    public BatteryEntity battery() {
        if (battery == null || level == null) return null;
        BlockPos p = worldPosition.offset(battery);
        return level.isLoaded(p) && level.getBlockEntity(p) instanceof BatteryEntity b ? b : null;
    }

    /** Just put up: the nearest battery within eight blocks takes it on. */
    void up() {
        BlockPos best = null;
        for (BlockPos q : BlockPos.betweenClosed(worldPosition.offset(-8, -8, -8), worldPosition.offset(8, 8, 8)))
            if (level.getBlockState(q).is(Facility.BATTERY_BLOCK) && (best == null || q.distSqr(worldPosition) < best.distSqr(worldPosition))) best = q.immutable();
        if (best != null && level.getBlockEntity(best) instanceof BatteryEntity b) b.take(this, true);
        look();
    }

    void of(BatteryEntity b) { battery = b == null ? null : b.getBlockPos().subtract(worldPosition); setChanged(); look(); }

    @Override
    public String link(BlockEntity o, Player by) { return null; }                                                 // (a battery and a lockdown control do it from their end)

    @Override
    public void alarm(boolean on) {
        if (alarm == on) return;
        alarm = on;
        setChanged();
        look();
    }

    /** Whether it should be on; and puts it so. */
    void look() {
        if (!(level instanceof ServerLevel L)) return;
        boolean on = alarm || L.hasNeighborSignal(worldPosition) || battery() instanceof BatteryEntity b && b.live();
        BlockState s = getBlockState();
        if (s.getValue(LampBlock.LIT) != on) L.setBlock(worldPosition, s.setValue(LampBlock.LIT, on), Block.UPDATE_CLIENTS);
    }

    @Override
    protected void saveAdditional(ValueOutput o) {
        super.saveAdditional(o);
        o.putBoolean("alarm", alarm);
        if (battery != null) o.store("battery", BlockPos.CODEC, battery);
    }

    @Override
    protected void loadAdditional(ValueInput i) {
        super.loadAdditional(i);
        alarm = i.getBooleanOr("alarm", false);
        battery = i.read("battery", BlockPos.CODEC).orElse(null);
    }

    @Override
    public void preRemoveSideEffects(BlockPos p, BlockState s) {
        super.preRemoveSideEffects(p, s);
        if (battery() instanceof BatteryEntity b) b.drop(p);
    }
}
