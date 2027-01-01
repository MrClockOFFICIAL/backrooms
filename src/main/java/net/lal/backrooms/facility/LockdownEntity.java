package net.lal.backrooms.facility;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/** The lockdown control: every door joined to it slams and stays shut, the alarm goes and the beacons turn, until it's lifted here. As an opener, "open" is a lockdown being on, so keypads and readers work it like a door. */
public class LockdownEntity extends Opener {
    /** Something that comes on with a lockdown: a beacon. */
    public interface Alarmed { void alarm(boolean on); }

    private final Set<BlockPos> things = new LinkedHashSet<>();
    /** Ticks its cover stays up. */
    private int cover;
    private int alarm;
    /** On the client. */
    public float lid, lidWas;
    public int pressed;

    public LockdownEntity(BlockPos p, BlockState s) { super(Facility.LOCKDOWN_TYPE, p, s); }

    public boolean on() { return m.want; }
    public boolean coverUp() { return cover > 0; }
    public int alarmLeft() { return alarm; }
    boolean has(BlockPos p) { return things.contains(p.subtract(worldPosition)); }
    public int linked() { return things.size(); }

    @Override public Vec3 middle() { return Vec3.atCenterOf(worldPosition); }
    @Override public List<BlockPos> cells() { return List.of(worldPosition); }
    @Override public int ticks() { return 8; }
    @Override public Direction facing() { return getBlockState().getValue(BoxBlock.FACING); }
    @Override public boolean timed() { return false; }
    @Override public boolean many() { return true; }

    @Override
    public String link(BlockEntity o, Player by) {
        if (!(o instanceof Opener d && d.timed()) && !(o instanceof Alarmed)) return null;
        if (!mayBreak(by) || o instanceof Opener d && !d.mayBreak(by)) return "not_yours";
        BlockPos p = o.getBlockPos().subtract(worldPosition);
        boolean had = things.remove(p);
        if (!had) things.add(p);
        set(o, !had && on());
        tell();
        return had ? "lockdown_unlinked" : "linked";
    }

    private void set(BlockEntity o, boolean on) {
        if (o instanceof Opener d) d.hold(worldPosition, on);
        if (o instanceof Alarmed a) a.alarm(on);
    }

    private void all(boolean on) {
        for (BlockPos q : List.copyOf(things)) {
            BlockPos p = worldPosition.offset(q);
            if (!level.isLoaded(p)) continue;
            BlockEntity o = level.getBlockEntity(p);
            if (o instanceof Opener || o instanceof Alarmed) set(o, on); else { things.remove(q); setChanged(); }
        }
    }

    @Override
    public String ask(boolean on, By by) {
        if (by == By.TIMER || on == m.want) return null;
        m.want = on;
        alarm = on ? (int) (FacilityConfig.get().alarmSeconds * 20) : 0;
        all(on);
        Facility.sound(level, middle(), on ? "lockdown_on" : "lockdown_off", 1);
        tell();
        level.updateNeighborsAt(worldPosition, getBlockState().getBlock());
        level.updateNeighborsAt(worldPosition.relative(facing().getOpposite()), getBlockState().getBlock());
        if (!on && level instanceof ServerLevel L) powered = L.hasNeighborSignal(worldPosition);
        return null;
    }

    /** A signal starts it; it goes on when that stops. (While it's on, it can't tell its own signal from another's.) */
    @Override
    public void power() {
        if (!(level instanceof ServerLevel L) || m.want) return;
        boolean now = L.hasNeighborSignal(worldPosition);
        for (BoxEntity b : boxes()) now |= L.hasNeighborSignal(b.getBlockPos());
        boolean rose = now && !powered;
        powered = now;
        setChanged();
        if (rose) ask(true, By.REDSTONE);
    }

    /** By hand: the cover first, then the button. */
    void used(Player by) {
        if (cover <= 0) {
            cover = 100;
            Facility.sound(level, middle(), "cover_up", 1);
            tell();
            return;
        }
        if (owner() != null && !mine(by)) { by.sendOverlayMessage(Component.translatable("door.backrooms.code")); return; }
        cover = 60;
        level.blockEvent(worldPosition, getBlockState().getBlock(), 1, 0);
        Facility.sound(level, middle(), "big_button", 1);
        ask(!m.want, By.HAND);
        by.sendOverlayMessage(Component.translatable("door.backrooms.lockdown_" + (m.want ? "on" : "off"), things.size()));
    }

    @Override
    public boolean triggerEvent(int what, int n) {
        if (what != 1) return super.triggerEvent(what, n);
        if (level.isClientSide()) pressed = 8;
        return true;
    }

    @Override
    void tick() {
        if (level.isClientSide()) {
            lidWas = lid;
            lid += Math.clamp((cover > 0 ? 1 : 0) - lid, -.2f, .2f);
            if (pressed > 0) pressed--;
            return;
        }
        if (cover > 0 && --cover == 0) { Facility.sound(level, middle(), "cover_down", 1); tell(); }
        if (!m.want) return;
        if (level.getGameTime() % 20 == 0) all(true);                                                              // (whatever's been loaded since)
        if (alarm > 0) { if (alarm % 60 == 0) Facility.sound(level, middle(), "klaxon", (float) FacilityConfig.get().alarmVolume); alarm--; }
    }

    @Override
    void gone() {
        if (m.want) { m.want = false; all(false); }
        super.gone();
    }

    @Override
    protected void saveAdditional(ValueOutput o) {
        super.saveAdditional(o);
        o.store("things", BlockPos.CODEC.listOf(), List.copyOf(things));
        o.putInt("cover", cover);
        o.putInt("alarm", alarm);
    }

    @Override
    protected void loadAdditional(ValueInput i) {
        super.loadAdditional(i);
        things.clear();
        things.addAll(i.read("things", BlockPos.CODEC.listOf()).orElse(List.of()));
        cover = i.getIntOr("cover", 0);
        alarm = i.getIntOr("alarm", 0);
    }
}
