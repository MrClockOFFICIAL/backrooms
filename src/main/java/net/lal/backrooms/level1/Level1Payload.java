package net.lal.backrooms.level1;

import net.lal.backrooms.BackroomsMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** Level 1's state, for one player, twice a second: their thirst, the temperature, how thick the fog is (0-1), whether the lights are out, and which sector they're in (0 garage, 1 Gild, 2 Gothic, 3 Ouroboros, 4 Fabled, 5 the Garden), and where in it (0 anywhere, 1 a settlement, 2 the Corridors). */
public record Level1Payload(float thirst, float temperature, float fog, boolean blackout, int sector, int place) implements CustomPacketPayload {
    public static final Type<Level1Payload> TYPE = new Type<>(Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "level1"));
    public static final StreamCodec<RegistryFriendlyByteBuf, Level1Payload> CODEC = StreamCodec.composite(
            ByteBufCodecs.FLOAT, Level1Payload::thirst, ByteBufCodecs.FLOAT, Level1Payload::temperature, ByteBufCodecs.FLOAT, Level1Payload::fog,
            ByteBufCodecs.BOOL, Level1Payload::blackout, ByteBufCodecs.VAR_INT, Level1Payload::sector, ByteBufCodecs.VAR_INT, Level1Payload::place, Level1Payload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
