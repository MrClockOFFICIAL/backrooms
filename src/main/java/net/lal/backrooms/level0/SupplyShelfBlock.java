package net.lal.backrooms.level0;

import java.util.List;
import java.util.Random;
import java.util.Set;

import net.fabricmc.fabric.api.blockgetter.v2.RenderDataBlockEntity;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerBlockEntityEvents;
import net.lal.backrooms.BackroomsMod;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * One block of Level 0's steel supply shelving: two boards, each four places across and two deep, with {@link Goods} on some of them. Look at a thing and use it to take it
 * (from either side); with one in your hand, use an empty place to put it back. What's taken comes back slowly, a thing at a time, and only while nobody is near
 * [ANSWER 28 Dec: "Slowly, while nobody is there"]. client/StockedShelf draws the uprights, the goods and the rubbish.
 */
public class SupplyShelfBlock extends HorizontalDirectionalBlock implements EntityBlock {
    /** Places on one block of it: four across, two deep, two boards. */
    public static final int ACROSS = 4, DEEP = 2, BOARDS = 2, PLACES = ACROSS * DEEP * BOARDS;
    /** The boards' tops, the rows' middles and the columns' middles, in sixteenths, as it is facing north. */
    public static final float[] BOARD = {1.6f, 9.6f}, ROW = {4.6f, 11.4f}, COLUMN = {2.45f, 6.15f, 9.85f, 13.55f};
    /** How long until one thing turns up, in ticks (three days) [DEFAULT, from "a few in-game days"], and how far away everyone has to be. */
    public static int PERIOD = 72000;
    public static final int NEAR = 48;

    public static final BooleanProperty BENT = BooleanProperty.create("bent");
    private static final VoxelShape X = Block.box(0, 0, 1, 16, 16, 15), Z = Block.box(1, 0, 0, 15, 16, 16);

