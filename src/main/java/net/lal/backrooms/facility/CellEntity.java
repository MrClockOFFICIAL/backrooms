package net.lal.backrooms.facility;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import it.unimi.dsi.fastutil.longs.LongIterator;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;

/**
 * The control of a containment cell, on a wall inside it. It looks the room over every two seconds, says on its screen whether it's sealed or what's
 * missing, and keeps a log. While it's sealed, no creature in it gets out by any way but the door: except Momo, who's gone the next time nobody looks,
 * and Oosna.
 */
public class CellEntity extends BlockEntity {
    /** What a cell has to have, in the order the screen asks for it. */
    public enum Need { WALLS, WINDOW, AIRLOCK, LOCK, LIGHT, CAMERA }

    private static final int LOG = 40;
    /** The controls that are loaded, by place. (Only ever used on the server's thread.) */
    private static final Map<ServerLevel, Map<BlockPos, CellEntity>> ALL = new HashMap<>();

    private Set<Need> missing = EnumSet.allOf(Need.class);
    private LongOpenHashSet room;
    private final Set<BlockPos> doors = new HashSet<>();
    private final Map<UUID, String> in = new HashMap<>();
    private final List<String> log = new ArrayList<>();
    private int held;

    public CellEntity(BlockPos p, BlockState s) { super(Facility.CELL_TYPE, p, s); }

    public boolean sealed() { return missing.isEmpty(); }
    public Set<Need> missing() { return missing; }
    /** How many creatures are in it. */
    public int held() { return held; }
    public List<String> log() { return List.copyOf(log); }

    // ---- looking it over ------------------------------------------------------------------------------------------------------------

    void tick() {
        if (!(level instanceof ServerLevel L)) return;
        ALL.computeIfAbsent(L, l -> new HashMap<>()).put(worldPosition, this);
        if (L.getGameTime() % 20 == 0 && sealed()) unwatched(L);
        if ((L.getGameTime() + worldPosition.asLong()) % 40 == 0) look();
    }

    /** Looks the room over now. */
    public void look() {
        if (!(level instanceof ServerLevel L)) return;
        Set<Need> m = EnumSet.allOf(Need.class);
        room = Tough.room(L, worldPosition);
        doors.clear();
        if (room != null) {
            m.remove(Need.WALLS);
            BlockPos.MutableBlockPos q = new BlockPos.MutableBlockPos();
            Set<Opener> seen = new HashSet<>();
            for (LongIterator i = room.iterator(); i.hasNext(); ) {
                long p = i.nextLong();
                q.set(p);
                BlockState s = L.getBlockState(q);
                if (s.getBlock() instanceof LampBlock) m.remove(Need.LIGHT);
                if (s.is(Facility.WATCH)) m.remove(Need.CAMERA);
                door(L, q, s, seen);
                for (Direction d : Direction.values()) {
                    q.set(p).move(d);
                    if (room.contains(q.asLong())) continue;
                    BlockState w = L.getBlockState(q);
                    if (w.is(Reinforced.WINDOW)) m.remove(Need.WINDOW);
                    door(L, q, w, seen);
                }
            }
            for (Opener o : seen) {
                doors.add(o.getBlockPos());
                Opener b = o.other();
                if (b != null) { m.remove(Need.AIRLOCK); doors.add(b.getBlockPos()); }
                if (locked(o) || b != null && locked(b)) m.remove(Need.LOCK);
            }
        }
        boolean was = sealed();
        boolean changed = !m.equals(missing);
        missing = m;
        if (sealed() != was) {
            note(L, sealed() ? "sealed" : "open", "");
            Facility.sound(L, net.minecraft.world.phys.Vec3.atCenterOf(worldPosition), sealed() ? "cell_sealed" : "cell_open", 1);
        }
        changed |= who(L);
        if (changed) told();
    }

    private static void door(ServerLevel L, BlockPos p, BlockState s, Set<Opener> to) { if (s.getBlock() instanceof Opener.Part q && !(s.getBlock() instanceof LockdownBlock) && q.opener(L, p.immutable(), s) instanceof Opener o) to.add(o); }
    private static boolean locked(Opener o) { return !o.keypads().isEmpty() || !o.readers().isEmpty(); }

