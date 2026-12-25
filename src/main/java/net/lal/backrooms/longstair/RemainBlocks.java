package net.lal.backrooms.longstair;

import static net.lal.backrooms.BackroomsMod.indestructible;
import static net.lal.backrooms.BackroomsMod.register;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

import net.lal.backrooms.rdd.Lore;
import net.lal.backrooms.sanity.SanityItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** What people have left on the stairs, the doors that aren't doors, and what's behind those (tools/make_stair64_remains.py). */
public final class RemainBlocks {
    private RemainBlocks() {}

    /** As it was left, frosted over, or scorched. */
    public static final IntegerProperty WEAR = IntegerProperty.create("wear", 0, 2);

    public static final Block BONES_SIT = left("bones_sit", 12, SoundType.BONE_BLOCK), BONES_LIE = left("bones_lie", 4, SoundType.BONE_BLOCK), ASH = left("ash", 3, SoundType.SAND);
    public static final Block ROPE = left("rope", 5, SoundType.WOOL), DRONE = left("drone", 4, SoundType.METAL), GEAR = left("gear", 2, SoundType.METAL);
    /** Ice on a step, in a freezing storm: you slide on it unless you crouch (StairClient). */
    public static final Block ICE = left("ice", 1, SoundType.GLASS);
    public static final Block PACK = register("ls_pack", Pack::new, indestructible(MapColor.COLOR_GRAY, SoundType.WOOL).noOcclusion().noCollision());
    public static final Block DOOR = register("ls_door", Door::new, indestructible(MapColor.WOOD, SoundType.WOOD).noOcclusion().lightLevel(s -> 3));
    /** The one that is a door: at the very top, frosted over. */
    public static final Block LAST_DOOR = register("ls_last_door", LastDoor::new, indestructible(MapColor.ICE, SoundType.METAL).noOcclusion().lightLevel(s -> 9));
    /** What's drawn round one of them, and breathes. */
    public static final Block DOOR_FRAME = register("ls_door_frame", StairBlocks.Turned::new, indestructible(MapColor.WOOD, SoundType.WOOD).noOcclusion());
    public static final Block NOTHING_WHITE = register("ls_nothing_white", Block::new, indestructible(MapColor.SNOW, SoundType.EMPTY).lightLevel(s -> 15)), NOTHING_BLACK = register("ls_nothing_black", Block::new, indestructible(MapColor.COLOR_BLACK, SoundType.EMPTY));
    /** What the kinds of a wrong block are; the last is one that's about to go. */
    public static final IntegerProperty KIND = IntegerProperty.create("kind", 0, 4);
    public static final Block WRONG = register("ls_wrong", p -> new Block(p) {
        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(KIND); }
    }, indestructible(MapColor.COLOR_MAGENTA, SoundType.AMETHYST).lightLevel(s -> 9));
    /** A stretch of wall with a seam round it. */
    public static final Block LOOSE = register("ls_loose", Loose::new, indestructible(MapColor.COLOR_LIGHT_GRAY, StairSounds.CONCRETE));

    public static final List<Block> ALL = List.of(BONES_SIT, BONES_LIE, ASH, PACK, ROPE, DRONE, GEAR, ICE, DOOR, LAST_DOOR, NOTHING_WHITE, NOTHING_BLACK, WRONG, LOOSE);

    public static void init() {}

    private static Block left(String n, int high, SoundType s) {
        Function<BlockBehaviour.Properties, Block> f = p -> new Left(p, high);
        return register("ls_" + n, f, indestructible(MapColor.COLOR_LIGHT_GRAY, s).noOcclusion().noCollision());
    }

    /** Something lying about. You can walk through it, so that it never blocks the stairs. */
    public static class Left extends StairBlocks.Turned {
        private final VoxelShape shape;

        public Left(BlockBehaviour.Properties p, int high) { super(p); shape = Block.box(2, 0, 2, 14, high, 14); registerDefaultState(defaultBlockState().setValue(WEAR, 0)); }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { super.createBlockStateDefinition(b); b.add(WEAR); }

        @Override
        protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return shape; }
    }

    /** Somebody's backpack: what's in it can be taken out once. */
    public static class Pack extends Left {
        public static final BooleanProperty OPEN = BlockStateProperties.OPEN;

        public Pack(BlockBehaviour.Properties p) { super(p, 12); registerDefaultState(defaultBlockState().setValue(OPEN, false)); }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { super.createBlockStateDefinition(b); b.add(OPEN); }

        @Override
        protected InteractionResult useWithoutItem(BlockState s, Level l, BlockPos at, Player p, BlockHitResult hit) {
            if (s.getValue(OPEN)) return InteractionResult.PASS;
            if (l instanceof ServerLevel L && p instanceof ServerPlayer sp) {
                L.setBlock(at, s.setValue(OPEN, true), Block.UPDATE_CLIENTS);
                L.playSound(null, at, StairSounds.PACK, SoundSource.BLOCKS, 1, 1);
                Deco.looted(L, at);
                for (ItemStack i : loot(L.getRandom(), Doors.beyond(sp))) if (!sp.getInventory().add(i)) sp.drop(i, false, null);
            }
            return InteractionResult.SUCCESS;
        }
    }

    /** What somebody was carrying; better in the room full of them. */
    static List<ItemStack> loot(RandomSource r, boolean good) {
        List<ItemStack> out = new ArrayList<>();
        if (r.nextInt(10) < 7) out.add(new ItemStack(SanityItems.CRACKERS, 1 + r.nextInt(3)));
        if (r.nextInt(10) < (good ? 8 : 5)) out.add(new ItemStack(SanityItems.ALMOND_WATER, 1 + r.nextInt(good ? 3 : 1)));
        if (r.nextInt(10) < 4) out.add(new ItemStack(net.lal.backrooms.lights.Lights.BATTERY, 1 + r.nextInt(2)));
        if (r.nextInt(10) < 3) out.add(new ItemStack(net.lal.backrooms.camp.CampItems.ROPE, 1 + r.nextInt(4)));
        if (r.nextInt(10) < (good ? 6 : 2)) out.add(new ItemStack(net.lal.backrooms.camp.CampItems.ROAD_FLARE, 1 + r.nextInt(3)));
        if (r.nextInt(10) < (good ? 4 : 1)) out.add(new ItemStack(net.lal.backrooms.camp.CampItems.HEADLAMP));
        if (good || r.nextInt(10) < 4) Lore.pick(Lore.STAIR, r, out);
        if (good) net.lal.backrooms.cassette.Cassettes.maybe(r, out);
        if (out.isEmpty()) out.add(new ItemStack(SanityItems.CRACKERS));
        return out;
    }

    /** One of the two blocks of a door that isn't one ({@link Doors}). */
    public static class Door extends StairBlocks.Turned {
        public static final BooleanProperty HIGH = StairBlocks.LiftDoor.HIGH, OPEN = BlockStateProperties.OPEN;
        public static final IntegerProperty LOOK = IntegerProperty.create("look", 0, 3);

        public Door(BlockBehaviour.Properties p) { super(p); registerDefaultState(defaultBlockState().setValue(HIGH, false).setValue(OPEN, false).setValue(LOOK, 0)); }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { super.createBlockStateDefinition(b); b.add(HIGH, OPEN, LOOK); }

        @Override
        protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return s.getValue(FACING).getAxis() == Direction.Axis.Z ? Block.box(0, 0, 6, 16, 16, 10) : Block.box(6, 0, 0, 10, 16, 16); }

        @Override
        protected VoxelShape getCollisionShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return s.getValue(OPEN) ? Shapes.empty() : getShape(s, l, p, c); }

        @Override
        protected InteractionResult useWithoutItem(BlockState s, Level l, BlockPos at, Player p, BlockHitResult hit) {
            if (l instanceof ServerLevel L && p instanceof ServerPlayer sp) Doors.used(L, sp, s.getValue(HIGH) ? at.below() : at);
            return InteractionResult.SUCCESS;
        }

        @Override
        protected void attack(BlockState s, Level l, BlockPos at, Player p) { if (p instanceof ServerPlayer sp) Doors.hit(sp); }
    }

    public static class LastDoor extends Door {
        public LastDoor(BlockBehaviour.Properties p) { super(p); }

        @Override
        protected InteractionResult useWithoutItem(BlockState s, Level l, BlockPos at, Player p, BlockHitResult hit) {
            if (l instanceof ServerLevel L && p instanceof ServerPlayer sp) Ends.leave(L, sp, at);
            return InteractionResult.SUCCESS;
        }
    }

    public static class Loose extends Block {
        public static final BooleanProperty HIGH = StairBlocks.LiftDoor.HIGH;

        public Loose(BlockBehaviour.Properties p) { super(p); registerDefaultState(stateDefinition.any().setValue(HIGH, false)); }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(HIGH); }

        @Override
        protected InteractionResult useWithoutItem(BlockState s, Level l, BlockPos at, Player p, BlockHitResult hit) {
            if (p instanceof ServerPlayer sp) Doors.loose(sp);
            return InteractionResult.SUCCESS;
        }
    }
}
