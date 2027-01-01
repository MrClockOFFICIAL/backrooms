package net.lal.backrooms.facility;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Anything here that opens and shuts, and that panels, keypads, readers, redstone, airlocks and lockdowns can work: the industrial doors, shutters, hatches,
 * doors in frames of your own (and the lockdown control itself: for that, "open" is "on"). The server decides; clients are told each time it changes its
 * mind, and work out the movement themselves.
 */
public abstract class Opener extends BlockEntity implements Links {
    /** What's making it open or shut. */
    public enum By { HAND, PANEL, INSIDE, REDSTONE, CODE, CARD, TIMER, BLOCKED, AIRLOCK, OTHER }

    /** A block that's part of one. */
    public interface Part { Opener opener(BlockGetter l, BlockPos p, BlockState s); }

    public static Opener at(BlockGetter l, BlockPos p) {
        BlockState s = l.getBlockState(p);
        return s.getBlock() instanceof Part q ? q.opener(l, p, s) : null;
    }

    protected final DoorMotion m = new DoorMotion();
    protected boolean locked, powered;
    /** Ticks its lights go on flashing after something was in its way. */
    protected int blocked;
    /** Ticks until it shuts by itself, or 0. */
    protected int shutsIn;
    /** On the client: where it was a tick ago, for drawing between ticks. */
    public double was, wasBolts;
    private final Set<BlockPos> boxes = new LinkedHashSet<>();
    /** The other door of its airlock (from here), or null; and how far the wait is (0: it isn't waiting; 1: for the other to seal; more: ticks left, plus one). */
    private BlockPos lock2;
    private int cycle;
    private By cycleBy = By.OTHER;
    /** The lockdown control that's holding it shut, or null. */
    private BlockPos held;
    /** Ticks a card shown at a reader that wants a code too is still good for. */
    int carded;

    protected Opener(BlockEntityType<?> t, BlockPos p, BlockState s) { super(t, p, s); }

    public boolean locked() { return locked; }
    public boolean powered() { return powered; }
    public boolean blocked() { return blocked > 0; }
    public boolean held() { return held != null; }
    public boolean cycling() { return cycle > 0; }
    public DoorMotion motion() { return m; }

    /** The middle of the opening. */
    public abstract Vec3 middle();
    /** Every block of it. */
    public abstract List<BlockPos> cells();
    /** How long it takes, in ticks. */
    public abstract int ticks();
    /** Which way is in front; null if it hasn't a front (a hatch). */
    public abstract Direction facing();
    /** On the server, each tick it isn't still, before it moves. */
    protected void step(ServerLevel L) { if (!m.want && m.at > 0) inTheWay(L); }
    /** What its leaves fill of the world, this far open. */
    public List<AABB> leaves(double at) { return List.of(); }
    /** Ticks its bolts (or its wheel) take. */
    protected int unlock() { return DoorMotion.unlock(ticks()); }
    protected void did(DoorMotion.Did did) {}
    protected void opened() {}
    /** On the server: how far its bolts and it have gone this tick. */
    protected void between(double bolts0, double bolts1, double at0, double at1) {}
    /** What's heard for as long as it's going (null: nothing), and how loud. */
    public String loop() { return null; }
    public double loud() { return 1; }
    /** The most it ever goes in a tick. */
    public double top() { int t = held != null ? Math.max(8, ticks() / 2) : ticks(); return 1 / (Math.max(4, t - unlock() - DoorMotion.CRACK) * .7); }

    // ---- being told ------------------------------------------------------------------------------------------------------------------

    /** Asks it to open or shut. Returns null if it does (or will, when its airlock's gone round), or why it won't. */
    public String ask(boolean open, By by) {
        if (held != null && open) return "lockdown";
        if (by != By.REDSTONE && by != By.BLOCKED && by != By.AIRLOCK) {
            if (!open && powered) return "powered";
            if (open && locked) return "locked";
        }
        if (open && !m.want && by != By.BLOCKED && by != By.AIRLOCK && other() instanceof Opener o) {
            if (o.cycle > 0) return "cycling";
            if (!o.sealed()) {
                if (o.m.want && (o.powered || o.ask(false, By.AIRLOCK) != null)) return "cycling";
                cycle = 1;
                cycleBy = by;
                tell();
                return null;
            }
        }
        if (!open && cycle > 0) { cycle = 0; tell(); }
        if (m.want != open) {
            m.want = open;
            if (open) opened();
            shutsIn = 0;
            tell();
        }
        return null;
    }

