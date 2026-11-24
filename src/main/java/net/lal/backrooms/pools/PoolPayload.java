package net.lal.backrooms.pools;

import net.lal.backrooms.BackroomsMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** Which poolrooms area (and level) a player's in, once a second: for its ambience. */
public record PoolPayload(int area, int level) implements CustomPacketPayload {
    public static final Type<PoolPayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "poolrooms"));
    public static final StreamCodec<RegistryFriendlyByteBuf, PoolPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, PoolPayload::area, ByteBufCodecs.VAR_INT, PoolPayload::level, PoolPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
