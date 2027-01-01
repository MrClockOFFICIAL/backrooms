package net.lal.backrooms.level0;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import net.lal.backrooms.BackroomsDims;
import net.lal.backrooms.BackroomsGenerator;
import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.Level0Dimension;
import net.lal.backrooms.sanity.Sanity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * The Exit (the Level 0 update, ultra rare): a grey commercial door under a green EXIT sign, in a wall of Level 0. About one section in
 * {@link L0Config#exitReal} has the real one; fakes look exactly alike and are about ten times as common. A fake always does the same
 * thing (picked from its position and the world's seed), for everyone.
 *
 * <p>Fakes: 0 a closet (a tiny dead end with another EXIT sign on its back wall; the door you came in by is behind you), 1 a long walk
 * (you come out a few sections away), 2 a wall (the door opens onto blank wallpaper), 3 deeper (meant for Water Damage's stage 4 or the Abandoned
 * Studio; neither can be reached this way yet, so it is the long walk for now).
 */
public final class ExitDoors {
    public static final net.lal.backrooms.LevelLinks.Link EXIT = net.lal.backrooms.LevelLinks.way("exit", "level0", "overworld", "The Exit: a real one", "1 section in 300; 1 in 30 has one that isn't", false).hidden();

    private ExitDoors() {}

    /** Test hooks: 1 every section gets the real exit, 2 a fake, 0 by chance. */
    public static volatile int force;
    /** Test hook: which fake every fake door is (-1: by position). */
    public static volatile int forceKind = -1;

    /** Where each player came into a closet from, to go back to (kept in memory; if lost, they walk out somewhere in Level 0). */
    private static final Map<UUID, BlockPos> CAME_FROM = new HashMap<>();

    /** Which fake this door is. */
    public static int kind(ServerLevel level, BlockPos pos) {
        if (forceKind >= 0) return forceKind;
        long h = level.getSeed() ^ (pos.getX() * 0x9E3779B97F4A7C15L) ^ (pos.getZ() * 0xC2B2AE3D27D4EB4FL) ^ (pos.getY() * 0x165667B19E3779F9L);
        h ^= h >>> 29;
        h *= 0xBF58476D1CE4E5B9L;
        h ^= h >>> 32;
        return (int) Math.floorMod(h, 4L);
    }

    /** Puts a door in a wall: {@code at} is the lowest of its three blocks, {@code out} the way it faces (into the room). */
    public static void place(ServerLevel level, BlockPos at, Direction out, boolean real, int flags) {
        for (int part = 0; part < 3; part++)
            level.setBlock(at.above(part), ExitBlocks.DOOR.defaultBlockState().setValue(ExitDoor.FACING, out).setValue(ExitDoor.PART, part).setValue(ExitDoor.REAL, real), flags);
    }

    /** Swings the door open: both halves become the glowing white doorway. Nothing else happens until someone walks into it. */
    public static void swing(ServerLevel level, BlockPos low) {
        level.playSound(null, low, SoundEvents.IRON_DOOR_OPEN, SoundSource.BLOCKS, 1.0f, 0.9f);
        for (int part = 0; part < 2; part++) {
            BlockState s = level.getBlockState(low.above(part));
            if (s.getBlock() instanceof ExitDoor) level.setBlock(low.above(part), s.setValue(ExitDoor.OPEN, true), Block.UPDATE_ALL);
        }
    }

    /** Someone walked into the open doorway (either half). */
    public static void open(ServerLevel level, BlockPos pos, BlockState state, ServerPlayer p) {
        BlockPos low = pos.below(state.getValue(ExitDoor.PART));
        Direction out = state.getValue(ExitDoor.FACING);
        if (net.lal.backrooms.studio.Studio.in(level, pos.getY())) {                       // the studio's own doors
            int k = net.lal.backrooms.studio.Studio.Data.get(level).door(low);
            if (k > 0) {
                if (k < 3 || k == 4) {
                    BlockPos in = low.relative(out);
                    net.lal.backrooms.studio.Studio.useDoor(level, in, k, p);
                } else net.lal.backrooms.studio.Studio.useDoor(level, low, 3, p);
            } else net.lal.backrooms.studio.Studio.leave(p);
            return;
        }
        if (state.getValue(ExitDoor.REAL)) {
            net.lal.backrooms.LevelLinks.by(p, EXIT);
            getOut(p, low);
            return;
        }
        if (CAME_FROM.containsKey(p.getUUID()) && level.getBlockState(low.below()).is(Blocks.BEDROCK)) {      // the closet's own door: back where you came from
            BlockPos back = CAME_FROM.remove(p.getUUID());
            p.teleportTo(level, back.getX() + 0.5, back.getY(), back.getZ() + 0.5, java.util.Set.of(), p.getYRot() + 180, 0, false);
            return;
        }
        net.lal.backrooms.achieve.Feats.fooled(p);
        switch (kind(level, low)) {
            case 0 -> closet(level, low, out, p);
            case 2 -> {                                                                // a wall: the door was never a door
                BlockState paper = BackroomsMod.LEVEL0_WALLPAPER.defaultBlockState();
                level.setBlock(low, paper, Block.UPDATE_ALL);
                level.setBlock(low.above(), paper, Block.UPDATE_ALL);
                BlockPos in = low.relative(out);                                       // shoved back out of the wall
                p.teleportTo(level, in.getX() + 0.5, in.getY(), in.getZ() + 0.5, java.util.Set.of(), p.getYRot(), 0, false);
            }
            default -> longWalk(level, low, p);
        }
    }

    /** A tiny dead end high above Level 0, one per door: 3x3, two high, another EXIT sign on its back wall; its only door is the one behind you. */
    private static void closet(ServerLevel level, BlockPos door, Direction out, ServerPlayer p) {
        int y = net.lal.backrooms.Strata.roof(level) - 14;
        int cx = door.getX(), cz = door.getZ();
        BlockState wall = BackroomsMod.LEVEL0_WALLPAPER.defaultBlockState(), air = Blocks.AIR.defaultBlockState();
        for (int dx = -2; dx <= 2; dx++)
            for (int dz = -3; dz <= 3; dz++)
                for (int dy = -1; dy <= 4; dy++) {
                    boolean inside = Math.abs(dx) <= 1 && Math.abs(dz) <= 2 && dy >= 0 && dy <= 3;
                    BlockState s = inside ? air : dy == -1 ? Blocks.BEDROCK.defaultBlockState() : wall;
                    level.setBlock(new BlockPos(cx + dx, y + dy, cz + dz), s, Block.UPDATE_CLIENTS);
                }
        level.setBlock(new BlockPos(cx, y + 3, cz), BackroomsMod.LEVEL0_LIGHT.defaultBlockState(), Block.UPDATE_CLIENTS);
        // the way back (a door of the same kind, set into the south wall, facing in) and the sign on the north wall
        place(level, new BlockPos(cx, y, cz + 3), Direction.NORTH, false, Block.UPDATE_CLIENTS);
        level.setBlock(new BlockPos(cx, y + 1, cz - 3), ExitBlocks.DOOR.defaultBlockState().setValue(ExitDoor.FACING, Direction.SOUTH).setValue(ExitDoor.PART, 2), Block.UPDATE_CLIENTS);
        CAME_FROM.put(p.getUUID(), door.relative(out).below(0));
        p.teleportTo(level, cx + 0.5, y, cz + 0.5, java.util.Set.of(), 180, 0, false);
    }

    /** The long way round: out of a corridor that turns up a few sections away. */
    private static void longWalk(ServerLevel level, BlockPos door, ServerPlayer p) {
        int[][] dirs = {{3, 0}, {-3, 0}, {0, 3}, {0, -3}, {2, 2}, {-2, 2}, {2, -2}, {-2, -2}};
        long h = level.getSeed() ^ (door.getX() * 31L + door.getZ() * 17L);
        int[] d = dirs[(int) Math.floorMod(h ^ (h >>> 17), (long) dirs.length)];
        int tx = Math.floorDiv(door.getX(), BackroomsGenerator.TILE) + d[0], tz = Math.floorDiv(door.getZ(), BackroomsGenerator.TILE) + d[1];
        BlockPos at = new BlockPos(tx * BackroomsGenerator.TILE + 100, door.getY(), tz * BackroomsGenerator.TILE + 100);
        Level0Dimension.enter(p, at, p.getRandom());
    }

    /** The real one: out into the overworld at the spot matching the door (x and z times 12, as the RDD does), on the surface. */
    public static void getOut(ServerPlayer p, BlockPos door) {
        net.lal.backrooms.achieve.Feats.out(p);
        ServerLevel ow = p.level().getServer().overworld();
        int x = door.getX() * 12, z = door.getZ() * 12;
        BlockPos at = safeSpot(ow, x, z);
        ow.getChunk(at.getX() >> 4, at.getZ() >> 4);
        p.teleportTo(ow, at.getX() + 0.5, at.getY(), at.getZ() + 0.5, java.util.Set.of(), p.getYRot(), 0, false);
        p.removeAttached(BackroomsDims.RETURN_POINT);
        CAME_FROM.remove(p.getUUID());
        Sanity.set(p, Sanity.MAX);
        net.lal.backrooms.vitals.Vitals.set(p, net.lal.backrooms.vitals.Vitals.MAX);
        net.lal.backrooms.level1.Thirst.set(p, net.lal.backrooms.level1.Thirst.MAX);             // out in the air: not thirsty any more
        ow.playSound(null, at, net.lal.backrooms.LevelSounds.EXIT_WIND, SoundSource.AMBIENT, 0.9f, 1f);   // wind (synthesised; not heard by ear)
        p.connection.send(new ClientboundSetTitlesAnimationPacket(10, 70, 30));
        p.connection.send(new ClientboundSetTitleTextPacket(Component.literal("You got out.")));
    }

    /** The surface at (x, z), or the nearest dry place with room to stand within thirty blocks of it. */
    public static BlockPos safeSpot(ServerLevel ow, int x, int z) {
        for (int r = 0; r <= 30; r++)
            for (int dx = -r; dx <= r; dx++)
                for (int dz = -r; dz <= r; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != r) continue;
                    ow.getChunk((x + dx) >> 4, (z + dz) >> 4);
                    int y = ow.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x + dx, z + dz);
                    BlockPos feet = new BlockPos(x + dx, y, z + dz);
                    BlockState ground = ow.getBlockState(feet.below());
                    if (ground.getFluidState().isEmpty() && !ground.isAir() && ground.isFaceSturdy(ow, feet.below(), Direction.UP)
                            && ow.getBlockState(feet).isAir() && ow.getBlockState(feet.above()).isAir() && !ground.is(Blocks.MAGMA_BLOCK)
                            && !ground.is(Blocks.CACTUS) && !ground.is(Blocks.FIRE)) return feet;
                }
        return new BlockPos(x, ow.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
    }
}