    /** Shut, and its bolts home. */
    public boolean sealed() { return !m.want && m.at <= 0 && m.bolts <= 0; }

    public void lock(boolean on) {
        if (locked == on) return;
        locked = on;
        tell();
    }

    /** Shuts by itself after this long. */
    public void shutIn(int ticks) { shutsIn = ticks; setChanged(); }

    /** Whether a code or a card opens it for a while (or it's the kind of thing that's switched). */
    public boolean timed() { return true; }

    /** Whether a place is on its front side. */
    public boolean front(Vec3 p) {
        Direction f = facing();
        if (f == null) return p.y >= worldPosition.getY() + .5;
        Vec3 c = Vec3.atCenterOf(worldPosition);
        return (p.x - c.x) * f.getStepX() + (p.y - c.y) * f.getStepY() + (p.z - c.z) * f.getStepZ() >= 0;
    }

    /** Asked by hand or by a panel, from one side: a keypad or a reader there wants its code or card first; from the other side it opens without. */
    void from(boolean front, Player by, By how) {
        String no;
        if (!m.want && cycle == 0 && guarded(front)) no = readers().stream().anyMatch(r -> r.front(this) == front) ? "card" : "code";
        else if (!m.want && cycle == 0 && timed() && guarded(!front)) {
            no = ask(true, By.INSIDE);
            if (no == null && keypads().stream().noneMatch(KeypadEntity::toggles)) shutIn(ticks() + (int) (DoorConfig.get().keypadOpenSeconds * 20));
        } else no = ask(!m.want && cycle == 0, how);
        if (no != null && level instanceof ServerLevel) Facility.sound(level, middle(), "panel_refused", 1);
        if (no != null) by.sendOverlayMessage(Component.translatable("door.backrooms." + no));
        else if (m.want || cycle > 0) CellEntity.opened(this, by);
    }

    // ---- airlocks and lockdowns --------------------------------------------------------------------------------------------------------

    /** The other door of its airlock. */
    public Opener other() {
        if (lock2 == null || level == null) return null;
        BlockPos p = worldPosition.offset(lock2);
        return level.isLoaded(p) && level.getBlockEntity(p) instanceof Opener o && o.lock2 != null && p.offset(o.lock2).equals(worldPosition) ? o : null;
    }

    /** Makes one airlock of two doors, or undoes it if they're one already. */
    static String airlock(Opener a, Opener b) {
        if (a == b || !a.timed() || !b.timed()) return "link_no";
        boolean undo = a.other() == b;
        for (Opener o : new Opener[]{a, b}) if (o.other() instanceof Opener q) { q.lock2 = null; q.cycle = 0; q.tell(); }
        a.lock2 = undo ? null : b.worldPosition.subtract(a.worldPosition);
        b.lock2 = undo ? null : a.worldPosition.subtract(b.worldPosition);
        a.cycle = b.cycle = 0;
        if (!undo && !a.sealed() && !b.sealed()) b.ask(false, By.AIRLOCK);
        a.tell();
        b.tell();
        return undo ? "airlock_off" : "airlock_on";
    }

    @Override
    public String link(BlockEntity o, Player by) {
        if (!(o instanceof Opener q) || !timed() || !q.timed()) return null;
        return mayBreak(by) && q.mayBreak(by) ? airlock(this, q) : "not_yours";
    }

    /** Whether a reader on that side wants a code as well, and hasn't lately been shown a card. */
    boolean wantsCard(boolean front) { return carded <= 0 && readers().stream().anyMatch(r -> r.both() && r.front(this) == front); }

    /** Waiting for the other door to seal, then for the air. */
    private void round() {
        Opener o = other();
        if (o == null) { cycle = 0; ask(true, By.AIRLOCK); return; }
        if (cycle == 1) {
            if (o.blocked() || o.m.want) { cycle = 0; blocked = 40; Facility.sound(level, middle(), "door_buzz", 1); tell(); return; }
            if (!o.sealed()) return;
            cycle = 2 + (int) Math.max(1, FacilityConfig.get().airlockSeconds * 20);
            Facility.sound(level, middle(), "airlock_hiss", 1);
            DoorFx.hiss(this, o);
            tell();
        } else if (--cycle == 1) {
            cycle = 0;
            boolean code = cycleBy == By.CODE || cycleBy == By.CARD || cycleBy == By.INSIDE;
            if (ask(true, By.AIRLOCK) == null && code && keypads().stream().noneMatch(KeypadEntity::toggles)) shutIn(ticks() + (int) (DoorConfig.get().keypadOpenSeconds * 20));
            tell();
        }
    }

