package net.lal.backrooms.pools;

import static net.lal.backrooms.BackroomsMod.indestructible;
import static net.lal.backrooms.BackroomsMod.register;

import java.util.List;

import net.lal.backrooms.level94.DecorBlock;
import net.lal.backrooms.sanity.Sanity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** The poolrooms dimension's blocks: tiles, slides, drains, a ladder, a manhole, and the fittings. None of it breaks in survival. */
public final class PoolBlocks {
    private PoolBlocks() {}

    private static Block tile(String name, MapColor c, int light) {
        BlockBehaviour.Properties p = indestructible(c, BlockSoundSets.STONE);
        if (light > 0) p = p.lightLevel(s -> light);
        if (light > 0 && !name.equals("pr_blue_glow")) p = p.emissiveRendering(s -> true);      // (the blue lights' bulbs glow in their model; the tile round them doesn't)
        return register(name, Block::new, p);
    }

    /** A drain in a pool's floor: stand on it, and the water takes you down to the level below. */
    public static class Drain extends Block {
        private final boolean deep;

        public Drain(BlockBehaviour.Properties p, boolean deep) {
            super(p);
            this.deep = deep;
        }

        @Override
        public void stepOn(Level level, BlockPos pos, BlockState state, Entity e) {
            if (level instanceof ServerLevel server && e instanceof ServerPlayer p && !p.isSpectator() && p.isInWater()) {
                if (deep) Poolrooms.enterFromDrain(server, p, pos);
                else Poolrooms.down(server, p, pos, "drain");
            }
        }

