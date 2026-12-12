package net.lal.backrooms.level0;

import static net.lal.backrooms.BackroomsMod.indestructible;
import static net.lal.backrooms.BackroomsMod.register;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** The blocks of Level 0.11 "Water Damage" (tools/make_level0_water.py). The level's own walls: not craftable, not breakable. */
public final class WaterBlocks {
    private WaterBlocks() {}

    public static final List<Block> ALL = new ArrayList<>();

    private static Block solid(String name, MapColor color, net.minecraft.resources.ResourceKey<net.minecraft.world.level.block.sounds.BlockSoundSet> sound) {
        Block b = register(name, Block::new, indestructible(color, sound));
        ALL.add(b);
        return b;
    }

    public static final Block DAMP_LOW = solid("water_damp_low", MapColor.SAND, BlockSoundSets.WOOL);
    public static final Block DAMP_HIGH = solid("water_damp_high", MapColor.SAND, BlockSoundSets.WOOL);
    public static final Block PEELING = solid("water_peeling", MapColor.SAND, BlockSoundSets.WOOL);
    public static final Block MOULD_DOTS = solid("water_mould_dots", MapColor.COLOR_GREEN, BlockSoundSets.WOOL);
    public static final Block WAINSCOT = solid("water_wainscot", MapColor.WOOD, BlockSoundSets.WOOD);
    public static final Block MOULD_PLASTER = solid("water_mould_plaster", MapColor.COLOR_LIGHT_GREEN, BlockSoundSets.STONE);
    public static final Block CONCRETE_STAINED = solid("water_concrete_stained", MapColor.COLOR_YELLOW, BlockSoundSets.STONE);
    public static final Block FLOOR_CONCRETE = solid("water_floor_concrete", MapColor.COLOR_YELLOW, BlockSoundSets.STONE);
    public static final Block FLOOR_TERRACOTTA = solid("water_floor_terracotta", MapColor.TERRACOTTA_ORANGE, BlockSoundSets.STONE);
    public static final Block FLOOR_MOSSY = solid("water_floor_mossy", MapColor.COLOR_GREEN, BlockSoundSets.MOSS);
    /**
     * A patch of rotten floor on the main level of Level 0, over a Water Damage room: it looks like dark, stained carpet, and
     * gives way a moment after something stands on it (dropping you into the room below).
     */
    public static final Block FLOOR_ROTTEN = register("water_floor_rotten", RottenFloor::new, indestructible(MapColor.COLOR_BROWN, BlockSoundSets.MOSS));

    public static class RottenFloor extends Block {
        public RottenFloor(BlockBehaviour.Properties props) {
            super(props);
        }

        @Override
        public void stepOn(Level level, BlockPos pos, BlockState state, Entity entity) {
            if (!level.isClientSide() && entity instanceof net.minecraft.world.entity.LivingEntity && !entity.isShiftKeyDown() && level instanceof net.minecraft.server.level.ServerLevel s)
                s.scheduleTick(pos, this, 10);
            super.stepOn(level, pos, state, entity);
        }

        @Override
        protected void tick(BlockState state, net.minecraft.server.level.ServerLevel level, BlockPos pos, net.minecraft.util.RandomSource r) {
            // the whole patch goes: itself and the rotten blocks touching it
            level.playSound(null, pos, net.minecraft.sounds.SoundEvents.WOOD_BREAK, net.minecraft.sounds.SoundSource.BLOCKS, 1.0f, 0.6f);
            for (int dx = -2; dx <= 2; dx++)
                for (int dz = -2; dz <= 2; dz++) {
                    BlockPos q = pos.offset(dx, 0, dz);
                    if (level.getBlockState(q).is(this)) level.setBlock(q, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 3);
                }
        }
    }

    public static final Block FLOOR_WET = solid("water_floor_wet", MapColor.COLOR_GRAY, BlockSoundSets.STONE);
    public static final Block CEILING_STAINED = solid("water_ceiling_stained", MapColor.SAND, BlockSoundSets.STONE);
    public static final Block CEILING_POPCORN = solid("water_ceiling_popcorn", MapColor.SAND, BlockSoundSets.STONE);
    public static final Block CEILING_JOISTS = solid("water_ceiling_joists", MapColor.WOOD, BlockSoundSets.WOOD);

    /** The ankle-deep film of standing water: no collision, slows you a little. It does not flow. */
    public static class Film extends Block {
        private static final VoxelShape SHAPE = Block.box(0, 0, 0, 16, 2, 16);

        public Film(BlockBehaviour.Properties props) {
            super(props);
        }

        @Override
        protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
            return SHAPE;
        }

        @Override
        protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity, InsideBlockEffectApplier fx, boolean b) {
            entity.makeStuckInBlock(state, new Vec3(0.86, 1.0, 0.86));
        }

        /** Fill a bottle from the floodwater: it's the same grey water as Level 1's puddles (and gives Hydrolitis the same way). */
        @Override
        protected net.minecraft.world.InteractionResult useItemOn(net.minecraft.world.item.ItemStack stack, BlockState state, Level level, BlockPos pos,
                net.minecraft.world.entity.player.Player player, net.minecraft.world.InteractionHand hand, net.minecraft.world.phys.BlockHitResult hit) {
            if (!stack.is(net.minecraft.world.item.Items.GLASS_BOTTLE)) return net.minecraft.world.InteractionResult.TRY_WITH_EMPTY_HAND;
            if (!level.isClientSide()) {
                player.setItemInHand(hand, net.minecraft.world.item.ItemUtils.createFilledResult(stack, player,
                        new net.minecraft.world.item.ItemStack(net.lal.backrooms.level1.Level1Items.PUDDLE_WATER)));
                level.playSound(null, pos, net.minecraft.sounds.SoundEvents.BOTTLE_FILL, net.minecraft.sounds.SoundSource.BLOCKS, 1.0f, 0.7f);
                player.sendOverlayMessage(net.minecraft.network.chat.Component.literal("Cold, and it smells of wet plaster. You probably shouldn't."));
            }
            return net.minecraft.world.InteractionResult.SUCCESS;
        }
    }

    public static final Block FILM = register("water_film", Film::new, indestructible(MapColor.WATER, BlockSoundSets.MUD).noOcclusion().noCollision());

    /** The painted arrows (variant 0 bends right, 1 left, 2 and 3 are the same crossed out). */
    public static final Block ARROW = register("water_arrow", net.lal.backrooms.fisher_mill.WallDecalBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK).strength(-1, 3600000).sound(BlockSoundSets.STONE).noOcclusion().noCollision());

    /** A loose sheet left on a floor down here: take it to read it (rdd/Lore place "water", tools/stories_water.py). Looks like the Clock Dimension's sheet. */
    public static final Block PAPER = register("water_paper", p -> new net.lal.backrooms.dreamworld.DreamPaper(p) {
        @Override
        protected String place() {
            return net.lal.backrooms.rdd.Lore.WATER;
        }
    }, BlockBehaviour.Properties.of().mapColor(MapColor.SAND).sound(BlockSoundSets.WOOL).noCollision().instabreak().noOcclusion()
            .pushReaction(net.minecraft.world.level.material.PushReaction.POPPED));

    static {
        ALL.add(FLOOR_ROTTEN);
        ALL.add(FILM);
        ALL.add(ARROW);
    }

    private static final java.util.Set<Block> WALLS = java.util.Set.copyOf(ALL);

    /** Whether this block is one of Water Damage's own. */
    public static boolean is(Block b) {
        return WALLS.contains(b);
    }

    public static void init() {}
}