    /** A lockdown: it shuts at once, whatever has it open, and stays shut until that's lifted. */
    void hold(BlockPos control, boolean on) {
        if (on ? held != null : !control.equals(held)) return;
        held = on ? control.immutable() : null;
        cycle = 0;
        if (on) { m.want = false; shutsIn = 0; }
        tell();
    }

    // ---- what's joined to it ---------------------------------------------------------------------------------------------------------

    void join(BlockPos p) { if (boxes.add(p)) { setChanged(); power(); } }

    void leave(BlockPos p) { if (boxes.remove(p)) { setChanged(); power(); } }

    /** The boxes on the walls that work it, those that are loaded. */
    public List<BoxEntity> boxes() {
        List<BoxEntity> l = new ArrayList<>();
        if (level instanceof ServerLevel L) for (BlockPos p : List.copyOf(boxes)) {
            if (!L.isLoaded(p)) continue;
            if (L.getBlockEntity(p) instanceof BoxEntity b && b.door() == this) l.add(b); else boxes.remove(p);
        }
        return l;
    }

    public List<KeypadEntity> keypads() { return boxes().stream().filter(b -> b instanceof KeypadEntity k && k.ready()).map(b -> (KeypadEntity) b).toList(); }

    public List<ReaderEntity> readers() { return boxes().stream().filter(b -> b instanceof ReaderEntity).map(b -> (ReaderEntity) b).toList(); }

    /** Whether there's a keypad with a code, or a reader, on this side of it. */
    public boolean guarded(boolean front) { return keypads().stream().anyMatch(k -> k.front(this) == front) || readers().stream().anyMatch(k -> k.front(this) == front); }

    /** Whose keypad or reader it has; null if it hasn't one. */
    public UUID owner() {
        for (BoxEntity b : boxes()) if ((b instanceof ReaderEntity || b instanceof KeypadEntity k && k.ready()) && b.owner() != null) return b.owner();
        return null;
    }

    boolean mine(Player p) { return p.getUUID().equals(owner()) || Facility.operator(p); }

    /** Whether they may take it down: with a keypad or a reader on it, only whoever put that up. */
    public boolean mayBreak(Player by) { return !DoorConfig.get().keypadProtects || level.isClientSide() || owner() == null || mine(by); }

    /** Boxes near by that haven't a door take this one. */
    void gather(Player by) {
        int r = Math.max(DoorConfig.get().panelRange, DoorConfig.get().keypadRange);
        AABB in = null;
        for (BlockPos q : cells()) in = in == null ? new AABB(q) : in.minmax(new AABB(q));
        in = in.inflate(r - .01);
        for (BlockPos q : BlockPos.betweenClosed(BlockPos.containing(in.minX, in.minY, in.minZ), BlockPos.containing(in.maxX, in.maxY, in.maxZ)))
            if (level.getBlockEntity(q) instanceof BoxEntity x && x.door() == null) x.up(by);
    }

    /** It's being taken down. */
    void gone() {
        for (BoxEntity b : boxes()) b.lost();
        boxes.clear();
        if (other() instanceof Opener o) { o.lock2 = null; o.cycle = 0; o.tell(); }
    }

    /** Looks whether any of its blocks, or any box that works it, has power. */
    public void power() {
        if (!(level instanceof ServerLevel L)) return;
        boolean on = false;
        for (BlockPos q : cells()) if (L.hasNeighborSignal(q)) { on = true; break; }
        for (BoxEntity b : boxes()) on |= b.kind() != BoxBlock.Kind.STATUS && L.hasNeighborSignal(b.getBlockPos());
        if (on && (keypads().stream().anyMatch(k -> !k.redstone()) || readers().stream().anyMatch(r -> !r.redstone()))) on = false;
        if (on == powered) return;
        powered = on;
        ask(on, By.REDSTONE);
        tell();
    }

    // ---- moving ----------------------------------------------------------------------------------------------------------------------

