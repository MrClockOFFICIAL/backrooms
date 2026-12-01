package net.lal.backrooms.momo.mind;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.lal.backrooms.BackroomsMod;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** Something for one player's client to perceive (a sound from nowhere, a door that isn't open, a silence, a friend who isn't there). */
public final class Perception {
    private Perception() {}

    public record Payload(CompoundTag data) implements CustomPacketPayload {
        public static final Type<Payload> TYPE = new Type<>(Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "perception"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Payload> CODEC = StreamCodec.composite(ByteBufCodecs.COMPOUND_TAG, Payload::data, Payload::new);

        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** What /momo debug shows an operator, sent to them while it's on. */
    public record Debug(CompoundTag data) implements CustomPacketPayload {
        public static final Type<Debug> TYPE = new Type<>(Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "momo_debug"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Debug> CODEC = StreamCodec.composite(ByteBufCodecs.COMPOUND_TAG, Debug::data, Debug::new);

        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public static void init() {
        PayloadTypeRegistry.clientboundPlay().register(Payload.TYPE, Payload.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(Debug.TYPE, Debug.CODEC);
    }
}
