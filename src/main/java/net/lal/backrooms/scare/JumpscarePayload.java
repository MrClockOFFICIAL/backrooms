package net.lal.backrooms.scare;

import net.lal.backrooms.BackroomsMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** Sent to a player as they're killed by one of the backrooms' creatures: which one (entity type id, and its kind/variant). */
public record JumpscarePayload(String entity, int variant) implements CustomPacketPayload {
    public static final Type<JumpscarePayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "death_jumpscare"));
    public static final StreamCodec<RegistryFriendlyByteBuf, JumpscarePayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, JumpscarePayload::entity, ByteBufCodecs.VAR_INT, JumpscarePayload::variant, JumpscarePayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
