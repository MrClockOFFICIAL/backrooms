package net.lal.backrooms.layers;

import net.lal.backrooms.collective.CollectiveEntities;
import net.lal.backrooms.collective.WallflowerEntity;
import net.lal.backrooms.Strata;
import net.minecraft.core.BlockPos;
import net.lal.backrooms.Strata;
import net.minecraft.server.level.ServerLevel;
import net.lal.backrooms.Strata;
import net.minecraft.server.level.ServerPlayer;
import net.lal.backrooms.Strata;
import net.minecraft.world.entity.Entity;
import net.lal.backrooms.Strata;
import net.minecraft.world.level.block.state.BlockState;
import net.lal.backrooms.Strata;
import net.minecraft.world.phys.Vec3;

/**
 * The Basement's figure [ANSWER 16 Dec: "far figure that vanishes"]: very rarely a tall, still, faceless silhouette stands at the far end of a long hall.
 * It never moves and never attacks; walk toward it and it is gone, and sometimes a pull-chain lamp behind you has been lit. It is the Collective's
 * Wallflower body with its mind switched off (it only stands). Rates and ranges are [DEFAULT], in {@link BasementConfig}.
 */
public final class BasementFigure {
    private BasementFigure() {}

    /** player -> the figure standing for them. */
    private static final java.util.Map<java.util.UUID, java.util.UUID> STANDING = new java.util.HashMap<>();
    /** Test hook: how many have been placed. */
    public static volatile int placed;

    /** Once a second per player in the Basement. */
    public static void tick(ServerLevel L, ServerPlayer p, boolean force) {
        BasementConfig cfg = BasementConfig.get();
        // the ones that already stand for this player
        java.util.UUID mine = STANDING.get(p.getUUID());
        if (mine != null) {
            Entity e = L.getEntity(mine);
            if (e == null || e.isRemoved()) STANDING.remove(p.getUUID());
            else {
                boolean near = e.distanceTo(p) < cfg.figureVanishRange;
                if (near || e.tickCount > cfg.figureSeconds * 20) {
                    if (near) lightBehind(L, p);
                    e.discard();
                    STANDING.remove(p.getUUID());
                }
                return;
            }
        }
        if (!force && p.getRandom().nextDouble() >= cfg.figureChance) return;
        Vec3 look = p.getLookAngle();
        Vec3 dir = new Vec3(look.x, 0, look.z);
        if (dir.lengthSqr() < 1e-4) return;
        dir = dir.normalize();
        // a long straight hall: open air at head height for 26+ blocks ahead; the figure goes at the end, at most 40 blocks off
        BlockPos.MutableBlockPos c = new BlockPos.MutableBlockPos();
        int far = 0;
        for (int d = 2; d <= 40; d++) {
            c.set(p.getX() + dir.x * d, Strata.floorOf(Strata.at(p.getY())) + 1, p.getZ() + dir.z * d);
            if (!L.getBlockState(c).isAir() || !L.getBlockState(c.above()).isAir() || !L.getBlockState(c.above(2)).isAir() || !L.getBlockState(c.below()).isSolid()) break;
            far = d;
        }
        if (far < 26) return;
        c.set(p.getX() + dir.x * far, Strata.floorOf(Strata.at(p.getY())) + 1, p.getZ() + dir.z * far);
        WallflowerEntity f = CollectiveEntities.WALLFLOWER.create(L, net.minecraft.world.entity.EntitySpawnReason.EVENT);
        if (f == null) return;
        f.setNoAi(true);
        f.setSilent(true);
        f.setPos(c.getX() + 0.5, c.getY(), c.getZ() + 0.5);
        f.setYRot((float) (Math.toDegrees(Math.atan2(-dir.x, dir.z)) + 180));
        f.testForm(WallflowerEntity.AWAKE);
        f.setPersistenceRequired();
        L.addFreshEntity(f);
        STANDING.put(p.getUUID(), f.getUUID());
        placed++;
    }

    /** Now and then, one of the pull-chain lamps within 12 blocks behind you is lit. */
    private static void lightBehind(ServerLevel L, ServerPlayer p) {
        if (p.getRandom().nextInt(3) != 0) return;
        BlockPos at = p.blockPosition();
        for (int tries = 0; tries < 40; tries++) {
            BlockPos q = at.offset(p.getRandom().nextInt(25) - 12, 0, p.getRandom().nextInt(25) - 12).atY(Strata.floorOf(Strata.at(p.getY())) + Layers.H);
            BlockState s = L.getBlockState(q);
            if (s.is(net.lal.backrooms.BackroomsMod.PULL_CHAIN_LAMP) && !s.getValue(net.lal.backrooms.PullChainBlock.LIT)) {
                L.setBlock(q, s.setValue(net.lal.backrooms.PullChainBlock.LIT, true), 3);
                return;
            }
        }
    }
}
