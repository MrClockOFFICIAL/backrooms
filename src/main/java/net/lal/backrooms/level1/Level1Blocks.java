package net.lal.backrooms.level1;

import static net.lal.backrooms.BackroomsMod.indestructible;
import static net.lal.backrooms.BackroomsMod.register;

import java.util.ArrayList;
import java.util.List;

import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.level94.DecorBlock;
import net.lal.backrooms.level94.VehicleBlock;
import net.lal.backrooms.lights.Lights;
import net.lal.backrooms.sanity.SanityItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Level 1's blocks: a concrete parking garage's. Like the rest of the backrooms, none of it can be broken in survival. */
public final class Level1Blocks {
    private Level1Blocks() {}

    private static Block cube(String name, MapColor c) {
        return register(name, Block::new, indestructible(c, BlockSoundSets.STONE));
    }

    /** A full block with a direction along the ground (the painted parking lines). */
    public static class AxisCube extends Block {
        public static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.HORIZONTAL_AXIS;

        public AxisCube(BlockBehaviour.Properties p) {
            super(p);
            registerDefaultState(stateDefinition.any().setValue(AXIS, Direction.Axis.Z));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            b.add(AXIS);
        }

        @Override
        public BlockState getStateForPlacement(BlockPlaceContext ctx) {
            return defaultBlockState().setValue(AXIS, ctx.getHorizontalDirection().getAxis());
        }
    }

    /** Something slung under the ceiling along x or z: a duct, a pipe, a cable tray, a light. You walk under it, never into it. */
    public static class Overhead extends Block {
        public static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.HORIZONTAL_AXIS;
        private final VoxelShape x, z;

        public Overhead(BlockBehaviour.Properties p, double y0, double w0, double w1) {
            super(p);
            x = Block.box(0, y0, w0, 16, 16, w1);
            z = Block.box(w0, y0, 0, w1, 16, 16);
            registerDefaultState(stateDefinition.any().setValue(AXIS, Direction.Axis.X));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            b.add(AXIS);
        }

        @Override
        public BlockState getStateForPlacement(BlockPlaceContext ctx) {
            return defaultBlockState().setValue(AXIS, ctx.getHorizontalDirection().getAxis());
        }

        @Override
        protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {
            return s.getValue(AXIS) == Direction.Axis.X ? x : z;
        }

        @Override
        protected VoxelShape getCollisionShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {
            return Shapes.empty();
        }
    }

    /** A fluorescent tube: lit, or (in a blackout) dead. */
    public static class Tube extends Overhead {
        public static final BooleanProperty LIT = BlockStateProperties.LIT;

        public Tube(BlockBehaviour.Properties p) {
            super(p, 12, 5, 11);
            registerDefaultState(stateDefinition.any().setValue(AXIS, Direction.Axis.X).setValue(LIT, true));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            b.add(AXIS, LIT);
        }
    }

    /** A red sprinkler pipe; most of them leak a little. */
    public static class LeakyPipe extends Overhead {
        public LeakyPipe(BlockBehaviour.Properties p) {
            super(p, 13, 7, 9);
        }

        @Override
        public void animateTick(BlockState state, Level level, BlockPos pos, net.minecraft.util.RandomSource r) {
            if (r.nextInt(6) == 0 && Math.floorMod(pos.getX() * 7 + pos.getZ() * 3, 5) == 0)
                level.addParticle(net.minecraft.core.particles.ParticleTypes.DRIPPING_WATER, pos.getX() + 0.5, pos.getY() + 0.78, pos.getZ() + 0.5, 0, 0, 0);
        }
    }

    /** A shallow puddle on the concrete. Never quite dries up. Don't drink it (you can, with a bottle, but don't). */
    public static class Puddle extends Block {
        private static final VoxelShape SHAPE = Block.box(0, 0, 0, 16, 0.4, 16);

        public Puddle(BlockBehaviour.Properties p) {
            super(p);
        }

        @Override
        protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {
            return SHAPE;
        }

        @Override
        protected VoxelShape getCollisionShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {
            return Shapes.empty();
        }

