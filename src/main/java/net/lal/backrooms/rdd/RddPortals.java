package net.lal.backrooms.rdd;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.lal.backrooms.BackroomsDims;
import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.Level0Dimension;
import net.lal.backrooms.Rifts;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

/**
 * The rifts the device opens, kept with the world. Each is a pair: the sheet in a machine's opening and the narrow tear at the far
 * end, at the matching place (the overworld's x and z divided by 12 in Level 0; Level 0's times 12 in the overworld). Anyone can use
 * any of them, either way, until it closes; then both ends go and the record is dropped.
 */
public final class RddPortals {
    private RddPortals() {}

    public static final int SCALE = Rifts.SCALE;

    public record Portal(long id, String fromDim, BlockPos from, Direction.Axis fromAxis, String toDim, BlockPos to, Direction.Axis toAxis,
                         int tier, long opened, long closes, BlockPos machine) {
        static final Codec<Portal> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.LONG.fieldOf("id").forGetter(Portal::id),
                Codec.STRING.fieldOf("from_dim").forGetter(Portal::fromDim),
                BlockPos.CODEC.fieldOf("from").forGetter(Portal::from),
                Direction.Axis.CODEC.fieldOf("from_axis").forGetter(Portal::fromAxis),
                Codec.STRING.fieldOf("to_dim").forGetter(Portal::toDim),
                BlockPos.CODEC.fieldOf("to").forGetter(Portal::to),
                Direction.Axis.CODEC.fieldOf("to_axis").forGetter(Portal::toAxis),
                Codec.INT.fieldOf("tier").forGetter(Portal::tier),
                Codec.LONG.fieldOf("opened").forGetter(Portal::opened),
                Codec.LONG.fieldOf("closes").forGetter(Portal::closes),
                BlockPos.CODEC.fieldOf("machine").forGetter(Portal::machine)).apply(i, Portal::new));

        /** The ring's opening, at the machine ({@code from} is the ring's corner). */
        public List<BlockPos> fromBlocks() {
            return RddMultiblock.openingCells(from, fromAxis);
        }

        /** The far end's (1 x 3). */
        public List<BlockPos> toBlocks() {
            return List.of(to, to.above(), to.above(2));
        }

        public ResourceKey<Level> fromKey() {
            return ResourceKey.create(Registries.DIMENSION, Identifier.parse(fromDim));
        }

        public ResourceKey<Level> toKey() {
            return ResourceKey.create(Registries.DIMENSION, Identifier.parse(toDim));
        }

        /** A misfire into The Collective: there's no way back through it. */
        public boolean oneWay() {
            return toDim.equals("backrooms:collective");
        }

        public int secondsLeft(long now) {
            return (int) Math.max(0, (closes - now) / 20);
        }
    }

    public static class Data extends SavedData {
        static final Codec<Data> CODEC = RecordCodecBuilder.create(i -> i.group(
                Portal.CODEC.listOf().fieldOf("portals").forGetter(d -> d.portals),
                Codec.LONG.fieldOf("next").forGetter(d -> d.next)).apply(i, Data::new));
        public static final SavedDataType<Data> TYPE = new SavedDataType<>(Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "rdd_portals"), Data::new, CODEC, null);

        final List<Portal> portals;
        long next;

        public Data() {
            this(List.of(), 1);
        }

        Data(List<Portal> portals, long next) {
            this.portals = new ArrayList<>(portals);
            this.next = next;
        }

        public List<Portal> portals() {
            return portals;
        }
    }

    public static Data data(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(Data.TYPE);
    }

    public static Portal byId(MinecraftServer server, long id) {
        for (Portal p : data(server).portals) if (p.id == id) return p;
        return null;
    }

    /** Whether the device can open a rift here at all. */
    public static boolean allowedIn(Level level) {
        return level.dimension() == Level.OVERWORLD || level.dimension() == BackroomsDims.LEVEL0;
    }

    /** Where a rift from the overworld leads (the tier's weighted table; only Level 0 is open to the device so far). */
    static String destinationFor(int tier, RandomSource r) {
        Map<String, Double> table = RddConfig.get().destinations.get(Math.max(0, Math.min(2, tier - 1)));
        double sum = 0;
        for (double v : table.values()) sum += Math.max(0, v);
        double x = r.nextDouble() * sum;
        for (var e : table.entrySet()) {
            x -= Math.max(0, e.getValue());
            if (x < 0) return e.getKey();
        }
        return "level0";
    }

    /** Opens a rift in the machine's opening and its far end. Returns the portal, or null with the reason in {@code why}. */
    public static Portal open(ServerLevel from, RddMultiblock.Frame f, int tier, int ticks, BlockPos machine, Component[] why) {
        MinecraftServer server = from.getServer();
        BlockPos c = f.floor();
        ServerLevel to;
        BlockPos dest;
        if (from.dimension() == Level.OVERWORLD) {
            String where = destinationFor(tier, from.getRandom());
            if (where.equals("collective") && net.lal.backrooms.collective.Collective.level(server) != null) {
                // a misfire: somewhere in The Collective, anywhere at all, and one way (nothing opens at that end)
                to = net.lal.backrooms.collective.Collective.level(server);
                dest = net.lal.backrooms.collective.Collective.misfireArrival(to, from.getRandom());
            } else {
                to = Level0Dimension.level(server);
                if (to == null) { why[0] = Component.translatable("rdd.backrooms.err.no_destination"); return null; }
                dest = Rifts.inside(to, Math.floorDiv(c.getX(), SCALE), Math.floorDiv(c.getZ(), SCALE), Level0Dimension.arrivalFloor(c.getY()), from.getRandom());
            }
        } else {
            to = server.overworld();
            dest = Rifts.outside(to, c.getX() * SCALE, c.getZ() * SCALE);
        }
        if (dest == null) { why[0] = Component.translatable("rdd.backrooms.err.no_room"); return null; }
        // the far end faces whichever way has room in front of it
        Direction.Axis toAxis = Direction.Axis.X;
        if (!(standable(to, dest.north()) || standable(to, dest.south()))) toAxis = Direction.Axis.Z;
        Data d = data(server);
        long now = from.getGameTime();
        Portal p = new Portal(d.next++, from.dimension().identifier().toString(), f.origin, f.axis, to.dimension().identifier().toString(),
                dest.immutable(), toAxis, tier, now, now + ticks, machine.immutable());
        boolean outward = to.dimension() == Level.OVERWORLD;
        List<BlockPos> fb = p.fromBlocks();
        for (int k = 0; k < fb.size(); k++) set(from, fb.get(k), p.fromAxis, 0, outward, true);
        List<BlockPos> tb = p.toBlocks();
        if (!p.oneWay())
            for (int k = 0; k < tb.size(); k++) set(to, tb.get(k), toAxis, 2 * 7 + 2 + k, !outward, false);
        d.portals.add(p);
        d.setDirty();
        from.playSound(null, c, RddSounds.OPEN, SoundSource.BLOCKS, 2f, 0.8f + 0.1f * tier);
        to.playSound(null, dest, RddSounds.OPEN, SoundSource.BLOCKS, 1.5f, 0.9f);
        return p;
    }

    private static boolean standable(ServerLevel l, BlockPos p) {
        return l.getBlockState(p).isAir() && l.getBlockState(p.above()).isAir() && l.getBlockState(p.below()).isFaceSturdy(l, p.below(), Direction.UP);
    }

    private static void set(ServerLevel l, BlockPos p, Direction.Axis axis, int part, boolean outward, boolean hidden) {
        BlockState st = l.getBlockState(p);
        if (!st.isAir() && !st.is(Rdd.RIFT) && !st.canBeReplaced()) return;     // never over anything built
        l.setBlock(p, Rdd.RIFT.defaultBlockState().setValue(RddBlocks.Rift.AXIS, axis).setValue(RddBlocks.Rift.PART, part)
                .setValue(RddBlocks.Rift.OUTWARD, outward).setValue(RddBlocks.Rift.HIDDEN, hidden), Block.UPDATE_CLIENTS);
    }

    /** Shuts a rift: both ends go (just the rift blocks), and so does its record. Nobody near it is moved. */
    public static void close(MinecraftServer server, long id) {
        Data d = data(server);
        Portal p = byId(server, id);
        if (p == null) return;
        d.portals.remove(p);
        d.setDirty();
        clearBlocks(BackroomsDims.level(server, p.fromKey()), p.fromBlocks());
        clearBlocks(BackroomsDims.level(server, p.toKey()), p.toBlocks());
    }

    private static void clearBlocks(ServerLevel l, List<BlockPos> blocks) {
        if (l == null) return;
        for (BlockPos q : blocks) {
            l.getChunk(q);
            if (l.getBlockState(q).is(Rdd.RIFT)) l.setBlock(q, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        }
        l.playSound(null, blocks.get(0), RddSounds.CLOSE, SoundSource.BLOCKS, 1.5f, 1f);
    }

    /** Rifts past their time close (checked once a second, from the world's clock, so they survive a restart and close on time). */
    public static void tick(MinecraftServer server) {
        if (PROXIMITY) walkIn(server);
        if (server.getTickCount() % 20 != 0) return;
        long now = server.overworld().getGameTime();
        for (Portal p : new ArrayList<>(data(server).portals))
            if (now >= p.closes) {
                close(server, p.id);
                ServerLevel ml = BackroomsDims.level(server, p.fromKey());
                if (ml != null && ml.isLoaded(p.machine) && ml.getBlockEntity(p.machine) instanceof RddController c) c.riftClosed(p.id, false);
            }
    }

    /**
     * Anyone overlapping an open rift goes through it, every tick. (A block only notices what walks into it; somebody standing in the
     * opening when it opens, or brushing past its edge, or arriving at a slant, wasn't being taken through.)
     */
    public static boolean PROXIMITY = true;

    static void walkIn(MinecraftServer server) {
        List<Portal> portals = data(server).portals;
        if (portals.isEmpty()) return;
        for (ServerPlayer pl : server.getPlayerList().getPlayers()) {
            if (pl.isSpectator() || pl.isDeadOrDying()) continue;
            ServerLevel l = pl.level();
            String dim = l.dimension().identifier().toString();
            net.minecraft.world.phys.AABB box = pl.getBoundingBox();
            for (Portal p : portals) {
                boolean atFrom = p.fromDim.equals(dim), atTo = !atFrom && p.toDim.equals(dim) && !p.oneWay();
                if (!atFrom && !atTo) continue;
                BlockPos base = atFrom ? p.from : p.to;
                if (pl.distanceToSqr(base.getX() + 0.5, base.getY() + 0.5, base.getZ() + 0.5) > 14 * 14) continue;
                for (BlockPos q : atFrom ? p.fromBlocks() : p.toBlocks())
                    if (box.intersects(q.getX(), q.getY(), q.getZ(), q.getX() + 1.0, q.getY() + 1.0, q.getZ() + 1.0)) {      // (the opening's cell, whatever is in it: a rift block is only a marker)
                        enter(l, q, pl);
                        break;
                    }
            }
        }
    }

    private static final Map<UUID, Long> COOLDOWN = new HashMap<>();
    public static int travels;

    /** Someone stepped into a rift block: take them to the other end of its pair. */
    public static void enter(ServerLevel level, BlockPos pos, ServerPlayer player) {
        long now = level.getGameTime();
        Long cd = COOLDOWN.get(player.getUUID());
        if (cd != null && cd > now) return;
        MinecraftServer server = level.getServer();
        String dim = level.dimension().identifier().toString();
        for (Portal p : data(server).portals) {
            boolean atFrom = p.fromDim.equals(dim) && p.fromBlocks().contains(pos), atTo = p.toDim.equals(dim) && p.toBlocks().contains(pos);
            if (!atFrom && !atTo || atTo && p.oneWay()) continue;
            ServerLevel there = BackroomsDims.level(server, atFrom ? p.toKey() : p.fromKey());
            if (there == null) {                                                // (the far end's world isn't there: say so, rather than nothing happening)
                COOLDOWN.put(player.getUUID(), now + 100);
                player.sendOverlayMessage(Component.translatable("rdd.backrooms.err.no_destination"));
                return;
            }
            BlockPos arrive;
            float yaw;
            if (atFrom) {                                                       // out in front of the narrow end, on whichever side has room
                Direction n = p.toAxis == Direction.Axis.X ? Direction.SOUTH : Direction.EAST;
                if (!standable(there, p.to.relative(n))) n = n.getOpposite();
                arrive = p.to.relative(n);
                yaw = n.toYRot();
            } else {                                                            // back out of the machine, the side the computer's on if there's room
                Direction n = p.fromAxis == Direction.Axis.X ? Direction.SOUTH : Direction.EAST;
                BlockPos mid = RddMultiblock.Frame.at(p.from, p.fromAxis, 4, 1);
                if (p.machine != null && (p.fromAxis == Direction.Axis.X ? p.machine.getZ() < mid.getZ() : p.machine.getX() < mid.getX())) n = n.getOpposite();
                if (!standable(there, mid.relative(n))) n = n.getOpposite();
                arrive = mid.relative(n);
                yaw = n.toYRot();
            }
            COOLDOWN.put(player.getUUID(), now + 60);
            travels++;
            level.playSound(null, pos, RddSounds.TRAVEL, SoundSource.PLAYERS, 1.2f, 1f);
            there.getChunk(arrive);
            if (BackroomsDims.isBackrooms(there)) BackroomsDims.send(player, there, arrive.getX() + 0.5, arrive.getY(), arrive.getZ() + 0.5, yaw);
            else {
                player.teleportTo(there, arrive.getX() + 0.5, arrive.getY(), arrive.getZ() + 0.5, java.util.Set.of(), yaw, 0, false);
                player.removeAttached(BackroomsDims.RETURN_POINT);
            }
            there.playSound(null, arrive, RddSounds.TRAVEL, SoundSource.PLAYERS, 1.2f, 1f);
            player.addEffect(new MobEffectInstance(MobEffects.NAUSEA, 60, 0, false, false));
            player.sendOverlayMessage(Component.translatable(BackroomsDims.isBackrooms(there) ? "rdd.backrooms.travel_in" : "rdd.backrooms.travel_out", p.secondsLeft(now)));
            return;
        }
        level.setBlock(pos, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);   // a stray piece of a rift that's gone
    }

    public static void clear() {
        COOLDOWN.clear();
    }
}
