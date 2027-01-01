package net.lal.backrooms.facility;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import net.lal.backrooms.rdd.RddGenerator;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/** A cabinet of batteries that keeps emergency lights on. A generator within six blocks charges it, and so do batteries put in by hand. */
public class BatteryEntity extends BlockEntity implements Links {
    /** How near a generator has to be, and how much of its power is a second of light. */
    public static final int GENERATOR = 6, PER_POWER = 20;

    private final Set<BlockPos> lamps = new LinkedHashSet<>();
    private int charge;
    private boolean on = true;
    private BlockPos generator;

    public BatteryEntity(BlockPos p, BlockState s) { super(Facility.BATTERY_TYPE, p, s); }

    public static int full() { return Math.max(1, (int) (FacilityConfig.get().batteryMinutes * 1200)); }
    public int charge() { return charge; }
    public void charge(int ticks) { charge = Math.clamp(ticks, 0, full()); shown(); all(); setChanged(); }
    public boolean live() { return on && charge > 0; }
    public int lamps() { return lamps.size(); }

    @Override public boolean many() { return true; }

    @Override
    public String link(BlockEntity o, Player by) {
        if (!(o instanceof LampEntity l)) return null;
        boolean had = l.battery() == this;
        take(l, !had);
        return had ? "battery_unlinked" : "linked";
    }

    void take(LampEntity l, boolean yes) {
        if (l.battery() instanceof BatteryEntity b) b.lamps.remove(l.getBlockPos().subtract(b.worldPosition));
        BlockPos p = l.getBlockPos().subtract(worldPosition);
        if (yes) lamps.add(p); else lamps.remove(p);
        l.of(yes ? this : null);
        setChanged();
    }

    void drop(BlockPos lamp) { if (lamps.remove(lamp.subtract(worldPosition))) setChanged(); }

    private void all() { for (BlockPos q : List.copyOf(lamps)) { BlockPos p = worldPosition.offset(q); if (level.isLoaded(p) && level.getBlockEntity(p) instanceof LampEntity l) l.look(); } }

    private void shown() {
        int s = charge <= 0 ? 0 : 1 + Math.min(3, charge * 4 / full());
        if (getBlockState().getValue(BatteryBlock.CHARGE) != s) level.setBlock(worldPosition, getBlockState().setValue(BatteryBlock.CHARGE, s), 3);
    }

    void tick(ServerLevel L) {
        if (L.getGameTime() % 20 != 0) return;
        boolean was = live();
        if (was && !lamps.isEmpty()) charge = Math.max(0, charge - 20);
        if (charge < full()) {
            if (generator == null && L.getGameTime() % 200 == 0) for (BlockPos q : BlockPos.betweenClosed(worldPosition.offset(-GENERATOR, -GENERATOR, -GENERATOR), worldPosition.offset(GENERATOR, GENERATOR, GENERATOR)))
                if (L.getBlockEntity(q) instanceof RddGenerator) { generator = q.immutable(); break; }
            if (generator != null) { if (L.getBlockEntity(generator) instanceof RddGenerator g) charge = Math.min(full(), charge + g.draw(Math.min(10, (full() - charge + PER_POWER - 1) / PER_POWER)) * PER_POWER); else generator = null; }
        }
        shown();
        if (was != live()) all();
        setChanged();
    }

    void used(Player by) {
        var st = by.getItemInHand(InteractionHand.MAIN_HAND);
        if (st.is(net.lal.backrooms.lights.Lights.BATTERY)) {
            if (charge >= full()) { say(by); return; }
            st.consume(1, by);
            charge(charge + full() / 8);
            Facility.sound(level, Vec3.atCenterOf(worldPosition), "battery_in", 1);
        } else if (!by.isShiftKeyDown()) {
            on = !on;
            setChanged();
            all();
            Facility.sound(level, Vec3.atCenterOf(worldPosition), "battery_switch", 1);
        }
        say(by);
    }

    private void say(Player by) { by.sendOverlayMessage(Component.translatable("door.backrooms.battery_" + (on ? "on" : "off"), charge * 100L / full(), lamps.size())); }

    @Override
    protected void saveAdditional(ValueOutput o) {
        super.saveAdditional(o);
        o.putInt("charge", charge);
        o.putBoolean("on", on);
        o.store("lamps", BlockPos.CODEC.listOf(), List.copyOf(lamps));
    }

    @Override
    protected void loadAdditional(ValueInput i) {
        super.loadAdditional(i);
        charge = i.getIntOr("charge", 0);
        on = i.getBooleanOr("on", true);
        lamps.clear();
        lamps.addAll(i.read("lamps", BlockPos.CODEC.listOf()).orElse(List.of()));
    }

    @Override
    public void preRemoveSideEffects(BlockPos p, BlockState s) {
        super.preRemoveSideEffects(p, s);
        for (BlockPos q : List.copyOf(lamps)) if (level.getBlockEntity(p.offset(q)) instanceof LampEntity l) l.of(null);
    }
}