    /** Who's in it, and who's come and gone since. */
    private boolean who(ServerLevel L) {
        Map<UUID, String> now = new HashMap<>();
        for (LivingEntity e : inside(L)) now.put(e.getUUID(), e.getType().getDescription().getString());
        for (var e : now.entrySet()) if (!in.containsKey(e.getKey())) note(L, "in", e.getValue());
        for (var e : in.entrySet()) if (!now.containsKey(e.getKey())) note(L, "out", e.getValue());
        in.clear();
        in.putAll(now);
        boolean c = held != in.size();
        held = in.size();
        return c;
    }

    /** The creatures in the room, whoever they are. */
    public List<LivingEntity> inside(ServerLevel L) {
        if (room == null || room.isEmpty()) return List.of();
        int[] a = {Integer.MAX_VALUE, Integer.MAX_VALUE, Integer.MAX_VALUE, Integer.MIN_VALUE, Integer.MIN_VALUE, Integer.MIN_VALUE};
        for (LongIterator i = room.iterator(); i.hasNext(); ) {
            long p = i.nextLong();
            int x = BlockPos.getX(p), y = BlockPos.getY(p), z = BlockPos.getZ(p);
            a[0] = Math.min(a[0], x); a[1] = Math.min(a[1], y); a[2] = Math.min(a[2], z); a[3] = Math.max(a[3], x); a[4] = Math.max(a[4], y); a[5] = Math.max(a[5], z);
        }
        return L.getEntitiesOfClass(LivingEntity.class, new AABB(a[0], a[1], a[2], a[3] + 1, a[4] + 1, a[5] + 1), e -> Tough.creature(e) && e.isAlive() && has(e));
    }

    private boolean has(Entity e) { return room != null && (room.contains(e.blockPosition().asLong()) || room.contains(BlockPos.containing(e.getX(), e.getY() + .5, e.getZ()).asLong())); }

    /** Momo doesn't stay: once nobody's looking at her, she's gone. */
    private void unwatched(ServerLevel L) {
        for (LivingEntity e : inside(L))
            if (e instanceof net.lal.backrooms.momo.MomoEntity m && L.players().stream().noneMatch(p -> !p.isSpectator() && net.lal.backrooms.achieve.Feats.sees(p, m, 64))) m.vanishNow();
    }

    /** One of its doors has been opened by somebody. */
    static void opened(Opener d, Player by) {
        if (!(d.getLevel() instanceof ServerLevel L)) return;
        for (CellEntity c : List.copyOf(ALL.getOrDefault(L, Map.of()).values())) if (c.doors.contains(d.getBlockPos())) c.note(L, "door", by.getName().getString());
    }

    private void note(ServerLevel L, String what, String who) {
        long t = L.getOverworldClockTime();
        log.add((t / 24000 + 1) + "\t" + String.format(java.util.Locale.ROOT, "%02d:%02d", (t / 1000 + 6) % 24, t % 1000 * 60 / 1000) + "\t" + what + "\t" + who);
        while (log.size() > LOG) log.removeFirst();
        setChanged();
    }

    /** Used: the log, the latest last. */
    void used(ServerPlayer by) {
        look();
        by.sendSystemMessage(Component.translatable("cell.backrooms.log", held).withStyle(sealed() ? ChatFormatting.GREEN : ChatFormatting.RED));
        for (Need n : missing) by.sendSystemMessage(Component.translatable("cell.backrooms.need_" + n.name().toLowerCase(java.util.Locale.ROOT)).withStyle(ChatFormatting.RED));
        for (String s : log.subList(Math.max(0, log.size() - 10), log.size())) {
            String[] a = s.split("\t", 4);
            by.sendSystemMessage(Component.translatable("cell.backrooms.log_" + a[2], a[0], a[1], a[3]).withStyle(ChatFormatting.GRAY));
        }
    }

    // ---- keeping things in ------------------------------------------------------------------------------------------------------------

