package net.lal.backrooms.scare;

import net.lal.backrooms.BackroomsMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** A player's own game tells the server they've just seen something that isn't there: only their game knows. */
public record SawPayload() implements CustomPacketPayload {
    public static final Type<SawPayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "saw_something"));
    public static final StreamCodec<RegistryFriendlyByteBuf, SawPayload> CODEC = StreamCodec.unit(new SawPayload());

    @Override
    public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