    public SupplyShelfBlock(BlockBehaviour.Properties p) {
        super(p);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(BENT, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACING, BENT); }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext c) { return defaultBlockState().setValue(FACING, c.getHorizontalDirection().getOpposite()); }

    @Override
    protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return s.getValue(FACING).getAxis() == Direction.Axis.Z ? X : Z; }

    @Override
    public BlockEntity newBlockEntity(BlockPos p, BlockState s) { return new Stock(p, s); }

    /** What the generator's K_SUPPLY stands for: {x, dy, z, kind, facing, seed, 0 a shelf, 1 a shelf with food, 2 a pallet, 3 a loaded one, 4 a burst box, 5 the stepladder}. */
    public static BlockState state(int[] e) {
        Direction f = Direction.values()[e[4]];
        if (e[6] < 2) return SHELF.defaultBlockState().setValue(FACING, f).setValue(BENT, (e[5] & 7) == 0);
        return ALL.get(e[6] - 1).defaultBlockState().setValue(net.lal.backrooms.level94.DecorBlock.FACING, f);
    }

    // ------------------------------------------------------------------ taking and putting back

    public static int place(int board, int row, int column) { return (board * DEEP + row) * ACROSS + column; }

    /** Where on it someone is pointing: {board, column, the row nearer to them}, as it is facing north. */
    static int[] pointed(BlockState s, BlockPos p, Vec3 at, Direction side) {
        double x = at.x - p.getX() - .5, z = at.z - p.getZ() - .5, y = (at.y - p.getY()) * 16;
        Direction f = s.getValue(FACING), d = side;
        for (Direction k = f; k != Direction.NORTH; k = k.getCounterClockWise()) { double t = x; x = z; z = -t; if (d.getAxis().isHorizontal()) d = d.getCounterClockWise(); }
        int column = Math.clamp((int) Math.floor((x + .5) * ACROSS), 0, ACROSS - 1), row = d == Direction.NORTH ? 0 : d == Direction.SOUTH ? 1 : z < 0 ? 0 : 1;
        return new int[]{d == Direction.UP || y >= BOARD[1] - .5 ? 1 : 0, column, row};
    }

    /** The place whose thing they'd take: the one they point at, else the one behind it, else those beside it. -1 for none. */
    static int full(Stock b, int[] at) {
        for (int c : new int[]{at[1], at[1] - 1, at[1] + 1}) if (c >= 0 && c < ACROSS) for (int k = 0; k < DEEP; k++) { int i = place(at[0], at[2] ^ k, c); if (b.goods[i] != 0) return i; }
        return -1;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState s, Level l, BlockPos p, Player who, BlockHitResult hit) {
        if (!(l.getBlockEntity(p) instanceof Stock b)) return InteractionResult.PASS;
        int i = full(b, pointed(s, p, hit.getLocation(), hit.getDirection()));
        if (i < 0) return InteractionResult.PASS;
        if (l instanceof ServerLevel L) {
            Goods g = Goods.of(b.goods[i]);
            ItemStack got = Goods.stack(b.goods[i]);
            b.take(i);
            net.lal.backrooms.achieve.Feats.fire(net.lal.backrooms.achieve.Feats.INTERACTED, who, "supply_shelf");
            if (g != null) L.playSound(null, p, g.sound(), SoundSource.BLOCKS, .7f, .94f + L.getRandom().nextFloat() * .12f);
            if (who.getMainHandItem().isEmpty() && !who.getInventory().contains(got)) who.setItemInHand(InteractionHand.MAIN_HAND, got);
            else if (!who.getInventory().add(got)) who.drop(got, false, null);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected InteractionResult useItemOn(ItemStack held, BlockState s, Level l, BlockPos p, Player who, InteractionHand hand, BlockHitResult hit) {
        byte code = Goods.codeOf(held);
        if (code == 0 || !(l.getBlockEntity(p) instanceof Stock b)) return InteractionResult.TRY_WITH_EMPTY_HAND;
        int[] at = pointed(s, p, hit.getLocation(), hit.getDirection());
        int near = place(at[0], at[2], at[1]), far = place(at[0], at[2] ^ 1, at[1]);
        if (b.goods[near] != 0) return InteractionResult.TRY_WITH_EMPTY_HAND;                                     // there's something there: that's what they want
        if (l instanceof ServerLevel L) {
            b.put(b.goods[far] == 0 && who.isShiftKeyDown() ? far : near, code);
            held.consume(1, who);
            L.playSound(null, p, Goods.of(code).sound(), SoundSource.BLOCKS, .6f, .8f + L.getRandom().nextFloat() * .08f);
        }
        return InteractionResult.SUCCESS;
    }

    // ------------------------------------------------------------------ filling up again

    @Override
    protected void randomTick(BlockState s, ServerLevel l, BlockPos p, RandomSource r) { if (l.getBlockEntity(p) instanceof Stock b && b.refill(l)) b.changed(); }

    /** What's on it. */
    public static class Stock extends BlockEntity implements RenderDataBlockEntity {
        public byte[] goods = new byte[PLACES];
        /** How many things it was built with: it never fills beyond that. */
        public int first;
        /** When it last came to be short, or was last added to. */
        public long since;
        /** Which rubbish lies on its lower board while nothing stands there: 0 none, else {@code supply_shelf_junk_}(this - 1). */
        public int junk;

        public Stock(BlockPos p, BlockState s) { super(STOCK, p, s); }

        public int count() { int n = 0; for (byte b : goods) if (b != 0) n++; return n; }

        /** As it is found: {@code food}, two to six things, mostly of the same sort on the same board; without, now and then some rubbish. */
        public void stock(long seed, boolean food) {
            Random r = new Random(seed);
            goods = new byte[PLACES];
            if (food) for (int n = 2 + r.nextInt(5), guard = 0; count() < n && guard < 60; guard++) {
                int board = r.nextInt(BOARDS), i = place(board, r.nextInt(DEEP), r.nextInt(ACROSS));
                if (goods[i] == 0) goods[i] = (r.nextInt(3) == 0 ? Goods.any(r) : Goods.any(new Random(seed * 0x9E3779B97F4A7C15L + board * 0xC2B2AE3D27D4EB4FL))).roll(r);
            }
            first = count();
            junk = !food && r.nextInt(3) == 0 ? 1 + r.nextInt(2) : 0;
            setChanged();
        }

        void take(int i) {
            if (level != null && count() >= first) since = level.getGameTime();
            goods[i] = 0;
            changed();
        }

        void put(int i, byte code) { goods[i] = code; changed(); }

        /** Whatever is due to have turned up by now, if nobody is near enough to see it. Whether anything did. */
        public boolean refill(ServerLevel l) {
            long due = (l.getGameTime() - since) / PERIOD;
            if (count() >= first || due < 1) return false;
            for (Player p : l.players()) if (!p.isSpectator() && p.blockPosition().closerThan(worldPosition, NEAR)) return false;
            Random r = new Random(worldPosition.asLong() * 0x9E3779B97F4A7C15L + since * 0xC2B2AE3D27D4EB4FL);
            boolean any = false;
            for (; due > 0 && count() < first; due--, since += PERIOD) {
                int i; do i = r.nextInt(PLACES); while (goods[i] != 0);
                goods[i] = Goods.any(r).roll(r);
                any = true;
            }
            return any;
        }

        /** (For the tests.) */
        public void changedForTest() { changed(); }

        void changed() { setChanged(); if (level != null) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS); }

        @Override
        protected void saveAdditional(ValueOutput out) {
            super.saveAdditional(out);
            StringBuilder b = new StringBuilder();
            for (byte g : goods) b.append((char) (g + 48));
            out.putString("goods", b.toString()); out.putInt("first", first); out.putLong("since", since); out.putInt("junk", junk);
        }

        @Override
        protected void loadAdditional(ValueInput in) {
            super.loadAdditional(in);
            String b = in.getStringOr("goods", "");
            byte[] to = new byte[PLACES];
            for (int i = 0; i < PLACES && i < b.length(); i++) to[i] = (byte) (b.charAt(i) - 48);
            goods = to; first = in.getIntOr("first", 0); since = in.getLongOr("since", 0); junk = in.getIntOr("junk", 0);
            if (level != null && level.isClientSide()) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_IMMEDIATE);        // drawn again
        }

        /** What client/StockedShelf draws: the sixteen places, then the rubbish. */
        @Override
        public Object getRenderData() { byte[] b = java.util.Arrays.copyOf(goods, PLACES + 1); b[PLACES] = (byte) junk; return b; }

        @Override
        public Packet<ClientGamePacketListener> getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }

        @Override
        public CompoundTag getUpdateTag(HolderLookup.Provider r) { return saveCustomOnly(r); }

        @Override
        public void preRemoveSideEffects(BlockPos p, BlockState s) {
            if (level instanceof ServerLevel l) for (byte g : goods) if (g != 0) Block.popResource(l, p, Goods.stack(g));
            super.preRemoveSideEffects(p, s);
        }
    }

    private static BlockBehaviour.Properties of(net.minecraft.world.level.material.MapColor c, net.minecraft.world.level.block.SoundType s) { return BackroomsMod.indestructible(c, s).noOcclusion(); }

    public static final Block SHELF = BackroomsMod.register("supply_shelf", SupplyShelfBlock::new, of(net.minecraft.world.level.material.MapColor.METAL, net.minecraft.world.level.block.SoundType.METAL).randomTicks()),
            PALLET = thing("level0_pallet", net.minecraft.world.level.block.SoundType.WOOD, 0, 0, 0, 16, 2.7, 16), BOXES = thing("level0_pallet_boxes", net.minecraft.world.level.block.SoundType.WOOD, 0, 0, 0, 16, 15, 16),
            FALLEN = thing("level0_fallen_box", net.minecraft.world.level.block.SoundType.WOOL, 3, 0, 3, 13, 8, 15), LADDER = thing("level0_stepladder", net.minecraft.world.level.block.SoundType.METAL, 2, 0, 2, 14, 16, 15);
    public static final List<Block> ALL = List.of(SHELF, PALLET, BOXES, FALLEN, LADDER);
    public static final BlockEntityType<Stock> STOCK = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "supply_shelf"), new BlockEntityType<>(Stock::new, Set.of(SHELF)));

    private static Block thing(String n, net.minecraft.world.level.block.SoundType s, double... b) {
        return BackroomsMod.register(n, p -> new net.lal.backrooms.level94.DecorBlock(p, b[0], b[1], b[2], b[3], b[4], b[5]), of(net.minecraft.world.level.material.MapColor.WOOD, s));
    }

    public static void init() {
        Goods.init();
        ServerBlockEntityEvents.BLOCK_ENTITY_LOAD.register((be, l) -> { if (be instanceof Stock b) b.refill(l); });        // come back to after a while
    }
}
