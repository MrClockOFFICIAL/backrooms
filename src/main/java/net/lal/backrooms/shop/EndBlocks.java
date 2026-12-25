package net.lal.backrooms.shop;

import static net.lal.backrooms.BackroomsMod.indestructible;
import static net.lal.backrooms.BackroomsMod.register;

import java.util.ArrayList;
import java.util.List;

import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.studio.StudioBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** What The End Is Near is built of (tools/make_end_shop.py): carpets, walls, soffits, ceiling, and the letters for its signs. */
public final class EndBlocks {
    private EndBlocks() {}

    public static final List<Block> ALL = new ArrayList<>();

    public static final Block CARPET = soft("carpet"), CARPET_WORN = soft("carpet_worn"), CARPET_KIDS = soft("carpet_kids"), CARPET_TRIM = soft("carpet_trim"), CARPET_BACK = soft("carpet_back");
    /** A carpet's edge where it runs slantwise. KIND 0: children's and teal; 1: teal and grey-green (the first of each on the north-east half, facing north). */
    public static final Block CARPET_SLANT = add(register("es_carpet_slant", Slant::new, indestructible(MapColor.COLOR_GRAY, SoundType.WOOL)));
    public static final Block CONCRETE = hard("concrete"), WALL = hard("wall"), WALL_MARKS = hard("wall_marks"), BAND = hard("band"), BAND_PATCH = hard("band_patch"), SOFFIT = hard("soffit"), BREEZE = hard("breeze");
    /** The soffit under THE END: it has its own lamp, and never goes out. */
    public static final Block SOFFIT_END = add(register("es_soffit_end", Block::new, indestructible(MapColor.SAND, SoundType.STONE).lightLevel(s -> 11)));
    public static final Block SOFFIT_SLANT = add(register("es_soffit_slant", SlantSoffit::new, indestructible(MapColor.SAND, SoundType.STONE).noOcclusion()));
    public static final Block SLATWALL = wood("slatwall"), PILLAR_GREEN = hard("pillar_green"), PILLAR_LAVENDER = hard("pillar_lavender"), CEILING = hard("ceiling");
    public static final Block TROFFER = add(register("es_troffer", Troffer::new, indestructible(MapColor.SNOW, SoundType.GLASS).lightLevel(s -> s.getValue(Troffer.LIT) ? 15 : 0)));
    public static final Block GLASS_DOOR = add(register("es_glass_door", p -> new DoorBlock(BlockSetType.OAK, p) {}, indestructible(MapColor.METAL, SoundType.GLASS).noOcclusion()));
    /** Where the changing sign hangs: nothing to see by itself, each player's own game draws their words on it. */
    public static final Block SIGN = register("es_sign", Sign::new, indestructible(MapColor.NONE, SoundType.WOOL).noOcclusion().noCollision());
    /** A letter for a sign: craftable, and the shop's own are the same block [ANSWER 24 Dec]. */
    public static final Block LETTER = add(register("sign_letter", Letter::new, BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK).strength(.3f).sound(SoundType.WOOD).noOcclusion().noCollision()));

    public static final BlockEntityType<Drawn> DRAWN = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "shop_drawn"),
            FabricBlockEntityTypeBuilder.create(Drawn::new, SIGN, EndProps.get("crt"), EndProps.get("camera")).build());

    public static void init() {}

    private static Block add(Block b) { ALL.add(b); return b; }

    private static Block hard(String n) { return add(register("es_" + n, Block::new, indestructible(MapColor.SAND, SoundType.STONE))); }

    private static Block wood(String n) { return add(register("es_" + n, Block::new, indestructible(MapColor.WOOD, SoundType.WOOD))); }

    private static Block soft(String n) { return add(register("es_" + n, Block::new, indestructible(MapColor.COLOR_GRAY, SoundType.WOOL))); }

    public static class Slant extends StudioBlocks.Facing {
        public static final IntegerProperty KIND = IntegerProperty.create("kind", 0, 1);

        public Slant(BlockBehaviour.Properties p) { super(p); registerDefaultState(defaultBlockState().setValue(KIND, 1)); }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { super.createBlockStateDefinition(b); b.add(KIND); }
    }

    /** A soffit that runs slantwise through its block; LOW: the bottom half, closed underneath on the low ceiling's side (the south-east, facing north). */
    public static class SlantSoffit extends StudioBlocks.Facing {
        public static final BooleanProperty LOW = BooleanProperty.create("low");

        public SlantSoffit(BlockBehaviour.Properties p) { super(p); registerDefaultState(defaultBlockState().setValue(LOW, false)); }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { super.createBlockStateDefinition(b); b.add(LOW); }
    }

    /** Half of a two-block ceiling light. */
    public static class Troffer extends StudioBlocks.Facing {
        public static final BooleanProperty LIT = BlockStateProperties.LIT;
        public static final IntegerProperty PART = IntegerProperty.create("part", 0, 1);

        public Troffer(BlockBehaviour.Properties p) { super(p); registerDefaultState(defaultBlockState().setValue(LIT, true).setValue(PART, 0)); }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { super.createBlockStateDefinition(b); b.add(LIT, PART); }
    }

    public static class Letter extends StudioBlocks.Facing {
        public static final String GLYPHS = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789!?&.-'_";
        public static final IntegerProperty GLYPH = IntegerProperty.create("glyph", 0, GLYPHS.length() - 1);
        /** 0 as it should be; 1 a small one, off some other sign; 2 hanging crooked; 3 lying on the floor; 4 and 5: 0 and 1, half a block lower, for the shop's own (which don't come off). */
        public static final IntegerProperty POSE = IntegerProperty.create("pose", 0, 5);
        private static final VoxelShape N = Block.box(1, 1, 14, 15, 15, 16), S = Block.box(1, 1, 0, 15, 15, 2), E = Block.box(0, 1, 1, 2, 15, 15), W = Block.box(14, 1, 1, 16, 15, 15), DOWN = Block.box(1, 0, 1, 15, 2, 15);

        public Letter(BlockBehaviour.Properties p) { super(p); registerDefaultState(defaultBlockState().setValue(GLYPH, 0).setValue(POSE, 0)); }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { super.createBlockStateDefinition(b); b.add(GLYPH, POSE); }

        @Override
        public BlockState getStateForPlacement(BlockPlaceContext c) {
            Direction f = c.getClickedFace();
            if (f == Direction.UP) return defaultBlockState().setValue(FACING, c.getHorizontalDirection().getOpposite()).setValue(POSE, 3);
            return defaultBlockState().setValue(FACING, f.getAxis().isHorizontal() ? f : c.getHorizontalDirection().getOpposite());
        }

        /** Used with an empty hand: straight, small, crooked, straight. */
        @Override
        protected net.minecraft.world.InteractionResult useWithoutItem(BlockState s, net.minecraft.world.level.Level l, BlockPos pos, Player p, net.minecraft.world.phys.BlockHitResult hit) {
            int k = s.getValue(POSE);
            if (k > 2 || !p.mayBuild()) return net.minecraft.world.InteractionResult.PASS;
            if (!l.isClientSide()) l.setBlock(pos, s.setValue(POSE, (k + 1) % 3), Block.UPDATE_ALL);
            return net.minecraft.world.InteractionResult.SUCCESS;
        }

        @Override
        protected float getDestroyProgress(BlockState s, Player p, BlockGetter l, BlockPos pos) { return s.getValue(POSE) > 3 ? 0 : super.getDestroyProgress(s, p, l, pos); }

        @Override
        protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos pos, CollisionContext c) {
            if (s.getValue(POSE) == 3) return DOWN;
            return switch (s.getValue(FACING)) { case SOUTH -> S; case EAST -> E; case WEST -> W; default -> N; };
        }

        @Override
        protected net.minecraft.world.item.ItemStack getCloneItemStack(net.minecraft.world.level.LevelReader l, BlockPos pos, BlockState s, boolean data) { return item(s.getValue(GLYPH)); }

        @Override
        protected List<net.minecraft.world.item.ItemStack> getDrops(BlockState s, net.minecraft.world.level.storage.loot.LootParams.Builder b) { return s.getValue(POSE) > 3 ? List.of() : List.of(item(s.getValue(GLYPH))); }

        public static BlockState of(char ch, Direction f, int pose) { return LETTER.defaultBlockState().setValue(FACING, f).setValue(GLYPH, Math.max(0, GLYPHS.indexOf(ch))).setValue(POSE, pose); }

        /** One letter, as it's carried. */
        public static net.minecraft.world.item.ItemStack item(int glyph) {
            var st = new net.minecraft.world.item.ItemStack(LETTER);
            st.set(net.minecraft.core.component.DataComponents.BLOCK_STATE, new net.minecraft.world.item.component.BlockItemStateProperties(java.util.Map.of("glyph", Integer.toString(glyph))));
            st.set(net.minecraft.core.component.DataComponents.ITEM_NAME, net.minecraft.network.chat.Component.literal("Sign Letter " + GLYPHS.charAt(glyph)));
            return st;
        }
    }

    public static class Sign extends StudioBlocks.Facing implements EntityBlock {
        public Sign(BlockBehaviour.Properties p) { super(p); }

        @Override
        protected RenderShape getRenderShape(BlockState s) { return RenderShape.INVISIBLE; }

        @Override
        protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos pos, CollisionContext c) { return net.minecraft.world.phys.shapes.Shapes.empty(); }

        @Override
        public BlockEntity newBlockEntity(BlockPos pos, BlockState s) { return new Drawn(pos, s); }
    }

    /** What the client draws for itself: the changing sign, the countdown on the shop computer, the cameras' eyes. */
    public static class Drawn extends BlockEntity {
        public Drawn(BlockPos pos, BlockState s) { super(DRAWN, pos, s); }
    }
}
