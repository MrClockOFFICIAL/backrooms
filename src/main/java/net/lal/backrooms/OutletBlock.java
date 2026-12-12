package net.lal.backrooms;

import net.lal.backrooms.fisher_mill.CrawlHoleBlock;
import net.lal.backrooms.fisher_mill.MomolingEntity;
import net.lal.backrooms.momo.MomoEntities;
import net.lal.backrooms.momo.sound.MomoSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

/**
 * A wall outlet: a small, slightly yellowed duplex plate fixed low on a wall, just above the baseboard.
 *
 * <p>About one in a thousand is <i>loose</i>: something is behind it. When someone is near, it
 * trembles now and then, a quick shiver of the plate with a faint scratching, and if you punch
 * it, it bursts off the wall, leaving a ragged hole in the baseboard, and a momoling squeezes out.
 */
public class OutletBlock extends WallFixtureBlock {
    /** Something's behind this one. */
    public static final BooleanProperty LOOSE = BooleanProperty.create("loose");
    /** 0 still; 1 and 2 the plate nudged a hair either way, as it shivers. */
    public static final IntegerProperty SHAKE = IntegerProperty.create("shake", 0, 2);
    /** One outlet in this many is loose. */
    public static final int LOOSE_RARITY = 1000;
    /** How near someone has to be for it to shiver. */
    static final double NOTICE = 14;

    public OutletBlock(BlockBehaviour.Properties props) {
        super(props, 6.5, 3.5, 9.5, 8.5, 0.9);
        registerDefaultState(defaultBlockState().setValue(LOOSE, false).setValue(SHAKE, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(LOOSE, SHAKE);
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moved) {
        super.onPlace(state, level, pos, old, moved);
        if (state.getValue(LOOSE) && !old.is(this) && !level.isClientSide()) level.scheduleTick(pos, this, 20);
    }

    /** The loose ones' shivering: bursts of a few quick nudges, a second or few apart, while anyone's near. */
    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource r) {
        if (!state.getValue(LOOSE)) return;
        boolean near = level.getNearestPlayer(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, NOTICE, false) != null;
        int shake = state.getValue(SHAKE);
        if (!near) {
            if (shake != 0) level.setBlock(pos, state.setValue(SHAKE, 0), Block.UPDATE_CLIENTS);
            level.scheduleTick(pos, this, 40);
            return;
        }
        if (shake == 0) {
            if (r.nextFloat() < 0.4f) {                                             // a shiver starts
                level.setBlock(pos, state.setValue(SHAKE, 1 + r.nextInt(2)), Block.UPDATE_CLIENTS);
                level.playSound(null, pos, SoundEvents.SILVERFISH_STEP, SoundSource.BLOCKS, 0.12f, 1.6f + r.nextFloat() * 0.3f);
                level.scheduleTick(pos, this, 2);
            } else level.scheduleTick(pos, this, 20 + r.nextInt(50));
        } else if (r.nextFloat() < 0.22f) {                                         // and stops
            level.setBlock(pos, state.setValue(SHAKE, 0), Block.UPDATE_CLIENTS);
            level.scheduleTick(pos, this, 30 + r.nextInt(60));
        } else {
            level.setBlock(pos, state.setValue(SHAKE, 3 - shake), Block.UPDATE_CLIENTS);
            if (r.nextInt(3) == 0) level.playSound(null, pos, SoundEvents.SILVERFISH_STEP, SoundSource.BLOCKS, 0.08f, 1.8f);
            level.scheduleTick(pos, this, 2);
        }
    }

    @Override
    protected void attack(BlockState state, Level level, BlockPos pos, Player player) {
        if (level instanceof ServerLevel server && state.getValue(LOOSE)) burst(server, pos, state, player);
        super.attack(state, level, pos, player);
    }

    /** The outlet bursts off the wall, and a momoling squeezes out of the hole behind it. Returns the momoling. */
    public static MomolingEntity burst(ServerLevel level, BlockPos pos, BlockState state, Player who) {
        Direction facing = state.getValue(FACING);
        BlockPos behind = pos.relative(facing.getOpposite());
        int paper = CrawlHoleBlock.paperOf(level, behind, facing);
        level.levelEvent(2001, pos, Block.getId(state));                            // bits of plate
        level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        if (!level.getBlockState(behind).isAir())
            level.setBlock(behind, BackroomsMod.OUTLET_HOLE.defaultBlockState().setValue(OutletHoleBlock.FACING, facing).setValue(OutletHoleBlock.PAPER, paper), Block.UPDATE_ALL);
        double x = pos.getX() + 0.5 - facing.getStepX() * 0.3, y = pos.getY() + 0.2, z = pos.getZ() + 0.5 - facing.getStepZ() * 0.3;
        level.playSound(null, pos, SoundEvents.ITEM_BREAK.value(), SoundSource.BLOCKS, 0.9f, 0.7f);
        level.playSound(null, pos, SoundEvents.REDSTONE_TORCH_BURNOUT, SoundSource.BLOCKS, 0.6f, 1.4f);
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, x, y + 0.1, z, 14, 0.12, 0.12, 0.12, 0.25);
        level.sendParticles(ParticleTypes.SMOKE, x, y + 0.1, z, 6, 0.08, 0.08, 0.08, 0.01);
        MomolingEntity m = MomoEntities.MOMOLING.create(level, EntitySpawnReason.EVENT);
        if (m == null) return null;
        m.setHeightBlocks(0.3 + level.getRandom().nextDouble() * 0.12);             // small enough to fit through
        m.snapTo(x, pos.getY(), z, facing.toYRot(), 0);
        m.setYHeadRot(facing.toYRot());
        m.setDeltaMovement(facing.getStepX() * 0.25, 0.05, facing.getStepZ() * 0.25);   // squeezing out into the room
        m.setPersistenceRequired();
        level.addFreshEntity(m);
        level.playSound(null, pos, MomoSounds.MOMOLING_SQUEAK, SoundSource.HOSTILE, 1.0f, 1.3f);
        net.lal.backrooms.momo.sound.MimicLog.heardNear(level, net.minecraft.world.phys.Vec3.atCenterOf(pos), net.lal.backrooms.momo.sound.MimicLog.Kind.SQUEAK, 16);
        if (who != null && !who.isCreative() && !who.isSpectator()) m.anger(who);
        return m;
    }
}
