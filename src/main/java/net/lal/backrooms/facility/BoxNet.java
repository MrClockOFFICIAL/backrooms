package net.lal.backrooms.facility;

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

/** What a keypad's screen is told, and which buttons are pressed on it; and what's to be written on a door. */
public final class BoxNet {
    private BoxNet() {}

    public record Pad(CompoundTag data) implements CustomPacketPayload {
        public static final Type<Pad> TYPE = new Type<>(Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "keypad"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Pad> CODEC = StreamCodec.composite(ByteBufCodecs.COMPOUND_TAG, Pad::data, Pad::new);

        @Override
        public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    public record Key(BlockPos pos, int key) implements CustomPacketPayload {
        public static final Type<Key> TYPE = new Type<>(Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "keypad_key"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Key> CODEC = StreamCodec.composite(BlockPos.STREAM_CODEC, Key::pos, ByteBufCodecs.VAR_INT, Key::key, Key::new);

        @Override
        public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    /** To the client: this door's words may be changed (its screen opens). Back: what they are now. */
    public record Write(BlockPos pos, String a, String b, boolean lift, boolean canLift) implements CustomPacketPayload {
        public static final Type<Write> TYPE = new Type<>(Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "door_words"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Write> CODEC = StreamCodec.composite(BlockPos.STREAM_CODEC, Write::pos, ByteBufCodecs.stringUtf8(64), Write::a,
                ByteBufCodecs.stringUtf8(64), Write::b, ByteBufCodecs.BOOL, Write::lift, ByteBufCodecs.BOOL, Write::canLift, Write::new);

        @Override
        public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    /** To the client: the card programmer's screen opens. Back: what's to be put on the card in their hand. */
    public record Card(BlockPos pos, int level, String name, String base) implements CustomPacketPayload {
        public static final Type<Card> TYPE = new Type<>(Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "keycard"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Card> CODEC = StreamCodec.composite(BlockPos.STREAM_CODEC, Card::pos, ByteBufCodecs.VAR_INT, Card::level,
                ByteBufCodecs.stringUtf8(64), Card::name, ByteBufCodecs.stringUtf8(64), Card::base, Card::new);

        @Override
        public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    /** To the client: a sign to be written on. Back: its words, a | between the lines. */
    public record Sign(BlockPos pos, String words) implements CustomPacketPayload {
        public static final Type<Sign> TYPE = new Type<>(Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "facility_sign"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Sign> CODEC = StreamCodec.composite(BlockPos.STREAM_CODEC, Sign::pos, ByteBufCodecs.stringUtf8(96), Sign::words, Sign::new);

        @Override
        public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    static void init() {
        PayloadTypeRegistry.clientboundPlay().register(Sign.TYPE, Sign.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(Sign.TYPE, Sign.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(Sign.TYPE, (w, ctx) -> {
            var p = ctx.player();
            if (p.isSpectator() || !p.mayBuild() || p.distanceToSqr(Vec3.atCenterOf(w.pos())) > 64 || !p.level().isLoaded(w.pos())) return;
            if (p.level().getBlockEntity(w.pos()) instanceof SignBlock.Entity e) e.write(w.words());
        });
        PayloadTypeRegistry.clientboundPlay().register(Card.TYPE, Card.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(Card.TYPE, Card.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(Card.TYPE, (w, ctx) -> {
            var p = ctx.player();
            if (p.isSpectator() || p.distanceToSqr(Vec3.atCenterOf(w.pos())) > 64 || !p.level().isLoaded(w.pos()) || !(p.level().getBlockState(w.pos()).getBlock() instanceof CardProgrammer)) return;
            Keycard.write(p, w);
        });
        PayloadTypeRegistry.clientboundPlay().register(Pad.TYPE, Pad.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(Write.TYPE, Write.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(Key.TYPE, Key.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(Write.TYPE, Write.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(Key.TYPE, (k, ctx) -> {
            var p = ctx.player();
            if (p.isSpectator() || p.distanceToSqr(Vec3.atCenterOf(k.pos())) > 64 || !p.level().isLoaded(k.pos())) return;
            if (p.level().getBlockEntity(k.pos()) instanceof KeypadEntity e) e.press(p, k.key());
            else if (p.level().getBlockEntity(k.pos()) instanceof ReaderEntity r) r.set(p, k.key());
        });
        ServerPlayNetworking.registerGlobalReceiver(Write.TYPE, (w, ctx) -> {
            var p = ctx.player();
            if (p.isSpectator() || p.distanceToSqr(Vec3.atCenterOf(w.pos())) > 144 || !p.level().isLoaded(w.pos())) return;
            if (p.level().getBlockEntity(w.pos()) instanceof DoorEntity d && d.mayWrite(p)) d.write(w.a(), w.b(), w.lift());
        });
    }
}
