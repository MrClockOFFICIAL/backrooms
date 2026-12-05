package net.lal.backrooms.level1;

import net.lal.backrooms.BackroomsMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/**
 * Something a worker just did, for the players who could hear it: a kind of sound (SiteKinds) at a place; for a machine, how many ticks it
 * runs for (0 for a single sound). The client picks the take, works out how far off it is and what's in the way, and plays it.
 */
public record SitePayload(int kind, float x, float y, float z, int ticks, float intensity) implements CustomPacketPayload {
    public static final Type<SitePayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "site_sound"));
    public static final StreamCodec<RegistryFriendlyByteBuf, SitePayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, SitePayload::kind, ByteBufCodecs.FLOAT, SitePayload::x, ByteBufCodecs.FLOAT, SitePayload::y, ByteBufCodecs.FLOAT, SitePayload::z,
            ByteBufCodecs.VAR_INT, SitePayload::ticks, ByteBufCodecs.FLOAT, SitePayload::intensity, SitePayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
