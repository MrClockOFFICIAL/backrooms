package net.lal.backrooms.fisher_mill;

import net.lal.backrooms.BackroomsMod;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The air of an asbestos area: invisible, with white fibres drifting through it. Breathe it
 * (walk through it) and you catch Fisher Mill's Disease, which lasts a while after you leave.
 */
public class AsbestosAirBlock extends Block {
    /** How long the disease lasts after your last breath of the stuff. */
    public static final int DURATION = 20 * 60 * 3;

    public AsbestosAirBlock(BlockBehaviour.Properties props) {
        super(props);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return Shapes.empty();
    }

    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity, InsideBlockEffectApplier effects, boolean precise) {
        if (level.isClientSide() || !(entity instanceof ServerPlayer player) || player.isCreative() || player.isSpectator()) return;
        var mask = player.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.HEAD);
        if (mask.is(FisherMillItems.RESPIRATOR)) {                                   // the respirator keeps it out, and slowly clogs
            if (player.tickCount % 40 == 0) mask.hurtAndBreak(1, player, net.minecraft.world.entity.EquipmentSlot.HEAD);
            return;
        }
        MobEffectInstance cur = player.getEffect(BackroomsMod.FISHER_MILLS_DISEASE);
        if (cur == null) player.sendOverlayMessage(Component.literal("The air is full of white fibres. Your chest tightens..."));
        // top it back up, keeping the 10-second rhythm of the damage
        int step = FisherMillsDisease.INTERVAL;
        if (cur == null) player.addEffect(new MobEffectInstance(BackroomsMod.FISHER_MILLS_DISEASE, DURATION, 0, false, true, true));
        else if (cur.getDuration() <= DURATION - step) {
            int d = cur.getDuration() + (DURATION - cur.getDuration()) / step * step;
            player.removeEffect(BackroomsMod.FISHER_MILLS_DISEASE);
            player.addEffect(new MobEffectInstance(BackroomsMod.FISHER_MILLS_DISEASE, d, 0, false, true, true));
        }
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource r) {
        if (r.nextInt(3) != 0) return;
        level.addParticle(ParticleTypes.WHITE_ASH, pos.getX() + r.nextDouble(), pos.getY() - 1 + r.nextDouble() * 5, pos.getZ() + r.nextDouble(),
                0, 0, 0);
    }
}
