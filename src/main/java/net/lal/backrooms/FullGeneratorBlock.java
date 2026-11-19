package net.lal.backrooms;

import net.lal.backrooms.mill.CrawlHoleBlock;
import net.lal.backrooms.mill.FisherMillGenerator;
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
 * Full Backrooms Generator: right-click it and it builds a 200x200 section of the backrooms,
 * and rolls what's in it: 95 in 100 are plain Level 0, 3 in 100 have the poolrooms opening
 * up beneath them, and 2 in 100 have the Fisher Mill, through a crawl hole in a wall.
 */
public class FullGeneratorBlock extends Block {
    public enum Kind { LEVEL0, POOLROOMS, FISHER_MILL }

    /** Test hook: what the last one built. */
    public static volatile Kind last;

    public FullGeneratorBlock(BlockBehaviour.Properties props) {
        super(props);
    }

    /** 95% Level 0, 3% the poolrooms, 2% the Fisher Mill. */
    public static Kind roll(RandomSource r) {
        int t = r.nextInt(100);
        return t < 95 ? Kind.LEVEL0 : t < 98 ? Kind.POOLROOMS : Kind.FISHER_MILL;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level instanceof ServerLevel server) player.sendOverlayMessage(Component.literal(generate(server, pos, roll(server.getRandom()), player)));
        return InteractionResult.SUCCESS;
    }

    /** Builds the section with {@code kind} in it, and puts the player in it. Returns what to tell them. */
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
                if (FisherMillGenerator.generate(level, wall, toward, r) == null) break;
                level.setBlock(wall, BackroomsMod.CRAWL_HOLE.defaultBlockState().setValue(CrawlHoleBlock.FACING, toward), Block.UPDATE_ALL);
                spawn = wall.relative(toward);
                msg = "You noclipped out of reality... There's a low, dark hole in the wall here. It smells of old flour.";
                last = Kind.FISHER_MILL;
                break;
            }
        }
        if (!layout.extended && player != null) player.teleportTo(spawn.getX() + 0.5, spawn.getY(), spawn.getZ() + 0.5);
        return msg;
    }
}
