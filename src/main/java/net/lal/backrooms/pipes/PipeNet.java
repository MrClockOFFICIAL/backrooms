package net.lal.backrooms.pipes;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.lal.backrooms.BackroomsMod;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** What Pipe Dreams' server side tells a player's game. */
public final class PipeNet {
    private PipeNet() {}

    /** You're about to be moved to a place that looks just the same: keep the picture on the screen until it's there. */
    public record Hold() implements CustomPacketPayload {
        public static final Type<Hold> TYPE = new Type<>(Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "pipe_hold"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Hold> CODEC = StreamCodec.unit(new Hold());

        @Override
        public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    /** What's round you, for the sound: the kind of tunnel (Maze.Kind), whether the power's out, how near a boiler and a pump are, 0 to 100. Sent when it changes. */
    public record Here(int kind, boolean out, int boiler, int pump) implements CustomPacketPayload {
        public static final Type<Here> TYPE = new Type<>(Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "pipe_here"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Here> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Here::kind, ByteBufCodecs.BOOL, Here::out, ByteBufCodecs.VAR_INT, Here::boiler, ByteBufCodecs.VAR_INT, Here::pump, Here::new);

        @Override
        public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    private static final Map<UUID, Here> LAST = new HashMap<>();

    static void tick(ServerLevel L) {
        if (L.getGameTime() % 10 != 0) return;
        LAST.keySet().removeIf(id -> L.getPlayerByUUID(id) == null);
        for (ServerPlayer p : L.players()) {
            BlockPos at = p.blockPosition();
            Maze.Plan plan = Maze.at(L.getSeed(), at.getX(), at.getZ(), Maze.depthAt(at.getY()));
            int c = plan.at(at.getX(), at.getZ());
            int in = -1;
            for (Rooms.Room r : plan.rooms) if (r.u(at.getX()) >= 0 && r.u(at.getX()) <= 4 && r.v(at.getZ()) >= -1 && r.v(at.getZ()) <= 4) in = r.off().kind().ordinal();       // (a room hears the tunnel it's off)
            Here was = LAST.get(p.getUUID()), h = new Here(c != 0 ? plan.kindOf(c).ordinal() : in >= 0 ? in : was != null ? was.kind : 0, Dangers.out(L, at), Math.round(20 * Rooms.near(L, at, Rooms.What.BOILER)) * 5, Math.round(20 * Rooms.near(L, at, Rooms.What.PUMP)) * 5);
            if (!h.equals(was)) { LAST.put(p.getUUID(), h); ServerPlayNetworking.send(p, h); }
        }
    }

    static void clear() { LAST.clear(); }

    static void init() {
        PayloadTypeRegistry.clientboundPlay().register(Hold.TYPE, Hold.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(Here.TYPE, Here.CODEC);
    }
}
