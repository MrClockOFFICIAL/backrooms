package net.lal.backrooms.stilllife;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.lal.backrooms.BackroomsMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** A client that meets a Still Life in a skin it hasn't got asks the server for it, so that everybody sees the same person. */
public final class StillNet {
    private StillNet() {}

    private static Identifier id(String n) { return Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, n); }

    public record SkinAsk(String id) implements CustomPacketPayload {
        public static final Type<SkinAsk> TYPE = new Type<>(StillNet.id("still_life_skin_ask"));
        public static final StreamCodec<RegistryFriendlyByteBuf, SkinAsk> CODEC = StreamCodec.composite(ByteBufCodecs.stringUtf8(200), SkinAsk::id, SkinAsk::new);
        public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    /** {@code png} is the file as it is, or nothing if there is no such skin. */
    public record SkinData(String id, int mode, byte[] png) implements CustomPacketPayload {
        public static final Type<SkinData> TYPE = new Type<>(StillNet.id("still_life_skin"));
        public static final StreamCodec<RegistryFriendlyByteBuf, SkinData> CODEC = StreamCodec.composite(ByteBufCodecs.stringUtf8(200), SkinData::id, ByteBufCodecs.VAR_INT, SkinData::mode,
                ByteBufCodecs.byteArray(StillSkins.MAX), SkinData::png, SkinData::new);
        public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    /** The folder has been looked through again: forget what was made from it. */
    public record Reloaded(int skins) implements CustomPacketPayload {
        public static final Type<Reloaded> TYPE = new Type<>(StillNet.id("still_life_reloaded"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Reloaded> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Reloaded::skins, Reloaded::new);
        public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    private static final Map<UUID, int[]> ASKED = new HashMap<>();
    /** Test hook. */
    public static volatile int sent;

    static void init() {
        PayloadTypeRegistry.serverboundPlay().register(SkinAsk.TYPE, SkinAsk.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(SkinData.TYPE, SkinData.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(Reloaded.TYPE, Reloaded.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(SkinAsk.TYPE, (m, c) -> {
            int[] n = ASKED.computeIfAbsent(c.player().getUUID(), u -> new int[2]);
            int second = c.server().getTickCount() / 20;
            if (n[0] != second) { n[0] = second; n[1] = 0; }
            if (++n[1] > 20) return;
            sent++;
            ServerPlayNetworking.send(c.player(), new SkinData(m.id, StillSkins.mode(m.id), StillSkins.bytes(m.id)));
        });
    }

    static void forget() { ASKED.clear(); }
}
