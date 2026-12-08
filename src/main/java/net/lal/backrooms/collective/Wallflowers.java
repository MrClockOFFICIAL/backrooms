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
    /** One disguise in this many is a photograph (the rest are pillars of the wall). */
    public static int photoOdds = 2;
    public static int spawned;

    /** Where it stands as a block: the cells it fills, and what it looks like. */
    public record Look(BlockState state, List<BlockPos> cells) {}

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
                    BlockState wb = L.getBlockState(w);
                    if (r.nextInt(photoOdds) == 0) {                                   // a framed photograph hung on that wall
                        BlockState photo = CollectiveBlocks.MOMO_PHOTO.defaultBlockState()
                                .setValue(net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING, dir.getOpposite()).setValue(CollectiveBlocks.PHOTO, r.nextInt(5));
                        return new Look(photo, List.of(p.above()));
                    }
                    return new Look(wb.getBlock().defaultBlockState(), List.of(p, p.above()));   // a pillar of the same stuff
                }
            }
        }
        return null;
    }

    /** Spawns one now and then for a player in the Collective: far off (28 to 48 blocks), already a wall. */
    public static void tick(ServerLevel L) {
        if (L.getGameTime() % EVERY != 0 && !spawnNow) return;
        for (ServerPlayer p : L.players()) {
            if (p.isSpectator() || !p.isAlive()) continue;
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
