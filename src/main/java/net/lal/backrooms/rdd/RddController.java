package net.lal.backrooms.rdd;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.mojang.serialization.Codec;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.lal.backrooms.cassette.TapeDrive;
import net.lal.backrooms.gate.GateRingShape;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.LongTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/**
 * The old device's computer. It ran the machine until 30 Dec; the machine is {@code net.lal.backrooms.gate} now, and this only burns tapes
 * and shows cameras. If it still thinks it has a ring, it lets go of it (the ring's blocks show again, to be broken for new parts).
 */
public class RddController extends BlockEntity {
    private final TapeDrive drive = new TapeDrive(this, () -> { setChanged(); resync(); }, this::addLog);
    private final List<String> log = new ArrayList<>();
    private BlockPos ring;
    private Direction.Axis axis = Direction.Axis.X;

    public RddController(BlockPos pos, BlockState state) { super(Rdd.CONTROLLER, pos, state); }

    public ItemStack cassette() { return drive.cassette(); }

    public TapeDrive drive() { return drive; }

    public List<String> log() { return log; }

    private void addLog(String s) {
        log.addFirst(s);
        while (log.size() > 24) log.removeLast();
        setChanged();
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, RddController c) {
        if (!(level instanceof ServerLevel s)) return;
        c.drive.tick(s);
        if (c.ring != null && level.getGameTime() % 20 == 0) c.letGo(s);
    }

    /** The old ring comes apart into its blocks again, and anything left standing in its opening goes. */
    private void letGo(ServerLevel s) {
        BlockPos far = GateRingShape.at(ring, axis, 8, 8);
        if (!s.isLoaded(ring) || !s.isLoaded(far)) return;
        for (BlockPos q : BlockPos.betweenClosed(ring.offset(-1, -1, -1), far.offset(1, 1, 1))) {
            BlockState st = s.getBlockState(q);
            if (st.is(Rdd.RIFT)) s.removeBlock(q, false);
            else if (st.hasProperty(RddBlocks.FORMED) && st.getValue(RddBlocks.FORMED)) s.setBlock(q, st.setValue(RddBlocks.FORMED, false), Block.UPDATE_ALL);
        }
        ring = null;
        setChanged();
    }

    /** Its screen, opened from its monitor or keyboard (or the computer itself). */
    public void openDesktop(ServerPlayer p) {
        Desk.open(p, worldPosition);
        RddInstall.screens(level, worldPosition, true);
    }

    void resync() {
        if (level == null || level.isClientSide()) return;
        BlockState st = getBlockState();
        if (st.hasProperty(RddBlocks.Computer.LOADED) && st.getValue(RddBlocks.Computer.LOADED) == cassette().isEmpty())
            level.setBlock(worldPosition, st.setValue(RddBlocks.Computer.LOADED, !cassette().isEmpty()), Block.UPDATE_CLIENTS);
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        if (ring != null && level instanceof ServerLevel s) letGo(s);
        drive.drop(pos);
        super.preRemoveSideEffects(pos, state);
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        if (ring != null) {
            out.putLong("ring", ring.asLong());
            out.putString("ringAxis", axis.getName());
        }
        drive.save(out);
        out.store("log", Codec.STRING.listOf(), List.copyOf(log));
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        long r = in.getLongOr("ring", Long.MIN_VALUE);
        ring = r == Long.MIN_VALUE ? null : BlockPos.of(r);
        axis = "z".equals(in.getStringOr("ringAxis", "x")) ? Direction.Axis.Z : Direction.Axis.X;
        drive.load(in);
        log.clear();
        log.addAll(in.read("log", Codec.STRING.listOf()).orElse(List.of()));
    }

    /** The desktop with the tape burner and the cameras on it: the old computers' own, and a program on the new ones. */
    public static final class Desk {
        private static final Map<UUID, BlockPos> VIEWERS = new HashMap<>();

        /** Any computer with a tape drive. */
        static TapeDrive drive(Level l, BlockPos p) {
            if (!l.isLoaded(p)) return null;
            return l.getBlockEntity(p) instanceof RddController c ? c.drive : l.getBlockEntity(p) instanceof net.lal.backrooms.gate.GateMachine m ? m.drive() : null;
        }

        public static void open(ServerPlayer p, BlockPos at) {
            VIEWERS.put(p.getUUID(), at.immutable());
            send(p, at, true);
        }

        public static void closed(ServerPlayer p) {
            BlockPos at = VIEWERS.remove(p.getUUID());
            if (at != null && p.level().isLoaded(at) && !VIEWERS.containsValue(at)) RddInstall.screens(p.level(), at, false);
        }

        /** From its programs: the burner's burn and eject. */
        public static void command(ServerPlayer p, BlockPos at, String cmd, String arg, int value) {
            TapeDrive d = drive(p.level(), at);
            if (d == null) return;
            d.command(p, cmd, arg, value);
            send(p, at, false);
        }

        private static void send(ServerPlayer p, BlockPos at, boolean open) {
            CompoundTag t = snapshot(p.level(), at, open);
            net.lal.backrooms.momo.mind.Director.decorateSnapshot(p, t);       // what this player's screen shows that isn't so
            ServerPlayNetworking.send(p, new Rdd.Status(t));
        }

        public static CompoundTag snapshot(Level l, BlockPos at, boolean open) {
            CompoundTag t = new CompoundTag();
            t.putLong("pos", at.asLong());
            t.putBoolean("open", open);
            TapeDrive d = drive(l, at);
            if (d != null) d.describe(t);
            ListTag lg = new ListTag();
            if (l.getBlockEntity(at) instanceof RddController c) for (String s : c.log) lg.add(StringTag.valueOf(s));
            t.put("log", lg);
            ListTag cams = new ListTag();
            for (BlockPos q : Cameras.near(l, at)) cams.add(LongTag.valueOf(q.asLong()));
            t.put("cameras", cams);
            return t;
        }

        static void tick(MinecraftServer server) {
            if (VIEWERS.isEmpty() || server.getTickCount() % 5 != 0) return;
            VIEWERS.entrySet().removeIf(e -> {
                ServerPlayer p = server.getPlayerList().getPlayer(e.getKey());
                if (p == null || p.distanceToSqr(Vec3.atCenterOf(e.getValue())) > 144 || drive(p.level(), e.getValue()) == null) return true;
                send(p, e.getValue(), false);
                return false;
            });
        }

        static void clear() { VIEWERS.clear(); }
    }
}
