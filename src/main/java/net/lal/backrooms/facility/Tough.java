package net.lal.backrooms.facility;

import it.unimi.dsi.fastutil.longs.LongArrayFIFOQueue;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.lal.backrooms.BackroomsMod;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * What creatures can't get through. Two tags, so that a data pack can add to them:
 * {@code backrooms:reinforced}, which no creature breaks, and {@code backrooms:anomalous_proof}, which nothing breaks and, all the way round a room,
 * keeps things from appearing in it.
 */
public final class Tough {
    private Tough() {}

    public static final TagKey<Block> REINFORCED = tag("reinforced"), PROOF = tag("anomalous_proof");

    private static TagKey<Block> tag(String n) { return TagKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, n)); }

    /** A block that's proof only while it's shut. */
    public interface Shuts { boolean shut(Level level, BlockPos at, BlockState s); }

    /** Whether no creature can break it, whatever else it can break. */
    public static boolean holds(BlockState s) { return s.is(PROOF) || s.is(REINFORCED); }

    /** The most room there can be in one that's sealed, in blocks of space; and how far a wall can be straight off. */
    public static final int ROOM = 4096, REACH = 64;

    private static boolean wall(Level L, BlockPos p, BlockState s) { return s.is(PROOF) && (!(s.getBlock() instanceof Shuts d) || d.shut(L, p, s)); }

    /**
     * Whether this spot is in a sealed room: closed in on every side, floor and ceiling too, by proof blocks and shut doors. Nothing is loaded to find out:
     * what isn't loaded doesn't count as closed.
     */
    public static boolean sealed(Level L, BlockPos at) { return room(L, at) != null; }

    /** The spaces of the sealed room this is in, or null if it isn't in one. */
    public static LongOpenHashSet room(Level L, BlockPos at) {
        if (!L.isLoaded(at) || wall(L, at, L.getBlockState(at))) return null;
        BlockPos.MutableBlockPos q = new BlockPos.MutableBlockPos();
        for (Direction d : Direction.values()) {                                   // hardly anywhere is closed in: six looks straight out settle most of it
            boolean hit = false;
            q.set(at);
            for (int i = 0; i < REACH && !hit; i++) {
                q.move(d);
                if (L.isOutsideBuildHeight(q.getY()) || !L.isLoaded(q)) return null;
                hit = wall(L, q, L.getBlockState(q));
            }
            if (!hit) return null;
        }
        LongOpenHashSet in = new LongOpenHashSet();
        LongArrayFIFOQueue todo = new LongArrayFIFOQueue();
        in.add(at.asLong());
        todo.enqueue(at.asLong());
        while (!todo.isEmpty()) {
            long p = todo.dequeueLong();
            for (Direction d : Direction.values()) {
                q.set(p).move(d);
                if (in.contains(q.asLong())) continue;
                if (L.isOutsideBuildHeight(q.getY()) || !L.isLoaded(q)) return null;
                if (wall(L, q, L.getBlockState(q))) continue;
                if (in.size() >= ROOM) return null;
                in.add(q.asLong());
                todo.enqueue(q.asLong());
            }
        }
        return in;
    }

    /** One of the mod's creatures (not a person, not a thing). */
    public static boolean creature(Entity e) {
        return e instanceof LivingEntity && !(e instanceof net.minecraft.world.entity.player.Player) && BackroomsMod.MOD_ID.equals(BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).getNamespace());
    }

    /** Farther than this in one go isn't walking (in blocks). */
    public static final double JUMP = 3;

    /** Whether a creature may go from where it is to somewhere else without walking there. */
    public static boolean mayJump(Entity e, Level L, double x, double y, double z) {
        if (!creature(e)) return true;
        CellEntity c = CellEntity.keeping(e);
        if (c != null && !c.inRoom(x, y, z) && !CellEntity.ordered()) return false;
        if (!ReinforcedConfig.get().sealedRooms) return true;
        it.unimi.dsi.fastutil.longs.LongOpenHashSet in = room(L, BlockPos.containing(x, y + .1, z));
        return in == null || in.contains(e.blockPosition().asLong());                    // (about the room it's in already: as it likes)
    }

    /** Whether one of the mod's creatures may turn up out of nowhere at this place. */
    public static boolean mayAppear(Entity e, Level L, double x, double y, double z) {
        return !ReinforcedConfig.get().sealedRooms || !creature(e) || !sealed(L, BlockPos.containing(x, y + .1, z));
    }

    /** How much of a noise is left through what's lined against it: nothing through a lead-lined panel, and half through each padded wall. */
    public static double quiet(Level L, net.minecraft.world.phys.Vec3 from, net.minecraft.world.phys.Vec3 to) {
        net.minecraft.world.phys.Vec3 d = to.subtract(from);
        int steps = (int) Math.min(160, Math.ceil(d.length() / .4));
        double left = 1;
        BlockPos last = BlockPos.containing(from), end = BlockPos.containing(to);
        for (int i = 1; i < steps; i++) {
            net.minecraft.world.phys.Vec3 q = from.add(d.scale(i / (double) steps));
            BlockPos b = BlockPos.containing(q.x, q.y + .5, q.z);                                 // (ears aren't on the floor)
            if (b.equals(last) || b.equals(end)) continue;
            last = b;
            if (!L.isLoaded(b)) continue;
            BlockState s = L.getBlockState(b);
            if (s.is(Reinforced.LEAD)) return 0;
            if (s.is(Reinforced.PADDED)) left *= .5;
        }
        return left;
    }
}
