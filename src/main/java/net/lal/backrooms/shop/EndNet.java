package net.lal.backrooms.shop;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.lal.backrooms.BackroomsMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** What the server tells each player about the shop they're in or near. */
public final class EndNet {
    private EndNet() {}

    /** The section and floor of it; ticks until closing; 0 open, 1 the lights are going, 2 closed; what THIS player reads on the sign, which of its letters hangs crooked (-1 none), and which has fallen (-1 none, -2 - k: k has been picked up); and where THE END is. */
    public record State(int tx, int tz, int y0, int left, int phase, String sign, int crooked, int fallen, long end) implements CustomPacketPayload {
        public static final Type<State> TYPE = new Type<>(Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "shop_state"));
        public static final StreamCodec<RegistryFriendlyByteBuf, State> CODEC = StreamCodec.of((b, s) -> {
            b.writeVarInt(s.tx); b.writeVarInt(s.tz); b.writeVarInt(s.y0); b.writeVarInt(s.left); b.writeVarInt(s.phase); b.writeUtf(s.sign, 64); b.writeVarInt(s.crooked); b.writeVarInt(s.fallen); b.writeLong(s.end);
        }, b -> new State(b.readVarInt(), b.readVarInt(), b.readVarInt(), b.readVarInt(), b.readVarInt(), b.readUtf(64), b.readVarInt(), b.readVarInt(), b.readLong()));

        @Override
        public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    /** An announcement, by its number (EndShops.LINES). */
    public record Say(int line) implements CustomPacketPayload {
        public static final Type<Say> TYPE = new Type<>(Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "shop_say"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Say> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Say::line, Say::new);

        @Override
        public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    public static void init() {
        PayloadTypeRegistry.clientboundPlay().register(State.TYPE, State.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(Say.TYPE, Say.CODEC);
    }
}
