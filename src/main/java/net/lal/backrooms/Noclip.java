package net.lal.backrooms;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Flickering wallpaper: now and then in Level 0 (about one section in six), a patch of wall two blocks high
 * whose paper won't sit still. It flickers, it jumps, it buzzes faintly. It looks solid; it isn't. Walk into
 * it, all the way in, and you noclip through, out of Level 0 and into the Parking Lot.
 */
public final class Noclip {
    private Noclip() {}

    /** The wallpaper it is (index into BackroomsMod.WALLPAPERS), and whether it's the bottom block (with the baseboard). */
    public static final IntegerProperty THEME = IntegerProperty.create("theme", 0, 9);
    public static final BooleanProperty LOWER = BooleanProperty.create("lower");

    public static class Flicker extends Block {
        public Flicker(BlockBehaviour.Properties p) {
            super(p);
            registerDefaultState(stateDefinition.any().setValue(THEME, 0).setValue(LOWER, true));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            b.add(THEME, LOWER);
        }

        @Override
        protected VoxelShape getCollisionShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {
            return Shapes.empty();
        }

        @Override
        protected VoxelShape getVisualShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {
            return Shapes.empty();
        }

        @Override
        protected void entityInside(BlockState state, Level level, BlockPos pos, Entity e, InsideBlockEffectApplier applier, boolean intersects) {
            if (level instanceof ServerLevel L && e instanceof ServerPlayer p && state.getValue(LOWER)) walkedIn(L, p, pos);
        }

        @Override
        public void animateTick(BlockState s, Level level, BlockPos pos, RandomSource r) {
            if (!s.getValue(LOWER)) return;
            if (r.nextInt(12) == 0)
                level.playLocalSound(pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5, LevelSounds.FLICKER, SoundSource.BLOCKS, 0.5f, 0.9f + r.nextFloat() * 0.3f, false);
            if (r.nextInt(5) == 0)
                for (Direction d : Direction.Plane.HORIZONTAL)
                    if (level.getBlockState(pos.relative(d)).isAir())
                        level.addParticle(ParticleTypes.WHITE_ASH, pos.getX() + 0.5 + d.getStepX() * 0.55, pos.getY() + r.nextDouble() * 2, pos.getZ() + 0.5 + d.getStepZ() * 0.55, 0, 0, 0);
        }
    }

    public static final Block FLICKER = BackroomsMod.register("flickering_wallpaper", Flicker::new,
            BackroomsMod.indestructible(MapColor.SAND, SoundType.WOOL).noOcclusion().lightLevel(s -> 2));

    private static final Map<UUID, Integer> INSIDE = new HashMap<>();
    /** Test hook: how many have noclipped through. */
    public static int noclipped;

    /** Once the player's well inside the wall (their middle in the block), they're through. */
    private static void walkedIn(ServerLevel L, ServerPlayer p, BlockPos pos) {
        AABB block = new AABB(pos);
        if (!block.contains(p.getX(), pos.getY() + 0.5, p.getZ())) {
            if (INSIDE.merge(p.getUUID(), 1, Integer::sum) % 20 == 1)
                p.sendOverlayMessage(Component.literal("The wallpaper gives under your hand, like it isn't quite there."));
            return;
        }
        INSIDE.remove(p.getUUID());
        if (BackroomsReset.busy) return;
        L.playSound(null, pos, LevelSounds.FLICKER, SoundSource.BLOCKS, 1.4f, 0.6f);
        p.addEffect(new MobEffectInstance(MobEffects.NAUSEA, 100, 0, false, false));
        p.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 30, 0, false, false));
        if (net.lal.backrooms.level1.Level1.enter(p)) {
            noclipped++;
            p.sendSystemMessage(Component.literal("You press into the flickering wall, and through it, and out of Level 0 altogether.").withStyle(net.minecraft.ChatFormatting.GRAY));
        }
    }

    /** Puts a patch of flickering wallpaper (two high) on a wall of this section, somewhere with open floor in front of it. Returns where, or null. */
    public static BlockPos place(ServerLevel level, BlockPos origin, int size, int floorY, java.util.Random r, int flags) {
        for (int t = 0; t < 400; t++) {
            BlockPos q = new BlockPos(origin.getX() + 2 + r.nextInt(size - 4), floorY, origin.getZ() + 2 + r.nextInt(size - 4));
            int base = BackroomsMod.BASEBOARDS.indexOf(level.getBlockState(q).getBlock());
            int paper = BackroomsMod.WALLPAPERS.indexOf(level.getBlockState(q.above()).getBlock());
            if (base < 0 || paper < 0) continue;
            for (Direction d : Direction.Plane.HORIZONTAL) {
                BlockPos f = q.relative(d);
                if (level.getBlockState(f).isAir() && level.getBlockState(f.above()).isAir() && level.getBlockState(f.below()).is(BackroomsMod.LEVEL0_CARPET)) {
                    level.setBlock(q, FLICKER.defaultBlockState().setValue(THEME, base).setValue(LOWER, true), flags);
                    level.setBlock(q.above(), FLICKER.defaultBlockState().setValue(THEME, paper).setValue(LOWER, false), flags);
                    return q;
                }
            }
        }
        return null;
    }

    public static void clear() {
        INSIDE.clear();
    }

    public static void init() {}
}
