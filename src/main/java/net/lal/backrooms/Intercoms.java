package net.lal.backrooms;

import java.util.ArrayList;
import java.util.List;

import com.mojang.serialization.Codec;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.lal.backrooms.level94.DecorBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

/**
 * Level 0's intercom speakers: about ten to a section, high on the walls. They're all on one line, like a
 * building's PA: the same track plays through every one of them at once, the tracks in random order with a
 * pause of twenty seconds to a minute between. Anywhere in Level 0 you can hear it; near a speaker it's clear,
 * and the further you get from one the quieter it gets, until it's only a whisper.
 */
public final class Intercoms {
    private Intercoms() {}

    /** The tracks, and how long each is (in ticks). */
    public static final String[] TRACKS = {"all_that_follows_is_true", "furnished_dead_end", "old_home_not_yet_built", "still_life",
            "sealed_away", "furniture_lament", "pipes", "childishly_fresh_eyes", "heavenly_windows", "into_each_others_eyes", "warm_nights"};
    public static final int[] LENGTH = {4240, 2575, 6645, 3153, 2795, 5168, 3625, 3566, 4011, 5519, 1961};
    /**
     * How likely each is to be picked next. Furnished Dead End is out for now (kept, but never played); Pipes is rare: 1 pick in 30
     * (8 against 29 for each of the other eight).
     */
    public static final int[] WEIGHT = {29, 0, 29, 29, 29, 29, 8, 29, 29, 29, 29};
    public static final SoundEvent[] MUSIC = new SoundEvent[TRACKS.length];
    public static final SoundEvent CHIME;

    static {
        for (int i = 0; i < TRACKS.length; i++) MUSIC[i] = sound("music.backrooms.intercom." + TRACKS[i]);
        CHIME = sound("block.backrooms.intercom.chime");
    }

    /** A track, by weight. */
    static int pick(RandomSource r) {
        int sum = 0;
        for (int w : WEIGHT) sum += w;
        int x = r.nextInt(sum);
        for (int i = 0; i < WEIGHT.length; i++) {
            x -= WEIGHT[i];
            if (x < 0) return i;
        }
        return 0;
    }

