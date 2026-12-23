package net.lal.backrooms.momo.phone;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.lal.backrooms.BackroomsMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;

/** Small things her phone side shows on one player's screen: a held phone shaking on silent, whether she is typing, and whether the phone is on silent. */
public record PhoneFx(String what, int value) implements CustomPacketPayload {
    public static final Type<PhoneFx> TYPE = new Type<>(Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "momo_phone_fx"));
    public static final StreamCodec<RegistryFriendlyByteBuf, PhoneFx> CODEC = StreamCodec.composite(ByteBufCodecs.STRING_UTF8, PhoneFx::what, ByteBufCodecs.VAR_INT, PhoneFx::value, PhoneFx::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    static void register() {
        PayloadTypeRegistry.clientboundPlay().register(TYPE, CODEC);
        PayloadTypeRegistry.serverboundPlay().register(TYPE, CODEC);
        ServerPlayNetworking.registerGlobalReceiver(TYPE, (f, ctx) -> {
            if (f.what().equals("open")) PhoneTyping.opened(ctx.player());                     // her chat is on their screen
        });
    }

    /** Test hook: the last one sent. */
    static volatile String last = "";

    static void send(ServerPlayer p, String what, int value) {
        last = what + "=" + value;
        if (ServerPlayNetworking.canSend(p, TYPE)) ServerPlayNetworking.send(p, new PhoneFx(what, value));
    }
}
