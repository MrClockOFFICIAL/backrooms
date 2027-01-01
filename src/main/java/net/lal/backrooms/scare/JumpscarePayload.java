package net.lal.backrooms.scare;

import java.util.UUID;

import net.lal.backrooms.BackroomsMod;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/**
 * Sent to a player as they're killed by one of the backrooms' creatures: which kind (entity type id, and its kind/variant), and which one it is:
 * its number in the world, who it is (some look different by that), where it stood; and what it was wearing, if they differ by that.
 */
public record JumpscarePayload(String entity, int variant, int id, UUID who, double x, double y, double z, String look, int seed) implements CustomPacketPayload {
    public static final Type<JumpscarePayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "death_jumpscare"));
    public static final StreamCodec<RegistryFriendlyByteBuf, JumpscarePayload> CODEC = StreamCodec.of((b, p) -> {
        b.writeUtf(p.entity);
        b.writeVarInt(p.variant);
        b.writeVarInt(p.id);
        UUIDUtil.STREAM_CODEC.encode(b, p.who);
        b.writeDouble(p.x);
        b.writeDouble(p.y);
        b.writeDouble(p.z);
        b.writeUtf(p.look);
        b.writeVarInt(p.seed);
    }, b -> new JumpscarePayload(b.readUtf(), b.readVarInt(), b.readVarInt(), UUIDUtil.STREAM_CODEC.decode(b), b.readDouble(), b.readDouble(), b.readDouble(), b.readUtf(), b.readVarInt()));

    /** Nobody in particular (a test). */
    public JumpscarePayload(String entity, int variant) { this(entity, variant, -1, new UUID(0, 0), 0, 0, 0, "", 0); }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
