package net.lal.backrooms.level1.halls;

import java.util.List;

import net.lal.backrooms.BackroomsMod;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/**
 * Something said (or written), and what can be said to it: who by (an entity, or -1), where, in whose colours, their name, the words, and the answers, each "what:words".
 */
public record Talk(int who, BlockPos at, int group, String name, String words, List<String> answers) implements CustomPacketPayload {
    public static final Type<Talk> TYPE = new Type<>(Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "talk"));
    public static final StreamCodec<RegistryFriendlyByteBuf, Talk> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Talk::who, BlockPos.STREAM_CODEC, Talk::at, ByteBufCodecs.VAR_INT, Talk::group,
            ByteBufCodecs.STRING_UTF8, Talk::name, ByteBufCodecs.STRING_UTF8, Talk::words, ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list(8)), Talk::answers, Talk::new);

    @Override
    public Type<? extends CustomPacketPayload> type() { return TYPE; }

    /** The answer. */
    public record Say(int who, BlockPos at, String what) implements CustomPacketPayload {
        public static final Type<Say> TYPE = new Type<>(Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "say"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Say> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Say::who, BlockPos.STREAM_CODEC, Say::at, ByteBufCodecs.stringUtf8(16), Say::what, Say::new);

        @Override
        public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }
}
