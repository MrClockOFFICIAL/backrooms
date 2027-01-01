package net.lal.backrooms.facility;

import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** What goes with a door moving: steam out of the seam, dust off the top, the picture shaking a little, and (on the server) the sounds. */
public final class DoorFx {
    private DoorFx() {}

    /** On the client: shakes the picture (0 to 1) of somebody close to there. */
    public static java.util.function.BiConsumer<Vec3, Float> shake = (at, much) -> {};

    /** On the client: told each tick a door's on its way, for the sound of it going. */
    public static java.util.function.Consumer<Opener> going = o -> {};

    static void did(DoorEntity d, DoorMotion.Did did) {
        Level l = d.getLevel();
        DoorKind k = d.kind();
        if (!l.isClientSide()) return;
        Vec3 c = d.middle();
        Direction r = DoorBlock.right(d.facing()), f = d.facing();
        var g = l.getRandom();
        if (did == DoorMotion.Did.CRACK) for (int i = 0; i < 4 + k.h() * 4; i++) {
            double y = c.y + (g.nextDouble() - .5) * k.h() * .9, s = g.nextBoolean() ? 1 : -1;
            double x = k.w() == 1 ? -.5 : 0;
            l.addParticle(ParticleTypes.CLOUD, c.x + r.getStepX() * x + f.getStepX() * s * .5, y, c.z + r.getStepZ() * x + f.getStepZ() * s * .5, f.getStepX() * s * .06, .01, f.getStepZ() * s * .06);
        }
        if (did == DoorMotion.Did.SLIDE && k.w() >= 3 || did == DoorMotion.Did.SLAM && k.w() >= 2) for (int i = 0; i < k.w() * 5; i++) {
            double x = (g.nextDouble() - .5) * k.w(), z = (g.nextDouble() - .5) * .9;
            l.addParticle(new BlockParticleOption(ParticleTypes.FALLING_DUST, Blocks.STONE.defaultBlockState()), c.x + r.getStepX() * x + f.getStepX() * z, d.getBlockPos().getY() + k.h() - .05, c.z + r.getStepZ() * x + f.getStepZ() * z, 0, 0, 0);
        }
        if (did == DoorMotion.Did.SLAM && k.w() >= 3 && DoorConfig.get().screenShake) shake.accept(c, k.w() * k.h() / 16f);
    }

    /** The air going round in an airlock: out of both doors' feet. */
    static void hiss(Opener a, Opener b) {
        if (!(a.getLevel() instanceof net.minecraft.server.level.ServerLevel L)) return;
        for (Opener o : new Opener[]{a, b}) { Vec3 c = o.middle(); L.sendParticles(ParticleTypes.CLOUD, c.x, o.getBlockPos().getY() + .3, c.z, 14, .5, .15, .5, .03); }
    }
}
