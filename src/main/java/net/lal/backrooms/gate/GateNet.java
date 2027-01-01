package net.lal.backrooms.gate;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.lal.backrooms.BackroomsMod;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;

/** What the computer's screen is told, and what it asks for. */
public final class GateNet {
    private GateNet() {}

    public record Status(CompoundTag data) implements CustomPacketPayload {
        public static final Type<Status> TYPE = new Type<>(Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "gate_status"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Status> CODEC = StreamCodec.composite(ByteBufCodecs.COMPOUND_TAG, Status::data, Status::new);

        @Override
        public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    public record Command(BlockPos pos, String what, int value) implements CustomPacketPayload {
        public static final Type<Command> TYPE = new Type<>(Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "gate_command"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Command> CODEC = StreamCodec.composite(BlockPos.STREAM_CODEC, Command::pos,
                ByteBufCodecs.stringUtf8(32), Command::what, ByteBufCodecs.VAR_INT, Command::value, Command::new);

        @Override
        public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    static void init() {
        PayloadTypeRegistry.clientboundPlay().register(Status.TYPE, Status.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(Command.TYPE, Command.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(Command.TYPE, (c, ctx) -> {
            var p = ctx.player();
            if (p.isSpectator() || p.distanceToSqr(Vec3.atCenterOf(c.pos())) > 100 || !p.level().isLoaded(c.pos())) return;
            if (p.level().getBlockEntity(c.pos()) instanceof GateMachine m) m.command(p, c.what(), c.value());
        });
    }
}