    void tick() {
        was = m.drawn();
        wasBolts = m.bolts;
        if (blocked > 0) blocked--;
        if (carded > 0) carded--;
        if (level instanceof ServerLevel L) {
            if (cycle > 0) round();
            if (shutsIn > 0 && --shutsIn == 0 && !powered) ask(false, By.TIMER);
            if (powered && !m.want && held == null && cycle == 0 && L.getGameTime() % 20 == 0) ask(true, By.REDSTONE);   // (its lockdown's been lifted, or the airlock's free)
            if (held != null && L.getGameTime() % 40 == 0 && L.isLoaded(held) && !(L.getBlockEntity(held) instanceof LockdownEntity c && c.on() && c.has(worldPosition))) hold(held, false);
            if (!m.still()) step(L);
        }
        if (m.still()) return;
        double b0 = m.bolts, a0 = m.at;
        DoorMotion.Did did = held != null ? m.step(Math.max(8, ticks() / 2)) : m.step(ticks(), unlock());
        if (level.isClientSide()) DoorFx.going.accept(this);
        else between(b0, m.bolts, a0, m.at);
        if (did == DoorMotion.Did.NOTHING) return;
        setChanged();
        did(did);
    }

    /** Somebody or something under a closing door: it stops, buzzes and opens again (or doesn't care, if it's been set not to). */
    private void inTheWay(ServerLevel L) {
        double next = Math.max(0, m.at + Math.min(m.speed, 0) - .01);
        AABB all = null;
        List<AABB> now = leaves(next);
        for (AABB b : now) all = all == null ? b : all.minmax(b);
        if (all == null) return;
        for (Entity e : L.getEntities((Entity) null, all, e -> e.isAlive() && !e.isSpectator() && (e.isPickable() || e instanceof net.minecraft.world.entity.item.ItemEntity || e instanceof Player))) {
            AABB in = e.getBoundingBox().deflate(.03);
            if (now.stream().noneMatch(in::intersects)) continue;
            if (DoorConfig.get().crush) {
                if (L.getGameTime() % 2 == 0) e.hurtServer(L, L.damageSources().cramming(), (float) DoorConfig.get().crushDamage);
                continue;
            }
            stopped();
            return;
        }
    }

    /** Something was in the way: it opens again, and tries once more in a while. */
    protected void stopped() {
        blocked = 40;
        if (held == null) shutsIn = !powered && shutsIn == 0 ? 60 : shutsIn;
        m.want = held == null;
        m.speed = 0;
        Facility.sound(level, middle(), "strain", 1);
        Facility.sound(level, middle(), "door_buzz", 1);
        tell();
    }

    // ---- kept and told -----------------------------------------------------------------------------------------------------------------

    void tell() {
        setChanged();
        if (level != null && !level.isClientSide()) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
    }

    @Override
    protected void saveAdditional(ValueOutput o) {
        super.saveAdditional(o);
        o.putBoolean("locked", locked);
        o.putBoolean("powered", powered);
        o.putBoolean("want", m.want);
        o.putDouble("bolts", m.bolts);
        o.putDouble("at", m.at);
        o.putDouble("speed", m.speed);
        o.putInt("hold", m.hold);
        o.putInt("since", m.since);
        o.putInt("blocked", blocked);
        o.putInt("shuts_in", shutsIn);
        o.putInt("cycle", cycle);
        o.putString("cycle_by", cycleBy.name());
        if (lock2 != null) o.store("airlock", BlockPos.CODEC, lock2);
        if (held != null) o.store("held", BlockPos.CODEC, held);
        o.store("boxes", BlockPos.CODEC.listOf(), List.copyOf(boxes));
    }

    @Override
    protected void loadAdditional(ValueInput i) {
        super.loadAdditional(i);
        locked = i.getBooleanOr("locked", false);
        powered = i.getBooleanOr("powered", false);
        m.want = i.getBooleanOr("want", false);
        m.bolts = i.getDoubleOr("bolts", 0);
        m.at = i.getDoubleOr("at", 0);
        m.speed = i.getDoubleOr("speed", 0);
        m.hold = i.getIntOr("hold", 0);
        m.since = i.getIntOr("since", 1000);
        blocked = i.getIntOr("blocked", 0);
        shutsIn = i.getIntOr("shuts_in", 0);
        cycle = i.getIntOr("cycle", 0);
        try { cycleBy = By.valueOf(i.getStringOr("cycle_by", "OTHER")); } catch (IllegalArgumentException e) { cycleBy = By.OTHER; }
        lock2 = i.read("airlock", BlockPos.CODEC).orElse(null);
        held = i.read("held", BlockPos.CODEC).orElse(null);
        boxes.clear();
        boxes.addAll(i.read("boxes", BlockPos.CODEC.listOf()).orElse(List.of()));
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider r) { return saveCustomOnly(r); }

    @Override
    public void preRemoveSideEffects(BlockPos p, BlockState s) {
        super.preRemoveSideEffects(p, s);
        if (level instanceof ServerLevel) gone();
    }
}
