package net.lal.backrooms;

import net.lal.backrooms.fisher_mill.CrawlHoleBlock;
import net.lal.backrooms.fisher_mill.FisherMillGenerator;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Full Backrooms Generator: right-click it and it builds 5 x 5 sections of the backrooms
 * (1000 x 1000 blocks) around it, all joined up, and rolls what's in each one: 97 in 100 are
 * plain Level 0 and 3 in 100 have the poolrooms opening up beneath them (crawl holes into the
 * Fisher Mill come with Level 0 itself). You're put in the middle one.
 */
public class FullGeneratorBlock extends Block {
    public enum Kind { LEVEL0, POOLROOMS, FISHER_MILL }

    /** Sections a side. */
    public static final int GRID = 5;

    /** Test hook: what the last section built was. */
    public static volatile Kind last;
    /** Test hook: what each section of the last grid turned out to be (the middle one first, then outwards). */
    public static volatile java.util.List<Kind> lastGrid = java.util.List.of();

    public FullGeneratorBlock(BlockBehaviour.Properties props) {
        super(props);
    }

    /** 97% Level 0, 3% the poolrooms. */
    public static Kind roll(RandomSource r) {
        int t = r.nextInt(100);
        return t < 97 ? Kind.LEVEL0 : Kind.POOLROOMS;          // Fisher Mills come from Level 0's own crawl holes now
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level instanceof ServerLevel server) {
            RandomSource r = server.getRandom();
            // outside Level 0, it builds the grid at the same spot in Level 0's dimension, and takes you there
            ServerLevel L0 = Level0Dimension.level(server.getServer());
            ServerLevel target = L0 != null && !server.dimension().equals(BackroomsDims.LEVEL0) ? L0 : server;
            if (target != server) server.removeBlock(pos, false);
            player.sendOverlayMessage(Component.literal(generateGrid(target, pos, i -> roll(r), player)));
        }
        return InteractionResult.SUCCESS;
    }

    /**
     * Builds the 5 x 5 sections around {@code pos} (any already there are left alone), section
     * {@code i} (0 the middle, then outwards, each next to one already built so they all line
     * up) holding {@code kindFor.apply(i)}, and puts the player in the middle. Returns what to tell them.
     */
    public static String generateGrid(ServerLevel level, BlockPos pos, java.util.function.IntFunction<Kind> kindFor, Player player) {
        int tx = Math.floorDiv(pos.getX(), BackroomsGenerator.TILE), tz = Math.floorDiv(pos.getZ(), BackroomsGenerator.TILE);
        java.util.List<int[]> order = new java.util.ArrayList<>();
        for (int dx = -GRID / 2; dx <= GRID / 2; dx++) for (int dz = -GRID / 2; dz <= GRID / 2; dz++) order.add(new int[]{dx, dz});
        order.sort(java.util.Comparator.comparingInt(o -> Math.abs(o[0]) + Math.abs(o[1])));
        BackroomsTiles tiles = BackroomsTiles.get(level);
        java.util.List<Kind> built = new java.util.ArrayList<>();
        String first = null;
        int pools = 0, mills = 0, made = 0;
        for (int i = 0; i < order.size(); i++) {
            int x = tx + order.get(i)[0], z = tz + order.get(i)[1];
            if (tiles.has(x, z)) continue;
            BlockPos at = i == 0 ? pos : new BlockPos(x * BackroomsGenerator.TILE + BackroomsGenerator.TILE / 2, pos.getY(), z * BackroomsGenerator.TILE + BackroomsGenerator.TILE / 2);
            String msg = generate(level, at, kindFor.apply(i), i == 0 ? player : null);
            if (i == 0) first = msg;
            built.add(last);
            made++;
            if (last == Kind.POOLROOMS) pools++;
            if (last == Kind.FISHER_MILL) mills++;
        }
        lastGrid = java.util.List.copyOf(built);
        if (made == 0) return "The backrooms already go on in every direction from here.";
        String tail = String.format(" (%d sections, %d x %d blocks: %s.)", made, GRID * BackroomsGenerator.TILE, GRID * BackroomsGenerator.TILE,
                pools + mills == 0 ? "nothing but Level 0" : (pools > 0 ? pools + (pools == 1 ? " way down to the poolrooms" : " ways down to the poolrooms") : "")
                        + (pools > 0 && mills > 0 ? " and " : "") + (mills > 0 ? mills + (mills == 1 ? " hole into a Fisher Mill" : " holes into Fisher Mills") : "")
                        + " somewhere out there");
        return (first != null ? first : "You noclipped out of reality...") + tail;
    }

    /** Builds one section with {@code kind} in it, and puts the player (if any) in it. Returns what to tell them. */
    public static String generate(ServerLevel level, BlockPos pos, Kind kind, Player player) {
        RandomSource r = level.getRandom();
        BackroomsGenerator.Layout layout = BackroomsGenerator.generate(level, pos, r, false);
        if (layout == null) return "The backrooms already surround this section on every side.";
        BlockPos spawn = layout.spawn != null ? layout.spawn
                : layout.origin.offset(BackroomsGenerator.TILE / 2, 1, BackroomsGenerator.TILE / 2);
        String msg = "You noclipped out of reality...";
        last = Kind.LEVEL0;
        if (kind == Kind.POOLROOMS) {
            Integer floor = PoolroomsGenerator.backroomsFloorUnder(level, spawn);
            if (floor != null && PoolroomsGenerator.roomBelow(level, floor) && !PoolroomsGenerator.floorBelow(level, spawn, floor)
                    && PoolroomsGenerator.generate(level, spawn, r) != null) {
                msg = "You noclipped out of reality... and the floor here gives way. Below, water laps against tile.";
                last = Kind.POOLROOMS;
            } else msg = "You noclipped out of reality... (there was no room for the poolrooms under this one)";
        } else if (kind == Kind.FISHER_MILL) {
            for (Direction d : Direction.Plane.HORIZONTAL) {
                BlockPos wall = null;
                for (int i = 1; i < 40 && wall == null; i++) {
                    BlockPos q = spawn.relative(d, i);
                    if (!level.getBlockState(q).getCollisionShape(level, q).isEmpty() && !level.getBlockState(q.above()).getCollisionShape(level, q.above()).isEmpty())
                        wall = q;
                    else if (!level.getBlockState(q).isAir()) break;
                }
                if (wall == null) continue;
                Direction toward = d.getOpposite();
                if (net.lal.backrooms.fisher_mill.FisherMillPortal.open(level, wall, toward, r) == null) break;
                spawn = wall.relative(toward);
                msg = "You noclipped out of reality... There's a low, dark hole in the wall here. It smells of old flour.";
                last = Kind.FISHER_MILL;
                break;
            }
        }
        if (player != null) LevelLinks.by(player, GeneratorBlock.WAY);
        if (!layout.extended && player != null) BackroomsDims.send(player, level, spawn.getX() + 0.5, spawn.getY(), spawn.getZ() + 0.5, player.getYRot());
        return msg;
    }
}
