package net.lal.backrooms.potholes;

import net.lal.backrooms.BackroomsMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/**
 * The dust storm, as one player sees it, sent a couple of times a second while they're in the Potholes:
 * the phase (0 none, 1 warning, 2 rolling), how far the front of the dust is from them (positive:
 * still coming; negative: they're in it), which way it's travelling, and whether they're sheltered.
 */
public record StormPayload(int phase, float distance, float dirX, float dirZ, boolean sheltered) implements CustomPacketPayload {
    public static final Type<StormPayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "dust_storm"));
    public static final StreamCodec<RegistryFriendlyByteBuf, StormPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, StormPayload::phase, ByteBufCodecs.FLOAT, StormPayload::distance, ByteBufCodecs.FLOAT, StormPayload::dirX,
            ByteBufCodecs.FLOAT, StormPayload::dirZ, ByteBufCodecs.BOOL, StormPayload::sheltered, StormPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
