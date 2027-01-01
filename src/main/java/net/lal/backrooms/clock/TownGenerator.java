package net.lal.backrooms.clock;

import net.lal.backrooms.rdd.RddBlocks;
import net.lal.backrooms.rdd.RddGenerator;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;

/** The generator under the Base [BRIEF 31 Dec: "a new looking generator"] (tools/make_town_power.py): coal, brass and army green, two blocks wide. It works as the old one did. */
public class TownGenerator extends RddBlocks.Generator {
    public static final BooleanProperty MAIN = BooleanProperty.create("main");

    public TownGenerator(Properties p) {
        super(p, 1);
        registerDefaultState(defaultBlockState().setValue(MAIN, true));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACING, LIT, MAIN); }

    /** Where its other block is, from either: on the right as you look at its front. */
    public static BlockPos other(BlockState s, BlockPos p) { return p.relative(s.getValue(MAIN) ? s.getValue(FACING).getCounterClockWise() : s.getValue(FACING).getClockWise()); }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext c) {
        BlockState s = super.getStateForPlacement(c);
        return s != null && c.getLevel().getBlockState(other(s, c.getClickedPos())).canBeReplaced(c) ? s : null;
    }

    @Override
    public void setPlacedBy(Level l, BlockPos p, BlockState s, LivingEntity by, ItemStack st) {
        super.setPlacedBy(l, p, s, by, st);
        if (!l.isClientSide()) l.setBlock(other(s, p), s.setValue(MAIN, false), 3);
    }

    @Override
    protected BlockState updateShape(BlockState s, LevelReader l, ScheduledTickAccess t, BlockPos p, Direction d, BlockPos np, BlockState ns, RandomSource r) {
        if (!np.equals(other(s, p))) return s;
        if (!ns.is(this)) return Blocks.AIR.defaultBlockState();
        return s.getValue(MAIN) ? s : s.setValue(LIT, ns.getValue(LIT));
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos p, BlockState s) { return s.getValue(MAIN) ? new Power(p, s) : null; }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level l, BlockState s, BlockEntityType<T> type) {
        return l.isClientSide() ? null : createTickerHelper(type, TownGate.POWERED, Power::tick);
    }

    @Override
    protected InteractionResult useItemOn(ItemStack st, BlockState s, Level l, BlockPos p, Player by, InteractionHand h, BlockHitResult hit) {
        BlockPos m = s.getValue(MAIN) ? p : other(s, p);
        return l.getBlockState(m).is(this) ? super.useItemOn(st, l.getBlockState(m), l, m, by, h, hit) : InteractionResult.PASS;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState s, Level l, BlockPos p, Player by, BlockHitResult hit) {
        BlockPos m = s.getValue(MAIN) ? p : other(s, p);
        return l.getBlockState(m).is(this) ? super.useWithoutItem(l.getBlockState(m), l, m, by, hit) : InteractionResult.PASS;
    }

    public static class Power extends RddGenerator {
        /** On the client: how far round its wheels are, how fast they're going, and when that was worked out. */
        public double turned, rate, looked;
        private int told = -1;

        public Power(BlockPos p, BlockState s) { super(TownGate.POWERED, p, s); }

        /** It goes while it burns, and while the machine it feeds is open. */
        @Override
        protected boolean going(boolean burning) {
            return burning || level instanceof ServerLevel L && L.dimension() == ClockDimension.KEY && (TownGate.warming(L) > 0 || TownGate.left(L) > 0) && worldPosition.equals(TownGate.generator(TownPlan.of(L)));
        }

        static void tick(Level l, BlockPos p, BlockState s, Power g) {
            serverTick(l, p, s, g);
            if (l.getGameTime() % 10 != 0) return;
            if (g.told != g.buffer()) { g.told = g.buffer(); l.sendBlockUpdated(p, s, s, Block.UPDATE_CLIENTS); }
            BlockPos o = other(s, p);
            BlockState now = l.getBlockState(p), b = l.getBlockState(o);
            if (now.is(s.getBlock()) && b.is(s.getBlock()) && b.getValue(LIT) != now.getValue(LIT)) l.setBlock(o, b.setValue(LIT, now.getValue(LIT)), Block.UPDATE_CLIENTS);
        }

        @Override
        public CompoundTag getUpdateTag(HolderLookup.Provider r) { return saveCustomOnly(r); }

        @Override
        public Packet<ClientGamePacketListener> getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }
    }
}
