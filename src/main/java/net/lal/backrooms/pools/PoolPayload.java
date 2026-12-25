package net.lal.backrooms.pools;

import net.lal.backrooms.BackroomsMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** Which poolrooms area (and level) a player's in, once a second: for its ambience; and the fog tint of the region (0: none, 1: mint); and the fog on the floor (see {@link PoolFog#at}). */
public record PoolPayload(int area, int level, int tint, int floor, int fog) implements CustomPacketPayload {
    public PoolPayload(int area, int level) {
        this(area, level, 0, 0, 0);
    }

    public static final Type<PoolPayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "poolrooms"));
    public static final StreamCodec<RegistryFriendlyByteBuf, PoolPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, PoolPayload::area, ByteBufCodecs.VAR_INT, PoolPayload::level, ByteBufCodecs.VAR_INT, PoolPayload::tint, ByteBufCodecs.VAR_INT, PoolPayload::floor, ByteBufCodecs.VAR_INT, PoolPayload::fog, PoolPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
