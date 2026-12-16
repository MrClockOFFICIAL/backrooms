package net.lal.backrooms.rdd;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A debug block, one per tier (creative only): right-click it and a whole working Reality Displacement Device of that tier is built north of it
 * (the ring, regulator, generator with a full buffer, control assembly, computer with monitor and keyboard, two electromagnetic towers and the wiring).
 * It clears the box it builds in: 19 wide, 16 deep, 11 high, starting at the block's own height.
 */
public class RddDebugBlock extends Block {
    private final int tier;

    public RddDebugBlock(BlockBehaviour.Properties props, int tier) {
        super(props);
        this.tier = tier;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, net.minecraft.world.phys.BlockHitResult hit) {
        if (!(level instanceof ServerLevel server)) return InteractionResult.SUCCESS;
        if (!player.isCreative()) {
            player.sendOverlayMessage(Component.literal("Creative mode only."));
            return InteractionResult.SUCCESS;
        }
        build(server, pos.offset(-4, 0, -6), tier);
        player.sendOverlayMessage(Component.literal("Built a tier " + tier + " device north of this block. The computer is on its west end."));
        return InteractionResult.SUCCESS;
    }

    /** Builds a whole machine of one tier: the frame along x from o, regulator in front, towers either side, floor wiring to them, a charged generator, control and computer (with monitor and keyboard). Returns the computer's position. */
    public static BlockPos build(ServerLevel L, BlockPos o, int t) {
        for (BlockPos q : BlockPos.betweenClosed(o.offset(-6, -1, -15), o.offset(12, 10, 5))) {
            L.getChunk(q);
            L.setBlock(q, q.getY() == o.getY() - 1 ? net.minecraft.world.level.block.Blocks.SMOOTH_STONE.defaultBlockState() : net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        }
        for (int i = 0; i < 9; i++)
            for (int j = 0; j < 9; j++) {
                if (!RddMultiblock.ring(i, j)) continue;
                boolean coil = false;
                for (int[] c : RddMultiblock.COILS) coil |= c[0] == i && c[1] == j;
                Block b = coil ? Rdd.COIL[t - 1] : (j == 8 && i == 4) ? Rdd.CORE[t - 1] : Rdd.CASING[t - 1];
                BlockState st = b.defaultBlockState();
                if (st.hasProperty(HorizontalDirectionalBlock.FACING)) st = st.setValue(HorizontalDirectionalBlock.FACING, Direction.NORTH);
                L.setBlock(o.offset(i, j, 0), st, Block.UPDATE_ALL);
            }
        L.setBlock(o.offset(2, 0, -1), Rdd.REGULATOR[t - 1].defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, Direction.NORTH), Block.UPDATE_ALL);
        L.setBlock(o.offset(4, 0, -2), Rdd.GENERATOR_BLOCK[t - 1].defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, Direction.NORTH), Block.UPDATE_ALL);
        Block wire = RddInstall.WIRE[(t - 1) % 3];
        java.util.List<BlockPos> run = new java.util.ArrayList<>();
        run.add(o.offset(2, 0, -2));
        for (int x = 2; x <= 12; x++) run.add(o.offset(x, 0, -3));
        run.add(o.offset(12, 0, -2));
        run.add(o.offset(12, 0, -1));
        run.add(o.offset(12, 0, 0));
        for (int x = 1; x >= -1; x--) run.add(o.offset(x, 0, -1));
        run.add(o.offset(-1, 0, 0));
        for (BlockPos q : run) L.setBlock(q, wire.defaultBlockState(), Block.UPDATE_ALL);
        tower(L, o.offset(-2, 0, 0));
        tower(L, o.offset(11, 0, 0));
        for (BlockPos q : run) L.setBlock(q, ((RddInstall.Wire) wire).connectTest(L, q), Block.UPDATE_ALL);
        L.setBlock(o.offset(-2, 0, -1), Rdd.CONTROL[t - 1].defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, Direction.NORTH), Block.UPDATE_ALL);
        BlockPos comp = o.offset(-2, 0, -3);
        L.setBlock(comp, Rdd.COMPUTER[t - 1].defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, Direction.NORTH), Block.UPDATE_ALL);
        L.setBlock(comp.above(), RddInstall.MONITOR.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, Direction.NORTH), Block.UPDATE_ALL);
        L.setBlock(comp.east(), RddInstall.KEYBOARD.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, Direction.NORTH), Block.UPDATE_ALL);
        if (L.getBlockEntity(o.offset(4, 0, -2)) instanceof RddGenerator g) g.charge(g.capacity());
        return comp;
    }

    private static void tower(ServerLevel L, BlockPos base) {
        for (int k = 0; k < 4; k++)
            L.setBlock(base.above(k), RddInstall.TOWER.defaultBlockState().setValue(RddInstall.Tower.PART, k).setValue(RddInstall.Tower.FACING, Direction.NORTH), Block.UPDATE_CLIENTS);
    }
}
