package net.lal.backrooms.nirvana;

import static net.lal.backrooms.BackroomsMod.register;

import java.util.ArrayList;
import java.util.List;

import com.mojang.serialization.MapCodec;
import net.fabricmc.fabric.api.registry.FlammableBlockRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.FlowerPotBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.BlockHitResult;

/**
 * The hemp family. Everything here is breakable and flammable (unlike the Backrooms' own blocks): the plants, 17 burlaps and 17 woven
 * burlaps, two crates, and the THC block, which when lit does not explode, it puffs out a cloud of Peace.
 */
public final class NirvanaBlocks {
    public static final List<Block> ALL = new ArrayList<>();
    public static final List<Block> BURLAP = new ArrayList<>(), WOVEN = new ArrayList<>();

    private static MapColor dyeMap(net.minecraft.world.item.DyeColor c) {
        MapColor[] m = {MapColor.SNOW, MapColor.COLOR_ORANGE, MapColor.COLOR_MAGENTA, MapColor.COLOR_LIGHT_BLUE, MapColor.COLOR_YELLOW, MapColor.COLOR_LIGHT_GREEN,
                MapColor.COLOR_PINK, MapColor.COLOR_GRAY, MapColor.COLOR_LIGHT_GRAY, MapColor.COLOR_CYAN, MapColor.COLOR_PURPLE, MapColor.COLOR_BLUE,
                MapColor.COLOR_BROWN, MapColor.COLOR_GREEN, MapColor.COLOR_RED, MapColor.COLOR_BLACK};
        return m[c.getId()];
    }

