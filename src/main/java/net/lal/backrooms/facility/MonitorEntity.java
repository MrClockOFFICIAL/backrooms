package net.lal.backrooms.facility;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/** A monitor's cameras, and which it's showing. */
public class MonitorEntity extends BlockEntity implements Links {
    /** Ticks each camera's up for when they come round by themselves; the most cameras; the biggest screen made of several. */
    public static final int EACH = 160, MOST = 32, WIDE = 6, HIGH = 4;
    private final List<BlockPos> cams = new ArrayList<>();
    private int at;
    private boolean round, one;

    public MonitorEntity(BlockPos p, BlockState s) { super(Facility.MONITOR_TYPE, p, s); }

    public List<BlockPos> cams() { return cams; }
    public boolean round() { return round; }

    /** The number (from 0) of the camera that's up, or -1. */
    public int shown(long time) { return cams.isEmpty() ? -1 : round ? (int) (time / EACH % cams.size()) : Math.min(at, cams.size() - 1); }

    /** For the tests, and for one placed ready-made. */
    public void one(boolean o) { one = o; tell(); }

    /** The screen this is part of: its top left one, and how many across and down. */
    public record Wall(MonitorEntity mind, int w, int h) {}

    private MonitorEntity next(Direction d, int n) {
        return level.getBlockEntity(worldPosition.relative(d, n)) instanceof MonitorEntity e && e.one && MonitorBlock.facing(e.getBlockState()) == MonitorBlock.facing(getBlockState()) ? e : null;
    }

    public Wall wall() {
        if (!one || level == null) return new Wall(this, 1, 1);
        Direction r = DoorBlock.right(MonitorBlock.facing(getBlockState()));
        MonitorEntity m = this;
        for (int i = 0; i < HIGH && m.next(Direction.UP, 1) instanceof MonitorEntity e; i++) m = e;
        for (int i = 0; i < WIDE && m.next(r, -1) instanceof MonitorEntity e; i++) m = e;
        int w = 1, h = 1;
        while (w < WIDE && m.next(r, w) != null) w++;
        rows:
        while (h < HIGH) {
            if (!(m.next(Direction.DOWN, h) instanceof MonitorEntity e)) break;
            for (int u = 1; u < w; u++) if (e.next(r, u) == null) break rows;
            h++;
        }
        BlockPos d = worldPosition.subtract(m.worldPosition);
        int u = d.getX() * r.getStepX() + d.getZ() * r.getStepZ();
        return u >= 0 && u < w && -d.getY() >= 0 && -d.getY() < h ? new Wall(m, w, h) : new Wall(this, 1, 1);                          // (one sticking out of a wall of them is on its own)
    }

    @Override public boolean many() { return true; }

    @Override
    public String link(BlockEntity o, Player by) {
        if (o instanceof MonitorEntity m) {
            if (m.worldPosition.distManhattan(worldPosition) != 1 || MonitorBlock.facing(m.getBlockState()) != MonitorBlock.facing(getBlockState())) return "monitor_beside";
            boolean on = !(one && m.one);
            for (MonitorEntity e : new MonitorEntity[]{this, m}) { e.one = on; e.tell(); }
            MonitorEntity mind = wall().mind;
            if (on) for (MonitorEntity e : new MonitorEntity[]{this, m}) if (e != mind) { for (BlockPos c : e.cams) if (!mind.cams.contains(c) && mind.cams.size() < MOST) mind.cams.add(c); mind.tell(); }
            return on ? "monitor_one" : "monitor_apart";
        }
        if (!(o instanceof WatchEntity c)) return null;
        MonitorEntity m = wall().mind;
        BlockPos p = c.getBlockPos().immutable();
        if (m.cams.remove(p)) { m.at = 0; m.tell(); return "camera_off"; }
        if (m.cams.size() >= MOST) return "camera_most";
        m.cams.add(p);
        m.at = m.cams.size() - 1;
        m.tell();
        return "linked";
    }

    void used(Player by) {
        if (cams.isEmpty()) { by.sendOverlayMessage(Component.translatable("door.backrooms.monitor_none")); return; }
        if (by.isShiftKeyDown()) { at = shown(level.getGameTime()); round = !round; by.sendOverlayMessage(Component.translatable("door.backrooms.monitor_" + (round ? "round" : "stay"))); }
        else { at = (shown(level.getGameTime()) + 1) % cams.size(); round = false; }
        Facility.sound(level, Vec3.atCenterOf(worldPosition), "monitor_switch", 1);
        tell();
    }

    private void tell() { setChanged(); if (level != null && !level.isClientSide()) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 2); }

    @Override
    protected void saveAdditional(ValueOutput o) {
        super.saveAdditional(o);
        o.store("cams", BlockPos.CODEC.listOf(), List.copyOf(cams));
        o.putInt("at", at);
        o.putBoolean("round", round);
        o.putBoolean("one", one);
    }

    @Override
    protected void loadAdditional(ValueInput i) {
        super.loadAdditional(i);
        cams.clear();
        cams.addAll(i.read("cams", BlockPos.CODEC.listOf()).orElse(List.of()));
        at = i.getIntOr("at", 0);
        round = i.getBooleanOr("round", false);
        one = i.getBooleanOr("one", false);
    }

    @Override public Packet<ClientGamePacketListener> getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }
    @Override public CompoundTag getUpdateTag(HolderLookup.Provider r) { return saveCustomOnly(r); }
}
