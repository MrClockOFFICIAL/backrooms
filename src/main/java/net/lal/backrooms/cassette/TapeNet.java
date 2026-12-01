package net.lal.backrooms.cassette;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.rdd.RddController;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;

/**
 * The cassettes on the wire: the research computer's commands, and tapes playing (which tape, from how far in, how loud, and
 * through what: your own Walkman, someone else's, or Level 0's PA). Audio files are sent to players in pieces, once, the first time
 * they hear them; they keep them after that.
 */
public final class TapeNet {
    private TapeNet() {}

    static Identifier id(String p) {
        return Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, p);
    }

    static SoundEvent sound(String path) {
        Identifier i = id(path);
        return Registry.register(BuiltInRegistries.SOUND_EVENT, i, SoundEvent.createVariableRangeEvent(i));
    }

    public static final SoundEvent INSERT = sound("item.backrooms.cassette.insert"), EJECT = sound("item.backrooms.cassette.eject"),
            WHIR = sound("block.backrooms.computer.burn"), DONE = sound("block.backrooms.computer.burn_done"),
            CLICK = sound("item.backrooms.walkman.click"), TAPE = sound("music.backrooms.tape");

    /** The computer's programs, to the server: a command for the machine at pos. */
    public record Command(BlockPos pos, String cmd, String arg, int value) implements CustomPacketPayload {
        public static final Type<Command> TYPE = new Type<>(id("rdd_command"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Command> CODEC = StreamCodec.composite(BlockPos.STREAM_CODEC, Command::pos,
                ByteBufCodecs.stringUtf8(32), Command::cmd, ByteBufCodecs.stringUtf8(600), Command::arg, ByteBufCodecs.VAR_INT, Command::value, Command::new);

        public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    /** Modes: 0 your own Walkman, 1 someone else's (heard from them), 2 the PA. */
    public static final int OWN = 0, NEARBY = 1, PA = 2;

    /** Start hearing a tape: key names this playback; offset is how far in it is now (ticks). */
    public record Play(String key, Cassettes.Tape tape, int offset, int mode, int entity, float volume) implements CustomPacketPayload {
        public static final Type<Play> TYPE = new Type<>(id("tape_play"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Play> CODEC = StreamCodec.composite(ByteBufCodecs.STRING_UTF8, Play::key,
                Cassettes.Tape.STREAM, Play::tape, ByteBufCodecs.VAR_INT, Play::offset, ByteBufCodecs.VAR_INT, Play::mode,
                ByteBufCodecs.VAR_INT, Play::entity, ByteBufCodecs.FLOAT, Play::volume, Play::new);

        public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    /** How loud a playback is now (0 to stop hearing it). */
    public record Volume(String key, float volume) implements CustomPacketPayload {
        public static final Type<Volume> TYPE = new Type<>(id("tape_volume"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Volume> CODEC = StreamCodec.composite(ByteBufCodecs.STRING_UTF8, Volume::key,
                ByteBufCodecs.FLOAT, Volume::volume, Volume::new);

        public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    /** A player asking for an audio file it hasn't got. */
    public record Request(String hash) implements CustomPacketPayload {
        public static final Type<Request> TYPE = new Type<>(id("tape_request"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Request> CODEC = StreamCodec.composite(ByteBufCodecs.STRING_UTF8, Request::hash, Request::new);

        public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    /** A piece of an audio file. */
    public record Chunk(String hash, int index, int total, byte[] data) implements CustomPacketPayload {
        public static final Type<Chunk> TYPE = new Type<>(id("tape_chunk"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Chunk> CODEC = StreamCodec.composite(ByteBufCodecs.STRING_UTF8, Chunk::hash,
                ByteBufCodecs.VAR_INT, Chunk::index, ByteBufCodecs.VAR_INT, Chunk::total, ByteBufCodecs.byteArray(CHUNK + 16), Chunk::data, Chunk::new);

        public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    public static final int CHUNK = 30000;
    /** Pieces waiting to go out, per player (a few each tick, so nothing floods). */
    private static final Map<UUID, ArrayDeque<Chunk>> OUT = new HashMap<>();
    /** Test hook: files sent. */
    public static int sent;

    static void queue(ServerPlayer p, String hash) {
        CassetteLibrary.Entry e = CassetteLibrary.byHash(hash);
        if (e == null) return;
        ArrayDeque<Chunk> q = OUT.computeIfAbsent(p.getUUID(), k -> new ArrayDeque<>());
        if (q.stream().anyMatch(c -> c.hash().equals(hash))) return;
        try {
            byte[] all = CassetteLibrary.read(e);
            int total = (all.length + CHUNK - 1) / CHUNK;
            for (int i = 0; i < total; i++)
                q.add(new Chunk(hash, i, total, java.util.Arrays.copyOfRange(all, i * CHUNK, Math.min(all.length, (i + 1) * CHUNK))));
            sent++;
        } catch (java.io.IOException ex) {
            BackroomsMod.LOGGER.warn("Couldn't read cassette file {}: {}", e.path(), ex.toString());
        }
    }

    static void tick(MinecraftServer server) {
        OUT.entrySet().removeIf(en -> {
            ServerPlayer p = server.getPlayerList().getPlayer(en.getKey());
            if (p == null) return true;
            for (int k = 0; k < 6 && !en.getValue().isEmpty(); k++) ServerPlayNetworking.send(p, en.getValue().poll());
            return en.getValue().isEmpty();
        });
    }

    public static void init() {
        PayloadTypeRegistry.serverboundPlay().register(Command.TYPE, Command.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(Request.TYPE, Request.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(Play.TYPE, Play.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(Volume.TYPE, Volume.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(Chunk.TYPE, Chunk.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(Command.TYPE, (c, ctx) -> {
            ServerPlayer p = ctx.player();
            if (!(p.level() instanceof ServerLevel s) || p.distanceToSqr(net.minecraft.world.phys.Vec3.atCenterOf(c.pos())) > 144) return;
            if (s.getBlockEntity(c.pos()) instanceof RddController rc) rc.command(p, c.cmd(), c.arg(), c.value());
        });
        ServerPlayNetworking.registerGlobalReceiver(Request.TYPE, (r, ctx) -> queue(ctx.player(), r.hash()));
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.END_SERVER_TICK.register(TapeNet::tick);
    }

    public static void clear() {
        OUT.clear();
    }
}
