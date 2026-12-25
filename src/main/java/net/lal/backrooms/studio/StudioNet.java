package net.lal.backrooms.studio;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.lal.backrooms.BackroomsMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** What a player in the Studio is told about where they are: the client can't tell a carpet room from a tape room by looking. */
public final class StudioNet {
    private StudioNet() {}

    /** Not a {@link StudioMaze.Kind}: in a corridor, and nowhere the new layout knows. */
    public static final int HALL = 100, NONE = 101, RIGGING = 102;
    /** The room's lights are off; its speakers have gone quiet. {@code DEEP}: on the bottom level. */
    public static final int DARK = 1, HUSH = 2, DEEP = 4;

    /** The kind of room, how it is, and how many times the picture has torn (a count, so that one more is one tear). */
    public record Here(int kind, int flags, int tears) implements CustomPacketPayload {
        public static final Type<Here> TYPE = new Type<>(Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "studio_here"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Here> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Here::kind, ByteBufCodecs.VAR_INT, Here::flags,
                ByteBufCodecs.VAR_INT, Here::tears, Here::new);

        public Type<? extends CustomPacketPayload> type() { return TYPE; }

        public boolean is(StudioMaze.Kind k) {
            return kind == k.ordinal();
        }
    }

    /** The song: which time it is (-1: it is over), how loud in thousandths, and how far in, in ticks. */
    public record Song(int serial, int volume, int elapsed) implements CustomPacketPayload {
        public static final Type<Song> TYPE = new Type<>(Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "studio_song"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Song> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Song::serial, ByteBufCodecs.VAR_INT, Song::volume,
                ByteBufCodecs.VAR_INT, Song::elapsed, Song::new);

        public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    static void init() {
        PayloadTypeRegistry.clientboundPlay().register(Song.TYPE, Song.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(Here.TYPE, Here.CODEC);
    }
}
