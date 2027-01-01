package net.lal.backrooms.collective;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/** Where the Wallflower hides, what it copies, and the rare roll that brings one to a player. All numbers are [DEFAULT]. */
public final class Wallflowers {
    /** One roll per player every {@link #EVERY} ticks; 1 in ODDS means about one meeting an hour (3600 s / 2 s = 1800). */
    public static int ODDS = 1800, EVERY = 40;
    public static boolean spawnNow;
    /** One disguise in this many is a photograph, and one in this many of the rest is a door that was never there. */
    public static int photoOdds = 6, doorOdds = 3;
    /** Furniture cast in concrete that it can pass for: things one block big. */
    private static final String[] CAST = {"lh_armchair_grey", "lh_armchair_grey", "lh_side_lamp", "lh_counter_white", "lh_toilet", "of_pump"};
    public static int spawned;
    /** Test hook: 0 for nothing but pillars. */
    public static int castOdds = 1;

    /** Where it stands as a block: the cells it fills, and what it looks like. */
    public record Look(BlockState state, List<BlockPos> cells, BlockState wall) {
        /** Whether it can get up and creep as this (a door or a photograph can't leave its wall). */
        boolean creeps() { return !flat(state); }
    }

    static boolean flat(BlockState s) { return s.getBlock() instanceof CollectiveBlocks.Photo || s.is(CollectiveBlocks.DARK_DOOR); }

    private static boolean wall(ServerLevel L, BlockPos p) {
        BlockState s = L.getBlockState(p);
        return !s.hasBlockEntity() && s.isCollisionShapeFullBlock(L, p) && s.getBlock().defaultBlockState().isCollisionShapeFullBlock(L, p);
    }

    /** A spot at {@code min..max} blocks from {@code from} with a plain floor, two clear cells and a full wall behind it. */
    public static Look find(ServerLevel L, BlockPos from, int min, int max, RandomSource r) {
        for (int i = 0; i < 60; i++) {
            double a = r.nextDouble() * Math.PI * 2, d = min + r.nextInt(Math.max(1, max - min));
            int x = from.getX() + (int) Math.round(Math.cos(a) * d), z = from.getZ() + (int) Math.round(Math.sin(a) * d);
            if (!L.hasChunkAt(new BlockPos(x, from.getY(), z))) continue;
            for (int dy = -3; dy <= 3; dy++) {
                BlockPos p = new BlockPos(x, from.getY() + dy, z);
                if (!L.getBlockState(p.below()).isCollisionShapeFullBlock(L, p.below())) continue;
                if (!L.getBlockState(p).isAir() || !L.getBlockState(p.above()).isAir() || !L.getBlockState(p.above(2)).isAir()) continue;
                for (Direction dir : Direction.Plane.HORIZONTAL) {
                    BlockPos w = p.relative(dir);
                    if (!wall(L, w) || !wall(L, w.above())) continue;
                    BlockState wb = L.getBlockState(w).getBlock().defaultBlockState();
                    if (net.lal.backrooms.facility.Tough.holds(wb)) continue;                 // (it can't pass itself off as anything reinforced)
                    if (r.nextInt(photoOdds) == 0)                                     // a framed photograph hung on that wall
                        return new Look(CollectiveBlocks.MOMO_PHOTO.defaultBlockState().setValue(net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING, dir.getOpposite())
                                .setValue(CollectiveBlocks.PHOTO, r.nextInt(5)), List.of(p.above()), wb);
                    if (r.nextInt(doorOdds) == 0 && wall(L, w.relative(dir.getClockWise())) && wall(L, w.relative(dir.getCounterClockWise())))      // a shut door, in a wall that hadn't one
                        return new Look(CollectiveBlocks.DARK_DOOR.defaultBlockState().setValue(net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING, dir.getOpposite()), List.of(p, p.above()), wb);
                    boolean corner = wall(L, p.relative(dir.getClockWise())) || wall(L, p.relative(dir.getCounterClockWise()));
                    if (corner && r.nextInt(3) == 0 || castOdds == 0) return new Look(wb, List.of(p, p.above()), wb);                  // in a corner, a pillar of the same stuff
                    return new Look(CollectiveThings.cast(CAST[r.nextInt(CAST.length)], dir.getOpposite()), List.of(p), wb);
                }
            }
        }
        return null;
    }

    /** Spawns one now and then for a player in the Collective: far off (28 to 48 blocks), already a wall. */
    public static void tick(ServerLevel L) {
        if (L.getGameTime() % EVERY != 0 && !spawnNow) return;
        for (ServerPlayer p : L.players()) {
            if (p.isSpectator() || !p.isAlive() || Collective.inFirstRoom(L, p.blockPosition())) continue;
            if (!spawnNow && L.getRandom().nextInt(ODDS) != 0) continue;
            if (!L.getEntitiesOfClass(WallflowerEntity.class, new AABB(p.blockPosition()).inflate(64)).isEmpty()) continue;
            Look l = find(L, p.blockPosition(), 28, 48, L.getRandom());
            if (l == null) continue;
            WallflowerEntity e = CollectiveEntities.WALLFLOWER.create(L, EntitySpawnReason.NATURAL);
            if (e == null) continue;
            BlockPos at = l.cells().get(0);
            e.snapTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, L.getRandom().nextFloat() * 360, 0);
            L.addFreshEntity(e);
            e.setDisguise(l);
            spawned++;
        }
        spawnNow = false;
    }

    private Wallflowers() {}
}