    private static SoundEvent sound(String path) {
        Identifier id = Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, path);
        return Registry.register(BuiltInRegistries.SOUND_EVENT, id, SoundEvent.createVariableRangeEvent(id));
    }

    /** A PA speaker: a beige box with a grille, bolted high on the wall. */
    public static final Block SPEAKER = BackroomsMod.register("intercom_speaker", p -> new DecorBlock(p, 3, 4, 12, 13, 12, 16),
            BackroomsMod.indestructible(MapColor.SAND, SoundType.METAL).noOcclusion());

    // ------------------------------------------------------------------ what's playing

    /** For a player in Level 0, twice a second: the track (-1 between them), which time round it is (a new one starts a new play), how loud, and how far into it the broadcast is (ticks), so anyone tuning in mid-song hears it from the same point as everyone else. */
    public record Payload(int track, int serial, float volume, int elapsed) implements CustomPacketPayload {
        public static final Type<Payload> TYPE = new Type<>(Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "intercom"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Payload> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, Payload::track, ByteBufCodecs.VAR_INT, Payload::serial, ByteBufCodecs.FLOAT, Payload::volume,
                ByteBufCodecs.VAR_INT, Payload::elapsed, Payload::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    private static int track = -1, serial, last = -1;
    private static long until = -1, started;
    /** The quietest it gets (far from any speaker), and how far out it fades to that. */
    public static final float WHISPER = 0.05f;
    public static final double FADE = 72;
    /** Test hook. */
    public static float lastVolume = -1;

    public static long elapsed(MinecraftServer server) {
        return server.overworld().getGameTime() - started;
    }

    public static int track() {
        return track;
    }

    public static void tick(MinecraftServer server) {
        ServerLevel L0 = Level0Dimension.level(server);
        if (L0 == null) return;
        long now = server.overworld().getGameTime();
        RandomSource r = L0.getRandom();
        if (until < 0) until = now + 200;                                     // a moment's quiet first
        if (now >= until) {
            if (track < 0) {                                                  // the next track, never the same one twice running
                int t;
                do t = pick(r); while (t == last);
                track = last = t;
                serial++;
                started = now;
                until = now + LENGTH[t] + 20;
            } else {
                track = -1;
                until = now + 400 + r.nextInt(801);                           // 20 s to a minute of hum
            }
        }
        if (now % 10 != 0) return;
        Data d = Data.get(L0);
        for (ServerPlayer p : L0.players()) {
            float v = volumeAt(d, p.blockPosition());
            lastVolume = v;
            if (net.lal.backrooms.cassette.Broadcasts.paOverridden(p) || net.lal.backrooms.shop.EndShops.inside(L0, p.blockPosition()) != null) {   // a tape's on the PA here instead; or The End Is Near, which has its own music [ANSWER 24 Dec]
                ServerPlayNetworking.send(p, new Payload(-1, serial, 0, 0));
                continue;
            }
            ServerPlayNetworking.send(p, new Payload(track, serial, v, track < 0 ? 0 : (int) (now - started)));
        }
    }

    /** Full volume within a few blocks of a speaker, fading with distance to a whisper. */
    public static float volumeAt(Data d, BlockPos at) {
        double best = Double.MAX_VALUE;
        for (long l : d.speakers) {
            BlockPos q = BlockPos.of(l);
            double dx = q.getX() - at.getX(), dz = q.getZ() - at.getZ(), dy = (q.getY() - at.getY()) * 2.5;   // a floor away is further than it looks
            best = Math.min(best, dx * dx + dy * dy + dz * dz);
        }
        double dist = Math.sqrt(best);
        double k = Math.max(0, Math.min(1, 1 - (dist - 4) / FADE));
        return (float) (WHISPER + (1 - WHISPER) * Math.pow(k, 1.6));
    }

    /** Skips to the next track now (tests, and /backrooms intercom). */
    public static void next(MinecraftServer server) {
        track = -1;
        until = server.overworld().getGameTime();
    }

    // ------------------------------------------------------------------ putting them up

    /** Puts about ten speakers on this section's walls, three blocks up (under the ceiling), where there's room in front. */
    public static int place(ServerLevel level, BlockPos origin, int size, int floorY, java.util.Random r, int flags) {
        return place(level, origin, size, floorY, r, flags, q -> false);
    }

    /** ... {@code bare}: spots to leave without one; they still use up a speaker, so there really are fewer. */
    public static int place(ServerLevel level, BlockPos origin, int size, int floorY, java.util.Random r, int flags, java.util.function.Predicate<BlockPos> bare) {
        Data d = Data.get(level);
        int want = 8 + r.nextInt(5), put = 0;
        List<BlockPos> placed = new ArrayList<>();
        for (int t = 0; t < want * 60 && put < want; t++) {
            BlockPos q = new BlockPos(origin.getX() + 2 + r.nextInt(size - 4), floorY + 2, origin.getZ() + 2 + r.nextInt(size - 4));
            if (!level.getBlockState(q).isAir() || !level.getBlockState(q.above()).isAir() && !level.getBlockState(q.above()).is(BackroomsMod.LEVEL0_CEILING_TILE)
                    && !level.getBlockState(q.above()).is(BackroomsMod.LEVEL0_LIGHT)) continue;
            if (placed.stream().anyMatch(o -> o.distManhattan(q) < 30)) continue;
            for (Direction dir : Direction.Plane.HORIZONTAL) {
                Block wall = level.getBlockState(q.relative(dir)).getBlock();
                if (!BackroomsMod.WALLPAPERS.contains(wall) && !BackroomsMod.CROWNS.contains(wall)) continue;
                if (bare.test(q)) { want--; break; }
                level.setBlock(q, SPEAKER.defaultBlockState().setValue(DecorBlock.FACING, dir.getOpposite()), flags);
                placed.add(q);
                d.add(q);
                put++;
                break;
            }
        }
        return put;
    }

    /** A tape panel out in the open, too far from any speaker to hear what's put in it, gets one of its own just above. */
    public static void near(ServerLevel level, BlockPos panel, Direction facing, int flags) {
        Data d = Data.get(level);
        BlockPos q = panel.above();
        Block wall = level.getBlockState(q.relative(facing.getOpposite())).getBlock();
        if (volumeAt(d, panel) >= 0.3f || !level.getBlockState(q).isAir() || !BackroomsMod.WALLPAPERS.contains(wall) && !BackroomsMod.CROWNS.contains(wall)) return;
        level.setBlock(q, SPEAKER.defaultBlockState().setValue(DecorBlock.FACING, facing), flags);
        d.add(q);
    }

    /** Where every speaker in Level 0 is. */
    public static class Data extends SavedData {
        private static final Codec<Data> CODEC = Codec.LONG.listOf().xmap(Data::new, d -> d.speakers);
        public static final SavedDataType<Data> TYPE = new SavedDataType<>(Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "intercoms"), Data::new, CODEC, null);
        final List<Long> speakers;

        public Data() {
            this(new ArrayList<>());
        }

        private Data(List<Long> l) {
            speakers = new ArrayList<>(l);
        }

        public static Data get(ServerLevel L) {
            return L.getDataStorage().computeIfAbsent(TYPE);
        }

        public void add(BlockPos p) {
            speakers.add(p.asLong());
            setDirty();
        }

        public int count() {
            return speakers.size();
        }

        public BlockPos first() {
            return speakers.isEmpty() ? null : BlockPos.of(speakers.getFirst());
        }
    }

    public static void clear() {
        track = -1;
        until = -1;
        last = -1;
    }

    public static void init() {
        PayloadTypeRegistry.clientboundPlay().register(Payload.TYPE, Payload.CODEC);
    }
}