    public static final Block HEMP_CROP = reg("hemp", HempCrop::new, BlockBehaviour.Properties.of().mapColor(MapColor.PLANT).noCollision().randomTicks().instabreak().sound(BlockSoundSets.CROP).pushReaction(PushReaction.POPPED), false);
    public static final Block WILD_HEMP = reg("wild_hemp", p -> new Plant(p), BlockBehaviour.Properties.of().mapColor(MapColor.PLANT).noCollision().instabreak().sound(BlockSoundSets.GRASS).offsetType(BlockBehaviour.OffsetType.XZ).pushReaction(PushReaction.POPPED), true);
    public static final Block POTTED_WILD_HEMP = reg("potted_wild_hemp", p -> new FlowerPotBlock(WILD_HEMP, p), BlockBehaviour.Properties.of().instabreak().noOcclusion().pushReaction(PushReaction.POPPED), false);
    public static final Block BLISS_BLOOM = reg("bliss_bloom", Bloom::new, BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PURPLE).noCollision().instabreak().sound(BlockSoundSets.GRASS).offsetType(BlockBehaviour.OffsetType.XZ).pushReaction(PushReaction.POPPED), true);
    public static final Block HEMP_CRATE = reg("hemp_crate", p -> new Crate(p), BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(1.5f).sound(BlockSoundSets.WOOD), true);
    public static final Block WEED_CRATE = reg("weed_crate", p -> new Crate(p), BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GREEN).strength(1.5f).sound(BlockSoundSets.WOOD), true);
    /** A bong set down on a block (no item of its own: the bong item places it). */
    public static final Block PLACED_BONG = reg("placed_bong", PlacedBongBlock::new, BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_LIGHT_BLUE).strength(0.5f).sound(BlockSoundSets.GLASS).noOcclusion(), false);
    public static final Block THC = reg("thc", Thc::new, BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GREEN).strength(0.5f).sound(BlockSoundSets.GRASS), true);

    static {
        BURLAP.add(reg("hemp_burlap", Block::new, BlockBehaviour.Properties.of().mapColor(MapColor.SAND).strength(0.8f).sound(BlockSoundSets.WOOL), true));
        WOVEN.add(reg("woven_burlap", RotatedPillarBlock::new, BlockBehaviour.Properties.of().mapColor(MapColor.SAND).strength(0.8f).sound(BlockSoundSets.WOOL), true));
        for (DyeColor c : DyeColor.values()) {
            BURLAP.add(reg(c.getName() + "_hemp_burlap", Block::new, BlockBehaviour.Properties.of().mapColor(dyeMap(c)).strength(0.8f).sound(BlockSoundSets.WOOL), true));
            WOVEN.add(reg(c.getName() + "_woven_burlap", RotatedPillarBlock::new, BlockBehaviour.Properties.of().mapColor(dyeMap(c)).strength(0.8f).sound(BlockSoundSets.WOOL), true));
        }
    }

    private static Block reg(String name, java.util.function.Function<BlockBehaviour.Properties, Block> f, BlockBehaviour.Properties p, boolean item) {
        Block b;
        if (item) b = register(name, f, p);
        else {
            net.minecraft.resources.ResourceKey<Block> key = net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.BLOCK,
                    net.minecraft.resources.Identifier.fromNamespaceAndPath(net.lal.backrooms.BackroomsMod.MOD_ID, name));
            b = net.minecraft.core.Registry.register(net.minecraft.core.registries.BuiltInRegistries.BLOCK, key, f.apply(p.setId(key)));
        }
        if (item) ALL.add(b);
        return b;
    }

    /** The crop: three pictures over eight growth steps. Drops come from its loot table. */
    public static class HempCrop extends CropBlock {
        public HempCrop(BlockBehaviour.Properties p) {
            super(p);
        }

        @Override
        protected ItemLike getBaseSeedId() {
            return NirvanaItems.HEMP_SEEDS;
        }
    }

    public static class Plant extends BushBlock {

        public Plant(BlockBehaviour.Properties p) {
            super(p);
        }

    }

    public static class Bloom extends DoublePlantBlock {

        public Bloom(BlockBehaviour.Properties p) {
            super(p);
        }

    }

    public static class Crate extends HorizontalDirectionalBlock {

        public Crate(BlockBehaviour.Properties p) {
            super(p);
            registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
        }


        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            b.add(FACING);
        }

        @Override
        public BlockState getStateForPlacement(BlockPlaceContext c) {
            return defaultBlockState().setValue(FACING, c.getHorizontalDirection().getOpposite());
        }
    }

    /** THC: lit (fire, flint and steel, a fire charge, or redstone) it puffs out a cloud of Peace instead of exploding. */
    public static class Thc extends Block {
        public Thc(BlockBehaviour.Properties p) {
            super(p);
        }

        public static void puff(Level level, BlockPos pos) {
            if (!(level instanceof ServerLevel L)) return;
            level.removeBlock(pos, false);
            cloud(L, pos.getX() + 0.5, pos.getY() + 0.3, pos.getZ() + 0.5);
        }

        /** The cloud itself: a Peace cloud 3.5 blocks wide that thins out over 20 seconds, with smoke and a soft whump. */
        public static void cloud(ServerLevel L, double x, double y, double z) {
            AreaEffectCloud cloud = new AreaEffectCloud(L, x, y, z);
            cloud.setRadius(3.5f);
            cloud.setDuration(400);
            cloud.setRadiusPerTick(-3.5f / 400f);
            cloud.addEffect(new MobEffectInstance(NirvanaEffects.PEACE, 200, 0));
            cloud.setCustomParticle(ParticleTypes.CLOUD);
            L.addFreshEntity(cloud);
            L.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, x, y + 0.5, z, 30, 0.6, 0.4, 0.6, 0.02);
            L.playSound(null, x, y, z, NirvanaSounds.PUFF, net.minecraft.sounds.SoundSource.BLOCKS, 1f, 1f);
        }

        @Override
        protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, net.minecraft.world.InteractionHand hand, BlockHitResult hit) {
            if (stack.is(Items.FLINT_AND_STEEL) || stack.is(Items.FIRE_CHARGE)) {
                puff(level, pos);
                if (!player.isCreative()) {
                    if (stack.is(Items.FLINT_AND_STEEL)) stack.hurtAndBreak(1, player, hand);
                    else stack.shrink(1);
                }
                return InteractionResult.SUCCESS;
            }
            return super.useItemOn(stack, state, level, pos, player, hand, hit);
        }

        @Override
        protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, net.minecraft.world.level.redstone.Orientation orientation, boolean moved) {
            if (level.hasNeighborSignal(pos)) puff(level, pos);
        }
    }

    public static void init() {
        FlammableBlockRegistry r = FlammableBlockRegistry.getDefaultInstance();
        for (Block b : BURLAP) r.add(b, 30, 60);
        for (Block b : WOVEN) r.add(b, 30, 60);
        r.add(HEMP_CRATE, 5, 20);
        r.add(WEED_CRATE, 5, 20);
        r.add(THC, 15, 100);
        r.add(WILD_HEMP, 60, 100);
        r.add(BLISS_BLOOM, 60, 100);
    }

    private NirvanaBlocks() {}
}