    /** Those no cell keeps. */
    static boolean free(Entity e) { return e instanceof net.lal.backrooms.momo.MomoEntity || e instanceof net.lal.backrooms.lattice.OosnaEntity; }

    /** The sealed cell this creature's in, if one's keeping it; its walls looked at again this moment. */
    static CellEntity keeping(Entity e) {
        if (ALL.isEmpty() || !(e.level() instanceof ServerLevel L) || !FacilityConfig.get().cellsHold || free(e) || !Tough.creature(e)) return null;
        for (CellEntity c : ALL.getOrDefault(L, Map.of()).values()) {
            if (!c.sealed() || !c.has(e)) continue;
            c.room = Tough.room(L, c.worldPosition);
            if (c.has(e)) return c;
        }
        return null;
    }

    /** Whether one's keeping this creature: for those that would leave with a noise and a puff of smoke, over and over. */
    public static boolean kept(Entity e) { return keeping(e) != null; }

    boolean inRoom(double x, double y, double z) { return room != null && room.contains(BlockPos.containing(x, y + .1, z).asLong()); }

    /** Whether this creature may just stop being there. The dead may, and what turns into something else on the spot; so may anything somebody orders away. */
    public static boolean mayGo(Entity e) {
        if (ALL.isEmpty() || !e.isAlive() || e instanceof net.lal.backrooms.fisher_mill.SlimeWalkerEntity || e instanceof net.lal.backrooms.fisher_mill.SlimeBlobEntity
                || e instanceof net.lal.backrooms.stilllife.StillLifeEntity s && s.dead()) return true;
        return !kept(e) || ordered();
    }

    /** Whether this is being done because somebody said so: a command, the panel. (Only asked when a cell would otherwise say no, so hardly ever.) */
    static boolean ordered() {
        return StackWalker.getInstance().walk(s -> s.map(StackWalker.StackFrame::getClassName).anyMatch(n -> n.startsWith("net.minecraft.server.commands.") || n.startsWith("net.minecraft.commands.") || n.startsWith("net.lal.backrooms.panel.")
                || n.endsWith("Commands")));
    }

    /** The creatures being kept within so many blocks of a place. */
    public static List<LivingEntity> near(ServerLevel L, BlockPos at, int r) {
        List<LivingEntity> l = new ArrayList<>();
        for (CellEntity c : ALL.getOrDefault(L, Map.of()).values()) if (c.sealed() && c.worldPosition.closerThan(at, r)) for (LivingEntity e : c.inside(L)) if (!free(e)) l.add(e);
        return l;
    }

    public static void forget() { ALL.clear(); }

    @Override
    public void setRemoved() {
        super.setRemoved();
        if (level instanceof ServerLevel L && ALL.get(L) instanceof Map<BlockPos, CellEntity> m) { m.remove(worldPosition, this); if (m.isEmpty()) ALL.remove(L); }
    }

    // ---- saving -----------------------------------------------------------------------------------------------------------------------

    private void told() { setChanged(); if (level != null) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS); }

    @Override
    protected void saveAdditional(ValueOutput o) {
        super.saveAdditional(o);
        o.putInt("held", held);
        int b = 0;
        for (Need n : missing) b |= 1 << n.ordinal();
        o.putInt("missing", b);
        o.store("log", com.mojang.serialization.Codec.STRING.listOf(), List.copyOf(log));
    }

    @Override
    protected void loadAdditional(ValueInput i) {
        super.loadAdditional(i);
        held = i.getIntOr("held", 0);
        int b = i.getIntOr("missing", (1 << Need.values().length) - 1);
        missing = EnumSet.noneOf(Need.class);
        for (Need n : Need.values()) if ((b >> n.ordinal() & 1) != 0) missing.add(n);
        log.clear();
        log.addAll(i.read("log", com.mojang.serialization.Codec.STRING.listOf()).orElse(List.of()));
    }

    /** The screen needs what's missing and how many; the log stays here. */
    @Override public CompoundTag getUpdateTag(HolderLookup.Provider r) { CompoundTag t = saveCustomOnly(r); t.remove("log"); return t; }
    @Override public Packet<ClientGamePacketListener> getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }
}
