package net.lal.backrooms.level1;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/** A spot on the construction site where work goes on (or a machine hums), by a fixed id: its type (SiteKinds.ST_*) and where it is. */
public record SiteStation(int id, int type, int x, int y, int z) {
    public static final StreamCodec<RegistryFriendlyByteBuf, SiteStation> CODEC = StreamCodec.composite(
            ByteBufCodecs.INT, SiteStation::id, ByteBufCodecs.VAR_INT, SiteStation::type, ByteBufCodecs.INT, SiteStation::x,
            ByteBufCodecs.VAR_INT, SiteStation::y, ByteBufCodecs.INT, SiteStation::z, SiteStation::new);
}
