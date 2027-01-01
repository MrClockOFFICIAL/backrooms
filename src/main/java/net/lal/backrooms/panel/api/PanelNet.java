package net.lal.backrooms.panel.api;

import net.lal.backrooms.BackroomsMod;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** The three messages the in-game panel is made of. Everything else is in what they carry: see {@code docs/admin_panel/api.md}. */
public final class PanelNet {
    /** Goes up when a message changes in a way an older panel wouldn't understand. */
    public static final int VERSION = 1;

    private PanelNet() {}

    /** A request: {@code id} comes back with the answer. */
    public record Ask(int version, int id, String op, CompoundTag args) implements CustomPacketPayload {
        public static final Type<Ask> TYPE = new Type<>(Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "panel_ask"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Ask> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Ask::version, ByteBufCodecs.VAR_INT, Ask::id,
                ByteBufCodecs.stringUtf8(48), Ask::op, ByteBufCodecs.COMPOUND_TAG, Ask::args, Ask::new);

        @Override
        public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    /** The answer to one: {@code error} is empty if it went well. */
    public record Answer(int id, String error, CompoundTag data) implements CustomPacketPayload {
        public static final Type<Answer> TYPE = new Type<>(Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "panel_answer"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Answer> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Answer::id, ByteBufCodecs.stringUtf8(256), Answer::error,
                ByteBufCodecs.TRUSTED_COMPOUND_TAG, Answer::data, Answer::new);

        @Override
        public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    /** Something nobody asked for just then: live markers, or "open the panel". */
    public record Push(String topic, CompoundTag data) implements CustomPacketPayload {
        public static final Type<Push> TYPE = new Type<>(Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "panel_push"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Push> CODEC = StreamCodec.composite(ByteBufCodecs.stringUtf8(48), Push::topic, ByteBufCodecs.TRUSTED_COMPOUND_TAG, Push::data, Push::new);

        @Override
        public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }
}