        @Override
        public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource r) {
            if (!level.getFluidState(pos.above()).isEmpty())
                for (int i = 0; i < (deep ? 3 : 1); i++)
                    level.addParticle(ParticleTypes.BUBBLE, pos.getX() + r.nextDouble(), pos.getY() + 1.1, pos.getZ() + r.nextDouble(), 0, -0.05, 0);
        }
    }

    /**
     * The deep doorway: a thin pane of soft light standing in a tiled frame at the bottom of the deepest old pool. Walk into it and you are in the Deep Poolrooms
     * (no teleport block to click, no drain to find). Walking through is all it takes; it has no collision.
     */
    public static class DeepDoor extends DecorBlock.Ghost {
        public DeepDoor(BlockBehaviour.Properties p) {
            super(p, 0, 0, 6, 16, 16, 10);
        }

        @Override
        protected void entityInside(BlockState state, Level level, BlockPos pos, Entity e, InsideBlockEffectApplier a, boolean b) {
            if (level instanceof ServerLevel server && e instanceof ServerPlayer p && !p.isSpectator()) Poolrooms.enterFromDrain(server, p, pos);
        }

        @Override
        public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource r) {
            if (r.nextInt(4) == 0)
                level.addParticle(ParticleTypes.END_ROD, pos.getX() + r.nextDouble(), pos.getY() + r.nextDouble(), pos.getZ() + r.nextDouble(), 0, 0.01, 0);
        }
    }

    /** The mouth of a water slide: sit in it and away you go, down to the level below. */
    public static class SlideMouth extends Block {
        private static final VoxelShape SHAPE = Block.box(0, 0, 0, 16, 2, 16);

        public SlideMouth(BlockBehaviour.Properties p) {
            super(p);
        }

        @Override
        protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {
            return SHAPE;
        }

        @Override
        protected void entityInside(BlockState state, Level level, BlockPos pos, Entity e, InsideBlockEffectApplier a, boolean b) {
            if (level instanceof ServerLevel server && e instanceof ServerPlayer p && !p.isSpectator()) Poolrooms.down(server, p, pos, "slide");
        }

        @Override
        public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource r) {
            level.addParticle(ParticleTypes.SPLASH, pos.getX() + r.nextDouble(), pos.getY() + 0.2, pos.getZ() + r.nextDouble(), 0, 0.05, 0);
        }
    }

    /** A manhole, at the top of a ladder: up and out, back to Level 0. */
    public static class Manhole extends Block {
        public Manhole(BlockBehaviour.Properties p) {
            super(p);
        }

        @Override
        protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            if (level instanceof ServerLevel && player instanceof ServerPlayer sp) Poolrooms.leave(sp);
            return InteractionResult.SUCCESS;
        }
    }

    /** What a lost-property basket, a bag or a backpack holds. */
    static List<net.minecraft.world.item.ItemStack> lost(RandomSource r) {
        List<net.minecraft.world.item.ItemStack> got = new java.util.ArrayList<>();
        if (r.nextInt(10) < 4) got.add(new net.minecraft.world.item.ItemStack(PoolItems.GOGGLES));
        if (r.nextInt(10) < 3) got.add(new net.minecraft.world.item.ItemStack(PoolItems.RING));
        if (r.nextInt(10) < 3) got.add(new net.minecraft.world.item.ItemStack(PoolItems.NOODLE));
        if (r.nextInt(10) < 3) got.add(new net.minecraft.world.item.ItemStack(PoolItems.WHISTLE));
        if (r.nextInt(10) < 6) got.add(new net.minecraft.world.item.ItemStack(PoolItems.CHLORINE_TABLETS, 1 + r.nextInt(3)));
        if (r.nextInt(10) < 4) got.add(new net.minecraft.world.item.ItemStack(net.lal.backrooms.sanity.SanityItems.ALMOND_WATER));
        if (got.isEmpty()) got.add(new net.minecraft.world.item.ItemStack(PoolItems.CHLORINE_TABLETS));
        net.lal.backrooms.cassette.Cassettes.maybe(r, got);
        net.lal.backrooms.rdd.Lore.maybe(net.lal.backrooms.rdd.Lore.POOLS, r, got);
        return got;
    }

    /** A lost-property basket: rummage through it once; swim things, mostly. */
    public static class LostProperty extends Block {
        public static final net.minecraft.world.level.block.state.properties.BooleanProperty OPENED =
                net.minecraft.world.level.block.state.properties.BooleanProperty.create("opened");
        private static final VoxelShape SHAPE = Block.box(2, 0, 2, 14, 9, 14);

        public LostProperty(BlockBehaviour.Properties p) {
            super(p);
            registerDefaultState(stateDefinition.any().setValue(OPENED, false));
        }

        @Override
        protected void createBlockStateDefinition(net.minecraft.world.level.block.state.StateDefinition.Builder<Block, BlockState> b) {
            b.add(OPENED);
        }

        @Override
        protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {
            return SHAPE;
        }

        @Override
        protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            if (!(level instanceof ServerLevel L)) return InteractionResult.SUCCESS;
            if (state.getValue(OPENED)) {
                player.sendOverlayMessage(Component.literal("Nothing left but a damp towel."));
                return InteractionResult.SUCCESS;
            }
            L.setBlock(pos, state.setValue(OPENED, true), Block.UPDATE_CLIENTS);
            RandomSource r = L.getRandom();
            List<net.minecraft.world.item.ItemStack> got = lost(r);
            for (var st : got) if (!player.getInventory().add(st)) player.spawnAtLocation(L, st);
            L.playSound(null, pos, net.lal.backrooms.Snd.WOOL_BREAK, SoundSource.BLOCKS, 1.0f, 1.0f);
            player.sendOverlayMessage(Component.literal("You rummage through damp towels. Someone left things behind."));
            return InteractionResult.SUCCESS;
        }
    }

    /** Things that bubble, splash or spray: hot-tub jets, fountains. */
    public static class Bubbler extends Block {
        private final int kind;
        private final VoxelShape shape;

        public Bubbler(BlockBehaviour.Properties p, int kind, VoxelShape shape) {
            super(p);
            this.kind = kind;
            this.shape = shape;
        }

        @Override
        protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {
            return shape;
        }

        @Override
        public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource r) {
            double x = pos.getX() + 0.5, y = pos.getY(), z = pos.getZ() + 0.5;
            if (kind == 0) {                                                     // a jet: bubbles boiling up
                for (int i = 0; i < 4; i++) level.addParticle(new net.minecraft.core.particles.BubbleColumnUpParticleOptions(0.0f), x + (r.nextDouble() - 0.5), y + 1.1, z + (r.nextDouble() - 0.5), 0, 0.1, 0);
            } else {                                                             // a fountain: spray
                for (int i = 0; i < 3; i++)
                    level.addParticle(ParticleTypes.SPLASH, x + (r.nextDouble() - 0.5) * 0.4, y + (kind == 1 ? 1.0 : 0.95), z + (r.nextDouble() - 0.5) * 0.4,
                            (r.nextDouble() - 0.5) * 0.3, 0.2, (r.nextDouble() - 0.5) * 0.3);
                if (r.nextInt(3) == 0) level.addParticle(ParticleTypes.FALLING_WATER, x + (r.nextDouble() - 0.5) * 1.6, y + 0.8, z + (r.nextDouble() - 0.5) * 1.6, 0, 0, 0);
            }
        }
    }

    /** The pool fittings on the walls: most do something small when used. */
    public static class Fitting extends DecorBlock.Ghost {
        public enum Kind { RAIL, LIFEBUOY, DEPTH_LOW, DEPTH_HIGH, SHOWER, FOUNTAIN, DRYER, FIRST_AID, SPEAKER, CLOCK, SKIMMER, TOWELS, PUMP }

        private final Kind kind;

        public Fitting(BlockBehaviour.Properties p, Kind kind, double x0, double y0, double z0, double x1, double y1, double z1) {
            super(p, x0, y0, z0, x1, y1, z1);
            this.kind = kind;
        }

        @Override
        public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource r) {
            if (kind == Kind.SHOWER && r.nextInt(3) == 0)
                level.addParticle(ParticleTypes.DRIPPING_WATER, pos.getX() + 0.5, pos.getY() + 0.65, pos.getZ() + 0.5, 0, 0, 0);
        }

        @Override
        protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            if (!(level instanceof ServerLevel L)) return InteractionResult.SUCCESS;
            RandomSource r = L.getRandom();
            String msg = switch (kind) {
                case SHOWER -> {
                    L.playSound(null, pos, PoolSounds.SHOWER, SoundSource.BLOCKS, 1.0f, 1.0f);
                    for (int i = 0; i < 40; i++)
                        L.sendParticles(ParticleTypes.FALLING_WATER, pos.getX() + 0.5 + (r.nextDouble() - 0.5), pos.getY() + 0.6, pos.getZ() + 0.5 + (r.nextDouble() - 0.5), 1, 0, 0, 0, 0);
                    player.clearFire();
                    yield "Lukewarm water, for a few seconds. It smells faintly of chlorine.";
                }
                case FOUNTAIN -> {
                    L.playSound(null, pos, SoundEvents.GENERIC_DRINK.value(), SoundSource.BLOCKS, 0.8f, 1.1f);
                    Sanity.add(player, 3);
                    net.lal.backrooms.level1.Thirst.add(player, 15);
                    yield "Cold, clean, and it tastes of nothing at all.";
                }
                case DRYER -> {
                    L.playSound(null, pos, PoolSounds.DRYER, SoundSource.BLOCKS, 1.0f, 1.0f);
                    yield "It roars for half a minute. Nobody's hands are under it.";
                }
                case FIRST_AID -> {
                    long now = L.getGameTime();
                    String key = pos.asLong() + "";
                    if (Poolrooms.firstAidUsed(L, pos)) yield "Empty, but for a roll of tape.";
                    Poolrooms.useFirstAid(L, pos);
                    player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 200, 1));
                    net.minecraft.world.item.ItemStack t = new net.minecraft.world.item.ItemStack(PoolItems.CHLORINE_TABLETS, 2);
                    if (!player.getInventory().add(t)) player.spawnAtLocation(L, t);
                    L.playSound(null, pos, SoundEvents.IRON_TRAPDOOR_OPEN, SoundSource.BLOCKS, 0.7f, 1.4f);
                    yield "Plasters, antiseptic, and two chlorine tablets in a little tub. You patch yourself up.";
                }
                case SPEAKER -> {
                    L.playSound(null, pos, PoolSounds.CHIME, SoundSource.BLOCKS, 1.2f, 1.0f);
                    yield "Three soft chimes. Then nothing; no announcement.";
                }
                case PUMP -> {
                    L.playSound(null, pos, PoolSounds.PUMP, SoundSource.BLOCKS, 1.0f, 1.0f);
                    yield "Somewhere in the walls, a pump thuds into life, runs a while, and stops.";
                }
                case CLOCK -> "It's stopped, at ten to two.";
                case LIFEBUOY -> "It's bolted to the wall.";
                case DEPTH_LOW -> "0.9 metres. It's deeper than that.";
                case DEPTH_HIGH -> "3.0 metres. It's deeper than that.";
                case SKIMMER -> "A long pole and a net; nothing in it but a leaf, from somewhere.";
                case TOWELS -> "Damp, and they smell of chlorine. Someone's been here. Or no one has, for a long time.";
                case RAIL -> "Cold steel, slick with condensation.";
            };
            player.sendOverlayMessage(Component.literal(msg));
            return InteractionResult.SUCCESS;
        }
    }

    private static BlockBehaviour.Properties props(MapColor c, net.minecraft.resources.ResourceKey<net.minecraft.world.level.block.sounds.BlockSoundSet> s) {
        return indestructible(c, s).noOcclusion().noCollision();
    }

    private static Block fitting(String name, Fitting.Kind kind, MapColor c, net.minecraft.resources.ResourceKey<net.minecraft.world.level.block.sounds.BlockSoundSet> s, double x0, double y0, double z0, double x1, double y1, double z1) {
        return register(name, p -> new Fitting(p, kind, x0, y0, z0, x1, y1, z1), props(c, s));
    }

    // tiles
    public static final Block TILE_CREAM = tile("pr_tile_cream", MapColor.SAND, 0), TILE_MINT = tile("pr_tile_mint", MapColor.COLOR_LIGHT_GREEN, 0),
            CHECKER = tile("pr_checker", MapColor.WOOD, 0), TILE_GLOW = tile("pr_tile_glow", MapColor.SNOW, 15), BLUE_GLOW = tile("pr_blue_glow", MapColor.COLOR_LIGHT_BLUE, 12),
            TILE_BLUE = tile("pr_tile_blue", MapColor.COLOR_BLUE, 0), GROTTO = tile("pr_grotto", MapColor.COLOR_BLUE, 0), BALCONY = tile("pr_balcony_light", MapColor.SNOW, 13);
    public static final List<Block> SLIDES = List.of(tile("pr_slide_red", MapColor.COLOR_RED, 0), tile("pr_slide_yellow", MapColor.COLOR_YELLOW, 0),
            tile("pr_slide_blue", MapColor.COLOR_BLUE, 0), tile("pr_slide_green", MapColor.COLOR_GREEN, 0));
    // the ways about
    public static final Block DRAIN = register("pr_drain", p -> new Drain(p, false), indestructible(MapColor.METAL, BlockSoundSets.METAL));
    public static final Block DEEP_DRAIN = register("pr_deep_drain", p -> new Drain(p, true), indestructible(MapColor.COLOR_BLACK, BlockSoundSets.METAL));
    public static final Block DEEP_DOOR = register("pr_deep_door", DeepDoor::new,
            indestructible(MapColor.SNOW, BlockSoundSets.STONE).noOcclusion().noCollision().lightLevel(s -> 14).emissiveRendering(s -> true));
    public static final Block MANHOLE = register("pr_manhole", Manhole::new, indestructible(MapColor.METAL, BlockSoundSets.METAL));
    /** A piece of a tunnel's smooth vaulted ceiling (see VaultBlock). */
    public static final Block VAULT = register("pr_vault", VaultBlock::new, indestructible(MapColor.SNOW, BlockSoundSets.STONE).noOcclusion());
    public static final Block SLIDE_MOUTH = register("pr_slide_mouth", SlideMouth::new, indestructible(MapColor.COLOR_YELLOW, BlockSoundSets.STONE).noOcclusion());
    public static final Block LADDER = register("pr_ladder", LadderBlock::new, indestructible(MapColor.METAL, BlockSoundSets.METAL).noOcclusion());
    // things on the floor and in the water
    public static final Block JET = register("pr_jet", p -> new Bubbler(p, 0, Shapes.block()), indestructible(MapColor.SNOW, BlockSoundSets.STONE));
    public static final Block MUSHROOM = register("pr_mushroom_fountain", p -> new Bubbler(p, 1, Block.box(1, 0, 1, 15, 15, 15)),
            indestructible(MapColor.COLOR_RED, BlockSoundSets.STONE).noOcclusion());
    public static final Block ROCK_FOUNTAIN = register("pr_rock_fountain", p -> new Bubbler(p, 2, Block.box(1, 0, 2, 15, 15, 14)),
            indestructible(MapColor.STONE, BlockSoundSets.STONE).noOcclusion());
    public static final Block BALL_RED = register("pr_ball_red", p -> new Bubbler(p, 3, Block.box(3, 0, 3, 13, 8.5, 13)) {
        @Override
        public void animateTick(BlockState s, Level l, BlockPos q, RandomSource r) {}
    }, indestructible(MapColor.COLOR_RED, BlockSoundSets.WOOL).noOcclusion().noCollision());
    public static final Block BALL_BLUE = register("pr_ball_blue", p -> new Bubbler(p, 3, Block.box(3, 0, 3, 13, 8.5, 13)) {
        @Override
        public void animateTick(BlockState s, Level l, BlockPos q, RandomSource r) {}
    }, indestructible(MapColor.COLOR_BLUE, BlockSoundSets.WOOL).noOcclusion().noCollision());
    public static final Block DECK_CHAIR = register("pr_deck_chair", p -> new DecorBlock(p, 2, 0, 1, 14, 9, 15), indestructible(MapColor.COLOR_BLUE, BlockSoundSets.WOOD).noOcclusion());
    public static final Block LIFEGUARD_CHAIR = register("pr_lifeguard_chair", p -> new DecorBlock(p, 2, 0, 2, 14, 16, 14), indestructible(MapColor.SNOW, BlockSoundSets.WOOD).noOcclusion());
    public static final Block LOST_PROPERTY = register("pr_lost_property", LostProperty::new, indestructible(MapColor.METAL, BlockSoundSets.METAL).noOcclusion());
    // on the walls
    public static final Block RAIL = fitting("pr_rail", Fitting.Kind.RAIL, MapColor.METAL, BlockSoundSets.METAL, 2, 2, 13, 14, 14, 16);
    public static final Block LIFEBUOY = fitting("pr_lifebuoy", Fitting.Kind.LIFEBUOY, MapColor.COLOR_RED, BlockSoundSets.WOOL, 1, 1, 15, 15, 16, 16);
    public static final Block DEPTH_LOW = fitting("pr_depth_low", Fitting.Kind.DEPTH_LOW, MapColor.SNOW, BlockSoundSets.STONE, 2, 4, 15.5, 14, 12, 16);
    public static final Block DEPTH_HIGH = fitting("pr_depth_high", Fitting.Kind.DEPTH_HIGH, MapColor.SNOW, BlockSoundSets.STONE, 2, 4, 15.5, 14, 12, 16);
    public static final Block SHOWER = fitting("pr_shower", Fitting.Kind.SHOWER, MapColor.METAL, BlockSoundSets.METAL, 5, 2, 9, 11, 14, 16);
    public static final Block DRINKING_FOUNTAIN = fitting("pr_drinking_fountain", Fitting.Kind.FOUNTAIN, MapColor.METAL, BlockSoundSets.METAL, 3, 6, 8, 13, 12, 16);
    public static final Block HAND_DRYER = fitting("pr_hand_dryer", Fitting.Kind.DRYER, MapColor.SNOW, BlockSoundSets.METAL, 3, 5, 10, 13, 13, 16);
    public static final Block FIRST_AID = fitting("pr_first_aid", Fitting.Kind.FIRST_AID, MapColor.SNOW, BlockSoundSets.METAL, 3, 3, 12, 13, 13, 16);
    public static final Block SPEAKER = fitting("pr_speaker", Fitting.Kind.SPEAKER, MapColor.METAL, BlockSoundSets.METAL, 3, 3, 13, 13, 13, 16);
    public static final Block CLOCK = fitting("pr_clock", Fitting.Kind.CLOCK, MapColor.COLOR_BLUE, BlockSoundSets.STONE, 2, 2, 15, 14, 14, 16);
    public static final Block SKIMMER = fitting("pr_skimmer", Fitting.Kind.SKIMMER, MapColor.COLOR_BLUE, BlockSoundSets.METAL, 4, 0, 10, 12, 16, 16);
    public static final Block TOWELS = fitting("pr_towel_hook", Fitting.Kind.TOWELS, MapColor.COLOR_RED, BlockSoundSets.WOOL, 1, 3, 14, 15, 13, 16);
    public static final Block PUMP_PANEL = fitting("pr_pump_panel", Fitting.Kind.PUMP, MapColor.METAL, BlockSoundSets.METAL, 2, 2, 14, 14, 14, 16);

    public static final List<Block> FITTINGS = List.of(RAIL, LIFEBUOY, DEPTH_LOW, DEPTH_HIGH, SHOWER, DRINKING_FOUNTAIN, HAND_DRYER, FIRST_AID, SPEAKER, CLOCK, SKIMMER, TOWELS, PUMP_PANEL);
    public static final List<Block> ALL = List.of(TILE_CREAM, TILE_MINT, CHECKER, TILE_GLOW, BLUE_GLOW, TILE_BLUE, GROTTO, BALCONY, SLIDES.get(0), SLIDES.get(1), SLIDES.get(2),
            SLIDES.get(3), DRAIN, DEEP_DRAIN, DEEP_DOOR, MANHOLE, SLIDE_MOUTH, LADDER, JET, MUSHROOM, ROCK_FOUNTAIN, BALL_RED, BALL_BLUE, DECK_CHAIR, LIFEGUARD_CHAIR, LOST_PROPERTY, RAIL, LIFEBUOY,
            DEPTH_LOW, DEPTH_HIGH, SHOWER, DRINKING_FOUNTAIN, HAND_DRYER, FIRST_AID, SPEAKER, CLOCK, SKIMMER, TOWELS, PUMP_PANEL);

    public static void init() {}
}
