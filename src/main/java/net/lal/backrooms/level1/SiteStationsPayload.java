package net.lal.backrooms.level1;

import java.util.List;

import net.lal.backrooms.BackroomsMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** The construction site's stations round one player (every cell of the Ouroboros Sector within a cell's reach of them), now and then. */
public record SiteStationsPayload(List<SiteStation> stations) implements CustomPacketPayload {
    public static final Type<SiteStationsPayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "site_stations"));
    public static final StreamCodec<RegistryFriendlyByteBuf, SiteStationsPayload> CODEC = StreamCodec.composite(
            SiteStation.CODEC.apply(ByteBufCodecs.list(512)), SiteStationsPayload::stations, SiteStationsPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
