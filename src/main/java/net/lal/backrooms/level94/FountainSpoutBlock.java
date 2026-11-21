package net.lal.backrooms.level94;

import net.lal.backrooms.level94.Level94Blocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;

/** The finial at the top of the fountain: Almond Water wells up out of it and spills down all round, into the basin. */
public class FountainSpoutBlock extends DecorBlock {
    public FountainSpoutBlock(BlockBehaviour.Properties props) {
        super(props, 4.5, 0, 4.5, 11.5, 14, 11.5);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource r) {
        BlockParticleOption milk = new BlockParticleOption(ParticleTypes.FALLING_DUST, Level94Blocks.ALMOND_WATER.defaultBlockState());
        for (int i = 0; i < 6; i++) {
            double a = r.nextDouble() * Math.PI * 2, d = 0.3 + r.nextDouble() * 0.25;
            level.addParticle(milk, pos.getX() + 0.5 + Math.cos(a) * d, pos.getY() + 0.85, pos.getZ() + 0.5 + Math.sin(a) * d, 0, 0, 0);
        }
        level.addParticle(ParticleTypes.SPLASH, pos.getX() + 0.5, pos.getY() + 0.9, pos.getZ() + 0.5, 0, 0.1, 0);
        if (r.nextInt(12) == 0)
            level.playLocalSound(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, SoundEvents.WATER_AMBIENT, SoundSource.BLOCKS, 0.5f, 1.2f + r.nextFloat() * 0.2f, false);
    }
}