        /** In the heat, or the fog, they steam. */
        @Override
        public void animateTick(BlockState state, Level level, BlockPos pos, net.minecraft.util.RandomSource r) {
            float heat = (Level1.clientHeat - 34) / 16f, fog = Level1.clientFog;
            if (r.nextFloat() < Math.max(heat, fog * 0.6f))
                level.addParticle(net.minecraft.core.particles.ParticleTypes.CLOUD, pos.getX() + r.nextDouble(), pos.getY() + 0.1, pos.getZ() + r.nextDouble(),
                        0, 0.02 + r.nextDouble() * 0.02, 0);
        }

        @Override
        protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
            if (!stack.is(Items.GLASS_BOTTLE)) return InteractionResult.TRY_WITH_EMPTY_HAND;
            if (!level.isClientSide()) {
                player.setItemInHand(hand, ItemUtils.createFilledResult(stack, player, new ItemStack(Level1Items.PUDDLE_WATER)));
                level.playSound(null, pos, SoundEvents.BOTTLE_FILL, SoundSource.BLOCKS, 1.0f, 0.8f);
                player.sendOverlayMessage(Component.literal("Grey, warm, and it smells of rust. You probably shouldn't."));
            }
            return InteractionResult.SUCCESS;
        }
    }

    /** A working outlet. Hold a flashlight to it and the battery charges right up. */
    public static class Outlet extends DecorBlock {
        public Outlet(BlockBehaviour.Properties p) {
            super(p, 5, 4, 15, 11, 12, 16);
        }

        @Override
        protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
            if (!stack.is(Lights.FLASHLIGHT)) return InteractionResult.TRY_WITH_EMPTY_HAND;
            if (!level.isClientSide()) {
                if (stack.getDamageValue() == 0) player.sendOverlayMessage(Component.literal("It's already fully charged."));
                else {
                    stack.setDamageValue(0);
                    level.playSound(null, pos, SoundEvents.BEACON_POWER_SELECT, SoundSource.BLOCKS, 0.4f, 2.0f);
                    player.sendOverlayMessage(Component.literal("It hums, sparks once, and the flashlight's battery is full."));
                }
            }
            return InteractionResult.SUCCESS;
        }
    }

    /** A maintenance locker, padlocked. A crowbar opens it, once. */
    public static class Locker extends DecorBlock {
        public static final BooleanProperty OPENED = BooleanProperty.create("opened");

        public Locker(BlockBehaviour.Properties p) {
            super(p, 1, 0, 3, 15, 16, 16);
            registerDefaultState(defaultBlockState().setValue(OPENED, false));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            super.createBlockStateDefinition(b);
            b.add(OPENED);
        }

        @Override
        protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
            if (!stack.is(Level1Items.CROWBAR)) return InteractionResult.TRY_WITH_EMPTY_HAND;
            if (level instanceof ServerLevel server) {
                if (state.getValue(OPENED)) {
                    player.sendOverlayMessage(Component.literal("Already pried open, and emptied."));
                    return InteractionResult.SUCCESS;
                }
                server.setBlock(pos, state.setValue(OPENED, true), Block.UPDATE_CLIENTS);
                stack.hurtAndBreak(1, player, hand == InteractionHand.MAIN_HAND ? net.minecraft.world.entity.EquipmentSlot.MAINHAND : net.minecraft.world.entity.EquipmentSlot.OFFHAND);
                server.playSound(null, pos, SoundEvents.IRON_DOOR_OPEN, SoundSource.BLOCKS, 1.0f, 0.7f);
                for (ItemStack s : loot(server.getRandom())) if (!player.getInventory().add(s)) player.spawnAtLocation(server, s);
                player.sendOverlayMessage(Component.literal("The padlock snaps. Someone left supplies in here."));
            }
            return InteractionResult.SUCCESS;
        }

        @Override
        protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            if (!level.isClientSide())
                player.sendOverlayMessage(Component.literal(state.getValue(OPENED) ? "Empty." : "Padlocked. You'd need something to pry it open."));
            return InteractionResult.SUCCESS;
        }

        public static List<ItemStack> loot(net.minecraft.util.RandomSource r) {
            List<ItemStack> out = new ArrayList<>();
            out.add(new ItemStack(SanityItems.ALMOND_WATER, 1 + r.nextInt(3)));
            if (r.nextInt(2) == 0) out.add(new ItemStack(Lights.BATTERY, 1 + r.nextInt(2)));
            if (r.nextInt(2) == 0) out.add(new ItemStack(SanityItems.CRACKERS, 2 + r.nextInt(3)));
            if (r.nextInt(6) == 0) out.add(new ItemStack(Lights.FLASHLIGHT));
            if (r.nextInt(4) == 0) out.add(new ItemStack(Level1Items.SCRAP_ALLOY, 2));
            if (r.nextInt(4) == 0) out.add(new ItemStack(Level1Items.GLOW_STICK, 1 + r.nextInt(3)));
            if (r.nextInt(6) == 0) out.add(new ItemStack(Level1Items.THERMOMETER));
            if (r.nextInt(8) == 0) out.add(new ItemStack(Level1Items.POCKET_FAN));
            net.lal.backrooms.cassette.Cassettes.maybe(r, out);
            net.lal.backrooms.rdd.Lore.maybe(net.lal.backrooms.rdd.Lore.LEVEL1, r, out);                    // now and then, a cassette
            return out;
        }
    }

    /** The Gothic Sector's round column: 0 the shaft, 1 the shaft with its collar, 2 to 4 the capital, flaring out into the arches. */
    public static class GothicColumn extends Block {
        public static final IntegerProperty PART = IntegerProperty.create("part", 0, 4);
        private static final VoxelShape SHAFT = Block.box(2, 0, 2, 14, 16, 14);

        public GothicColumn(BlockBehaviour.Properties p) {
            super(p);
            registerDefaultState(stateDefinition.any().setValue(PART, 1));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            b.add(PART);
        }

        @Override
        protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {
            return s.getValue(PART) < 2 ? SHAFT : Shapes.block();
        }
    }

    /**
     * One block of a concrete arch between the Gothic Sector's columns, along x or z: {@code seg} blocks
     * from the column it springs from (1 to 7; the span is 8), the lower or upper of the two layers it
     * curves through. Its underside follows the curve (the model's in slices).
     */
    public static class GothicRib extends Block {
        public static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.HORIZONTAL_AXIS;
        public static final IntegerProperty SEG = IntegerProperty.create("seg", 1, 7);
        public static final BooleanProperty UPPER = BooleanProperty.create("upper");
        private static final VoxelShape X = Block.box(0, 6, 2, 16, 16, 14), Z = Block.box(2, 6, 0, 14, 16, 16);

        public GothicRib(BlockBehaviour.Properties p) {
            super(p);
            registerDefaultState(stateDefinition.any().setValue(AXIS, Direction.Axis.X).setValue(SEG, 1).setValue(UPPER, true));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            b.add(AXIS, SEG, UPPER);
        }

        @Override
        protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {
            return s.getValue(AXIS) == Direction.Axis.X ? X : Z;
        }

        @Override
        protected VoxelShape getCollisionShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {
            return Shapes.empty();
        }
    }

    /** Scaffolding: poles, braces and a plank deck you can stand on. */
    public static class Scaffold extends Block {
        private static final VoxelShape SHAPE = Shapes.or(Block.box(0, 14.5, 0, 16, 16, 16), Block.box(0, 0, 0, 1.5, 16, 1.5), Block.box(14.5, 0, 0, 16, 16, 1.5),
                Block.box(0, 0, 14.5, 1.5, 16, 16), Block.box(14.5, 0, 14.5, 16, 16, 16));

        public Scaffold(BlockBehaviour.Properties p) {
            super(p);
        }

        @Override
        protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {
            return SHAPE;
        }
    }

    /** Litter on the floor: nothing to trip on. */
    public static class Debris extends Block {
        private static final VoxelShape SHAPE = Block.box(1, 0, 1, 15, 1, 15);

        public Debris(BlockBehaviour.Properties p) {
            super(p);
        }

        @Override
        protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {
            return SHAPE;
        }

        @Override
        protected VoxelShape getCollisionShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {
            return Shapes.empty();
        }
    }

    /** The Ouroboros Sector's machines: a cutting saw and a welding rig. Only the workers run them; running, they hurt anyone who comes close. */
    public static class Contraption extends DecorBlock {
        public static final BooleanProperty ON = BooleanProperty.create("on");
        private final boolean welder;

        public Contraption(BlockBehaviour.Properties p, boolean welder) {
            super(p, 1, 0, 1, 15, 15, 15);
            this.welder = welder;
            registerDefaultState(defaultBlockState().setValue(ON, false));
        }

        public boolean welder() {
            return welder;
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            super.createBlockStateDefinition(b);
            b.add(ON);
        }

        @Override
        public void animateTick(BlockState state, Level level, BlockPos pos, net.minecraft.util.RandomSource r) {
            if (!state.getValue(ON)) return;
            for (int i = 0; i < 4; i++)
                level.addParticle(welder ? net.minecraft.core.particles.ParticleTypes.ELECTRIC_SPARK : net.minecraft.core.particles.ParticleTypes.CRIT,
                        pos.getX() + 0.5, pos.getY() + (welder ? 0.85 : 0.75), pos.getZ() + 0.5, (r.nextDouble() - 0.5) * 0.6, r.nextDouble() * 0.4, (r.nextDouble() - 0.5) * 0.6);
            if (!welder && r.nextInt(3) == 0)
                level.addParticle(net.minecraft.core.particles.ParticleTypes.WHITE_ASH, pos.getX() + 0.5, pos.getY() + 0.8, pos.getZ() + 0.5, 0, 0.05, 0);
        }
    }

    /** A crate, in the Gild Sector's warehouse floors: nailed shut; pry the lid off by hand for what's inside (food and bottles, mostly). Once. */
    public static class Crate extends Block {
        public static final BooleanProperty OPENED = BooleanProperty.create("opened");
        private static final VoxelShape SHAPE = Block.box(0.5, 0, 0.5, 15.5, 15, 15.5);

        public Crate(BlockBehaviour.Properties p) {
            super(p);
            registerDefaultState(stateDefinition.any().setValue(OPENED, false));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            b.add(OPENED);
        }

        @Override
        protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {
            return SHAPE;
        }

        @Override
        protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            if (level instanceof ServerLevel server) {
                if (state.getValue(OPENED)) {
                    player.sendOverlayMessage(Component.literal("Nothing in it but straw."));
                    return InteractionResult.SUCCESS;
                }
                server.setBlock(pos, state.setValue(OPENED, true), Block.UPDATE_CLIENTS);
                server.playSound(null, pos, net.lal.backrooms.Snd.WOOD_BREAK, SoundSource.BLOCKS, 1.0f, 0.8f);
                List<ItemStack> got = loot(server.getRandom());
                for (ItemStack s : got) if (!player.getInventory().add(s)) player.spawnAtLocation(server, s);
                player.sendOverlayMessage(Component.literal(got.isEmpty() ? "You work the lid off. Straw, and nothing else."
                        : "You work the lid off. Packed in straw: food, and bottles."));
            }
            return InteractionResult.SUCCESS;
        }

        public static List<ItemStack> loot(net.minecraft.util.RandomSource r) {
            List<ItemStack> out = new ArrayList<>();
            if (r.nextInt(10) < 7) out.add(new ItemStack(SanityItems.CRACKERS, 1 + r.nextInt(3)));
            if (r.nextInt(10) < 5) out.add(new ItemStack(SanityItems.ALMOND_WATER, 1 + r.nextInt(2)));
            if (r.nextInt(10) < 4) out.add(new ItemStack(Items.GLASS_BOTTLE, 1 + r.nextInt(3)));
            if (r.nextInt(10) < 3) out.add(new ItemStack(net.lal.backrooms.fisher_mill.FisherMillItems.OLD_BREAD));
            if (r.nextInt(4) == 0) out.add(new ItemStack(net.lal.backrooms.fisher_mill.FisherMillItems.CANNED_PEACHES));
            if (r.nextInt(10) == 0) out.add(new ItemStack(SanityItems.ALMOND_MILK));
            if (r.nextInt(6) == 0) out.add(new ItemStack(Level1Items.GLOW_STICK, 1 + r.nextInt(2)));
            if (r.nextInt(12) == 0) out.add(new ItemStack(Level1Items.THERMOMETER));
            if (r.nextInt(14) == 0) out.add(new ItemStack(Level1Items.POCKET_FAN));
            net.lal.backrooms.cassette.Cassettes.maybe(r, out);
            net.lal.backrooms.rdd.Lore.maybe(net.lal.backrooms.rdd.Lore.LEVEL1, r, out);                    // now and then, a cassette
            return out;
        }
    }

    /** The steel stairwell door between Level 0 and Level 1: from anywhere else into Level 1; from Level 1, back where you came from. */
    public static class StairDoor extends DecorBlock {
        public StairDoor(BlockBehaviour.Properties p) {
            super(p, 0, 0, 14, 16, 16, 16);
        }

        @Override
        protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            if (level instanceof ServerLevel server && player instanceof net.minecraft.server.level.ServerPlayer sp) Level1.useDoor(server, sp, pos, state);
            return InteractionResult.SUCCESS;
        }
    }

    /** Level 1 Generator: right-click to go down into Level 1. */
    public static class Generator extends DecorBlock {
        public Generator(BlockBehaviour.Properties p) {
            super(p, 1, 0, 1, 15, 14, 15);
        }

        @Override
        protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            if (level instanceof ServerLevel server && player instanceof net.minecraft.server.level.ServerPlayer sp) {
                Direction out = state.getValue(FACING);
                sp.setAttached(Level1.CAME_FROM, server.dimension().identifier() + "|" + pos.relative(out).getX() + "|" + pos.getY() + "|" + pos.relative(out).getZ() + "|" + (int) out.toYRot());
                Level1.enter(sp);
            }
            return InteractionResult.SUCCESS;
        }
    }

    /** An abandoned car: 2 wide, 4 long, no badges, no plates, never going anywhere. Its panels pry off as Scrap Alloy (three times). */
    public static class Car extends VehicleBlock {
        public static final IntegerProperty PART = IntegerProperty.create("part", 0, 7);

        public Car(BlockBehaviour.Properties p) {
            super(p, 2, 4);
            registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(PART, 0));
        }

        @Override
        protected IntegerProperty part() {
            return PART;
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            b.add(FACING, PART);
        }

        @Override
        protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            if (level instanceof ServerLevel server) Level1.pryScrap(server, player, origin(pos, state), false);
            return InteractionResult.SUCCESS;
        }

        @Override
        protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
            if (!stack.is(Level1Items.CROWBAR)) return InteractionResult.TRY_WITH_EMPTY_HAND;
            if (level instanceof ServerLevel server) Level1.pryScrap(server, player, origin(pos, state), true);
            return InteractionResult.SUCCESS;
        }
    }

    // ------------------------------------------------------------------ the blocks

    public static final Block CONCRETE = cube("l1_concrete", MapColor.STONE);
    public static final Block WALL = cube("l1_wall", MapColor.STONE);
    public static final Block WALL_CRACKED = cube("l1_wall_cracked", MapColor.STONE);
    public static final Block WALL_CRACK2 = cube("l1_wall_crack2", MapColor.STONE);
    public static final Block CEILING = cube("l1_ceiling", MapColor.STONE);
    public static final Block FLOOR_LINE = register("l1_floor_line", AxisCube::new, indestructible(MapColor.STONE, BlockSoundSets.STONE));
    public static final Block CONCRETE_STAIRS = register("l1_concrete_stairs", p -> new BackroomsMod.IndestructibleStairBlock(CONCRETE.defaultBlockState(), p),
            indestructible(MapColor.STONE, BlockSoundSets.STONE));
    public static final Block CONCRETE_SLAB = register("l1_concrete_slab", SlabBlock::new, indestructible(MapColor.STONE, BlockSoundSets.STONE));
    public static final Block PILLAR = cube("l1_pillar", MapColor.STONE);
    public static final Block PILLAR_PAINTED = cube("l1_pillar_painted", MapColor.STONE);
    public static final List<Block> PILLAR_LETTERS = List.of(cube("l1_pillar_a", MapColor.STONE), cube("l1_pillar_b", MapColor.STONE),
            cube("l1_pillar_c", MapColor.STONE), cube("l1_pillar_d", MapColor.STONE));
    public static final Block PUDDLE = register("l1_puddle", Puddle::new, indestructible(MapColor.WATER, BlockSoundSets.MUD).noOcclusion().replaceable());
    public static final Block TUBE = register("l1_tube", Tube::new, indestructible(MapColor.SNOW, BlockSoundSets.GLASS).noOcclusion()
            .lightLevel(s -> s.getValue(Tube.LIT) ? 15 : 0).emissiveRendering(s -> s.getValue(Tube.LIT)));
    public static final Block DUCT = register("l1_duct", p -> new Overhead(p, 9, 3, 13), indestructible(MapColor.METAL, BlockSoundSets.METAL).noOcclusion());
    public static final Block SPRINKLER_PIPE = register("l1_sprinkler_pipe", LeakyPipe::new, indestructible(MapColor.COLOR_RED, BlockSoundSets.METAL).noOcclusion());
    public static final Block CABLE_TRAY = register("l1_cable_tray", p -> new Overhead(p, 13, 2, 14), indestructible(MapColor.METAL, BlockSoundSets.METAL).noOcclusion());
    public static final Block EXIT_LEFT = sign("l1_exit_sign_left"), EXIT_RIGHT = sign("l1_exit_sign_right"),
            GLYPH_LEFT = sign("l1_glyph_sign_left"), GLYPH_RIGHT = sign("l1_glyph_sign_right");
    public static final Block DOOR = register("l1_door", p -> new DecorBlock(p, 0, 0, 14, 16, 16, 16), indestructible(MapColor.SNOW, BlockSoundSets.WOOD).noOcclusion());
    public static final Block STAIR_DOOR = register("l1_stair_door", StairDoor::new, indestructible(MapColor.METAL, BlockSoundSets.METAL).noOcclusion());
    public static final Block OUTLET = register("l1_outlet", Outlet::new, indestructible(MapColor.SNOW, BlockSoundSets.STONE).noOcclusion().noCollision());
    public static final Block LOCKER = register("l1_locker", Locker::new, indestructible(MapColor.COLOR_GREEN, BlockSoundSets.METAL).noOcclusion());
    public static final Block GENERATOR = register("l1_generator", Generator::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.METAL).sound(BlockSoundSets.METAL).strength(1.5f).noOcclusion().lightLevel(s -> 7));
    public static final Block CAR_RED = car("red"), CAR_BLUE = car("blue"), CAR_WHITE = car("white"), CAR_BLACK = car("black");
    public static final List<Block> CARS = List.of(CAR_RED, CAR_BLUE, CAR_WHITE, CAR_BLACK);

    private static Block sign(String name) {
        return register(name, p -> new DecorBlock.Ghost(p, 1, 3, 15, 15, 13, 16), indestructible(MapColor.COLOR_GREEN, BlockSoundSets.METAL).noOcclusion().lightLevel(s -> 6));
    }

    private static Block car(String colour) {
        return register("l1_car_" + colour, Car::new, indestructible(MapColor.METAL, BlockSoundSets.METAL).noOcclusion());
    }

    // the Gild Sector
    public static final Block GILD_FLOOR = cube("l1_gild_floor", MapColor.SAND), GILD_FLOOR_PATCH = cube("l1_gild_floor_patch", MapColor.STONE);
    public static final Block COLUMN = register("l1_column", Block::new, indestructible(MapColor.SAND, BlockSoundSets.STONE));
    public static final List<Block> PARTITIONS = List.of(cube("l1_partition_white", MapColor.SNOW), cube("l1_partition_yellow", MapColor.COLOR_YELLOW),
            cube("l1_partition_mint", MapColor.COLOR_LIGHT_GREEN), cube("l1_partition_salmon", MapColor.COLOR_ORANGE), cube("l1_partition_sky", MapColor.COLOR_LIGHT_BLUE));
    public static final Block BEAM = register("l1_beam", p -> new Overhead(p, 7, 3, 13), indestructible(MapColor.METAL, BlockSoundSets.METAL).noOcclusion());
    public static final Block PANEL_LIGHT = register("l1_panel_light", p -> new Tube(p), indestructible(MapColor.SNOW, BlockSoundSets.GLASS).noOcclusion()
            .lightLevel(s -> s.getValue(Tube.LIT) ? 15 : 0).emissiveRendering(s -> s.getValue(Tube.LIT)));
    public static final List<Block> CRATES = List.of(crate("l1_crate"), crate("l1_crate_red"), crate("l1_crate_blue"), crate("l1_crate_yellow"), crate("l1_crate_green"));

    // the Ouroboros Sector
    public static final Block INSULATION = register("l1_insulation", Block::new, indestructible(MapColor.WOOL, BlockSoundSets.WOOL));
    public static final Block PATCHED_WALL = cube("l1_patched_wall", MapColor.SAND), PATCHED_WALL_2 = cube("l1_patched_wall_2", MapColor.SAND);
    public static final Block CINDER_BLOCK = cube("l1_cinder_block", MapColor.STONE);
    public static final Block CEILING_DARK = cube("l1_ceiling_dark", MapColor.COLOR_BLACK);
    public static final Block INSULATED_DUCT = register("l1_insulated_duct", p -> new Overhead(p, 4, 1, 15), indestructible(MapColor.WOOL, BlockSoundSets.WOOL).noOcclusion());
    public static final Block STRING_LIGHT = register("l1_string_light", p -> new Tube(p), indestructible(MapColor.SNOW, BlockSoundSets.GLASS).noOcclusion()
            .lightLevel(s -> s.getValue(Tube.LIT) ? 12 : 0).emissiveRendering(s -> s.getValue(Tube.LIT)));
    public static final Block SCAFFOLD = register("l1_scaffold", Scaffold::new, indestructible(MapColor.METAL, BlockSoundSets.METAL).noOcclusion());
    public static final Block DEBRIS = register("l1_debris", Debris::new, indestructible(MapColor.STONE, BlockSoundSets.GRAVEL).noOcclusion().replaceable());
    public static final Block GRILLE = register("l1_grille", p -> new DecorBlock.Ghost(p, 0, 0, 10, 16, 15, 16), indestructible(MapColor.METAL, BlockSoundSets.METAL).noOcclusion());
    public static final Block WORK_LIGHT = register("l1_work_light", p -> new DecorBlock(p, 4, 0, 4, 12, 16, 12),
            indestructible(MapColor.COLOR_YELLOW, BlockSoundSets.METAL).noOcclusion().lightLevel(s -> 15));
    public static final Block CUTTER = register("l1_cutter", p -> new Contraption(p, false), indestructible(MapColor.COLOR_YELLOW, BlockSoundSets.METAL).noOcclusion());
    public static final Block WELDER = register("l1_welder", p -> new Contraption(p, true), indestructible(MapColor.COLOR_GREEN, BlockSoundSets.METAL).noOcclusion()
            .lightLevel(s -> s.getValue(Contraption.ON) ? 12 : 0));

    // the Fabled Sector
    public static final Block FABLED_FLOOR = register("l1_fabled_floor", Block::new, indestructible(MapColor.WOOD, BlockSoundSets.WOOD));
    public static final Block BEADBOARD = register("l1_beadboard", Block::new, indestructible(MapColor.WOOD, BlockSoundSets.WOOD));
    public static final Block OCHRE_WALL = cube("l1_ochre_wall", MapColor.COLOR_YELLOW);
    public static final Block FABLED_WINDOW = register("l1_fabled_window", Block::new, indestructible(MapColor.SAND, BlockSoundSets.GLASS).noOcclusion());
    public static final Block FABLED_POST = register("l1_fabled_post", Block::new, indestructible(MapColor.COLOR_RED, BlockSoundSets.WOOD));
    public static final Block FABLED_CEILING = register("l1_fabled_ceiling", Block::new, indestructible(MapColor.WOOD, BlockSoundSets.WOOD));
    public static final Block JOIST = register("l1_joist", p -> new Overhead(p, 9, 6, 10), indestructible(MapColor.WOOD, BlockSoundSets.WOOD).noOcclusion());
    public static final Block CABLES = register("l1_cables", p -> new Overhead(p, 9, 2, 15), indestructible(MapColor.COLOR_RED, BlockSoundSets.WOOL).noOcclusion());
    public static final List<Block> NEONS = List.of(neon("pink"), neon("cyan"), neon("violet"), neon("lime"));
    public static final Block FABLED_DOOR = register("l1_fabled_door", p -> new DecorBlock(p, 0, 0, 14, 16, 16, 16), indestructible(MapColor.WOOD, BlockSoundSets.WOOD).noOcclusion());
    public static final Block CARDBOARD = register("l1_cardboard", p -> new DecorBlock(p, 2, 0, 3, 14, 10, 13), indestructible(MapColor.WOOD, BlockSoundSets.WOOL).noOcclusion());

    private static Block neon(String colour) {
        return register("l1_neon_" + colour, p -> new DecorBlock.Ghost(p, 0, 6, 14, 16, 10, 16), indestructible(MapColor.COLOR_PINK, BlockSoundSets.GLASS).noOcclusion()
                .lightLevel(st -> 12).emissiveRendering(st -> true));
    }

    // the Gothic Sector
    public static final Block GOTHIC_CONCRETE = cube("l1_gothic_concrete", MapColor.STONE);
    public static final Block GOTHIC_COLUMN = register("l1_gothic_column", GothicColumn::new, indestructible(MapColor.STONE, BlockSoundSets.STONE).noOcclusion());
    public static final Block GOTHIC_RIB = register("l1_gothic_rib", GothicRib::new, indestructible(MapColor.STONE, BlockSoundSets.STONE).noOcclusion());

    private static Block crate(String name) {
        return register(name, Crate::new, indestructible(MapColor.WOOD, BlockSoundSets.WOOD).noOcclusion());
    }

    public static final List<Block> ALL = List.of(CONCRETE, WALL, WALL_CRACKED, WALL_CRACK2, CEILING, FLOOR_LINE, CONCRETE_STAIRS, CONCRETE_SLAB, PILLAR,
            PILLAR_PAINTED, PILLAR_LETTERS.get(0), PILLAR_LETTERS.get(1), PILLAR_LETTERS.get(2), PILLAR_LETTERS.get(3), PUDDLE, TUBE, DUCT, SPRINKLER_PIPE,
            CABLE_TRAY, EXIT_LEFT, EXIT_RIGHT, GLYPH_LEFT, GLYPH_RIGHT, DOOR, STAIR_DOOR, OUTLET, LOCKER, GENERATOR, CAR_RED, CAR_BLUE, CAR_WHITE, CAR_BLACK,
            GILD_FLOOR, GILD_FLOOR_PATCH, COLUMN, PARTITIONS.get(0), PARTITIONS.get(1), PARTITIONS.get(2), PARTITIONS.get(3), PARTITIONS.get(4), BEAM, PANEL_LIGHT,
            CRATES.get(0), CRATES.get(1), CRATES.get(2), CRATES.get(3), CRATES.get(4),
            GOTHIC_CONCRETE, GOTHIC_COLUMN, GOTHIC_RIB,
            INSULATION, PATCHED_WALL, PATCHED_WALL_2, CINDER_BLOCK, CEILING_DARK, INSULATED_DUCT, STRING_LIGHT, SCAFFOLD, DEBRIS, GRILLE, WORK_LIGHT, CUTTER, WELDER,
            FABLED_FLOOR, BEADBOARD, OCHRE_WALL, FABLED_WINDOW, FABLED_POST, FABLED_CEILING, JOIST, CABLES, NEONS.get(0), NEONS.get(1), NEONS.get(2), NEONS.get(3),
            FABLED_DOOR, CARDBOARD);

    public static void init() {}
}
