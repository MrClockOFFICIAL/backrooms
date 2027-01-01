package net.lal.backrooms.scare;

import net.lal.backrooms.BackroomsMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;

/** Sent to everyone who can see a player as a creature kills them: what did it, and where the player's eyes were and looked. */
public record KillSeenPayload(JumpscarePayload what, double x, double y, double z, float yaw, float pitch, float tall) implements CustomPacketPayload {
    public static final Type<KillSeenPayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "kill_seen"));
    public static final StreamCodec<RegistryFriendlyByteBuf, KillSeenPayload> CODEC = StreamCodec.of((b, p) -> {
        JumpscarePayload.CODEC.encode(b, p.what);
        b.writeDouble(p.x);
        b.writeDouble(p.y);
        b.writeDouble(p.z);
        b.writeFloat(p.yaw);
        b.writeFloat(p.pitch);
        b.writeFloat(p.tall);
    }, b -> new KillSeenPayload(JumpscarePayload.CODEC.decode(b), b.readDouble(), b.readDouble(), b.readDouble(), b.readFloat(), b.readFloat(), b.readFloat()));

    public Vec3 eye() { return new Vec3(x, y, z); }

    @Override
    public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
