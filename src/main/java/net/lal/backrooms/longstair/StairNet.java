package net.lal.backrooms.longstair;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.lal.backrooms.BackroomsMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** What the server tells each player about the column they're in. */
public final class StairNet {
    private StairNet() {}

    /** Where the column's middle is, and the number its step 0 has. */
    public record Where(int x, int z, int lap, long n) implements CustomPacketPayload {
        public static final Type<Where> TYPE = new Type<>(Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "stair_where"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Where> CODEC = StreamCodec.of((b, s) -> { b.writeInt(s.x); b.writeInt(s.z); b.writeInt(s.lap); b.writeLong(s.n); }, b -> new Where(b.readInt(), b.readInt(), b.readInt(), b.readLong()));

        public Num base() { return new Num(lap, n); }

        @Override
        public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    /** A ride in a lift: 1 on the way (from a number to a number, since when, for how long), 2 the light is out, 0 it's over. (3 isn't a ride: mist closes in, because you're about to be moved to another shaft; 4 is a long fall, that ends in so many ticks; 5 is that it's over.) */
    public record Ride(int phase, Num from, Num to, long start, int ticks) implements CustomPacketPayload {
        public static final Type<Ride> TYPE = new Type<>(Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "stair_ride"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Ride> CODEC = StreamCodec.of((b, s) -> {
            b.writeByte(s.phase); b.writeInt(s.from.lap()); b.writeLong(s.from.n()); b.writeInt(s.to.lap()); b.writeLong(s.to.n()); b.writeLong(s.start); b.writeInt(s.ticks);
        }, b -> new Ride(b.readByte(), new Num(b.readInt(), b.readLong()), new Num(b.readInt(), b.readLong()), b.readLong(), b.readInt()));

        @Override
        public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    public static void init() {
        PayloadTypeRegistry.clientboundPlay().register(Ride.TYPE, Ride.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(Where.TYPE, Where.CODEC);
    }
}
