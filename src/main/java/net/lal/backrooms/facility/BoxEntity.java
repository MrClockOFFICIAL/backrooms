package net.lal.backrooms.facility;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/** A box on a wall and the door it works. Its light is worked out from the door itself, by whoever's looking. */
public class BoxEntity extends BlockEntity implements Links {
    /** Where its door is, from here; null if it hasn't one. */
    private BlockPos to;
    /** It came with its door, and goes with it. */
    private boolean given;
    /** On the client: ticks its button has been in for, and whichever button it is. */
    public int pressed, key = -1;

    public BoxEntity(BlockPos p, BlockState s) { this(Facility.BOX_TYPE, p, s); }

    protected BoxEntity(BlockEntityType<?> t, BlockPos p, BlockState s) { super(t, p, s); }

    public BoxBlock.Kind kind() { return ((BoxBlock) getBlockState().getBlock()).kind; }
    public boolean given() { return given; }
    void give() { given = true; setChanged(); }

    /** Whose it is, for those that are anybody's. */
    public java.util.UUID owner() { return null; }

    @Override
    public String link(BlockEntity o, Player by) {
        if (!(o instanceof Opener d)) return null;
        if (!mayBreak(by) || d.owner() != null && !d.mine(by)) return "not_yours";
        String no = join(d, by);
        return no == null ? "linked" : no;
    }

    public Opener door() {
        if (to == null || level == null) return null;
        BlockPos p = worldPosition.offset(to);
        return level.isLoaded(p) && level.getBlockEntity(p) instanceof Opener d ? d : null;
    }

    /** Whether it's on the front side of its door. */
    public boolean front(Opener d) { return d.front(Vec3.atCenterOf(worldPosition)); }

    protected int range() { return DoorConfig.get().panelRange; }

    /** Just put up. */
    void up(Player by) {
        if (!DoorConfig.get().panelLinks && kind() != BoxBlock.Kind.KEYPAD) return;
        Opener d = nearest(level, worldPosition, range());
        if (d != null) join(d, by);
    }

    /** The door nearest to a place, within so many blocks of any of its cells. */
    static Opener nearest(net.minecraft.world.level.Level l, BlockPos at, int r) {
        BlockPos best = null;
        for (BlockPos q : BlockPos.betweenClosed(at.offset(-r, -r, -r), at.offset(r, r, r)))
            if (l.getBlockState(q).getBlock() instanceof Opener.Part && !(l.getBlockState(q).getBlock() instanceof LockdownBlock) && (best == null || q.distSqr(at) < best.distSqr(at))) best = q.immutable();
        return best == null ? null : Opener.at(l, best);
    }

    /** Joins it to a door. Returns why not, or null. */
    String join(Opener d, Player by) {
        if ((kind() == BoxBlock.Kind.KEYPAD || kind() == BoxBlock.Kind.READER) && d.owner() != null && (by == null || !d.owner().equals(by.getUUID())) && !Facility.operator(by)) return "not_yours";
        Opener was = door();
        to = d.getBlockPos().subtract(worldPosition);
        if (was != null && was != d) was.leave(worldPosition);
        d.join(worldPosition);
        tell();
        return null;
    }

    public boolean mayBreak(Player by) { return door() instanceof Opener d ? d.mayBreak(by) : true; }

    /** Pressed (a panel). */
    void used(ServerPlayer by) {
        if (kind() == BoxBlock.Kind.STATUS) return;
        level.blockEvent(worldPosition, getBlockState().getBlock(), 1, 0);
        Facility.sound(level, Vec3.atCenterOf(worldPosition), "panel_press", 1);
        Opener d = door();
        if (d == null) { by.sendOverlayMessage(Component.translatable("door.backrooms.no_door")); return; }
        if (by.isShiftKeyDown() && by.getMainHandItem().isEmpty() && d.timed()) {
            if (d.guarded(front(d)) || d.owner() != null && !d.mine(by)) { by.sendOverlayMessage(Component.translatable("door.backrooms.code")); return; }
            d.lock(!d.locked());
            Facility.sound(level, Vec3.atCenterOf(worldPosition), d.locked() ? "panel_lock" : "panel_unlock", 1);
            by.sendOverlayMessage(Component.translatable(d.locked() ? "door.backrooms.now_locked" : "door.backrooms.now_unlocked"));
            return;
        }
        d.from(front(d), by, Opener.By.PANEL);
    }

    void tick() { if (pressed > 0) pressed--; }

    @Override
    public boolean triggerEvent(int what, int n) {
        if (what != 1) return super.triggerEvent(what, n);
        if (level.isClientSide()) { pressed = 6; key = n; }
        return true;
    }

    /** The door has gone. */
    void lost() {
        to = null;
        if (given) level.removeBlock(worldPosition, false); else tell();
    }

    @Override
    public void preRemoveSideEffects(BlockPos p, BlockState s) {
        super.preRemoveSideEffects(p, s);
        if (level instanceof ServerLevel && door() instanceof Opener d) d.leave(worldPosition);
    }

    void tell() {
        setChanged();
        if (level != null && !level.isClientSide()) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
    }

    @Override
    protected void saveAdditional(ValueOutput o) {
        super.saveAdditional(o);
        if (to != null) o.store("door", BlockPos.CODEC, to);
        o.putBoolean("given", given);
    }

    @Override
    protected void loadAdditional(ValueInput i) {
        super.loadAdditional(i);
        to = i.read("door", BlockPos.CODEC).orElse(null);
        given = i.getBooleanOr("given", false);
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }

    /** Only what anybody may know. */
    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider r) {
        CompoundTag t = new CompoundTag();
        if (to != null) t.store("door", BlockPos.CODEC, to);
        return t;
    }
}
