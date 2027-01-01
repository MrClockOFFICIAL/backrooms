package net.lal.backrooms.facility;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/** Shutter by the block of width: put up at the top of an opening, it takes as much of it as there is (up to six wide and four high) and as you've sections for. Sneaking: one wide. */
public class ShutterItem extends Item {
    public ShutterItem(Properties p) { super(p); }

    /** Where it'd go: the left end of its box, how wide, how high (0: there's no room). */
    public record Spot(BlockPos main, Direction facing, int w, int h) {}

    public Spot spot(BlockPlaceContext c) {
        Level l = c.getLevel();
        Direction f = c.getHorizontalDirection().getOpposite(), r = DoorBlock.right(f);
        BlockPos at = c.getClickedPos();
        int most = c.getPlayer() != null && c.getPlayer().isShiftKeyDown() ? 1 : c.getPlayer() != null && c.getPlayer().isCreative() ? 6 : Math.min(6, c.getItemInHand().getCount());
        if (!free(l, at) || !free(l, at.below())) return new Spot(at, f, 1, 0);
        int a = 0, b = 0;
        while (a + b + 1 < most && free(l, at.relative(r, -a - 1)) && free(l, at.relative(r, -a - 1).below())) a++;
        while (a + b + 1 < most && free(l, at.relative(r, b + 1)) && free(l, at.relative(r, b + 1).below())) b++;
        BlockPos m = at.relative(r, -a);
        int w = a + b + 1, h = 0;
        rows:
        while (h < 4) {
            for (int u = 0; u < w; u++) if (!free(l, m.relative(r, u).below(h + 1))) break rows;
            h++;
        }
        return new Spot(m, f, w, h);
    }

    private static boolean free(Level l, BlockPos p) { return !l.isOutsideBuildHeight(p.getY()) && l.getBlockState(p).canBeReplaced(); }

    @Override
    public InteractionResult useOn(UseOnContext u) {
        BlockPlaceContext c = new BlockPlaceContext(u);
        Spot s = spot(c);
        if (s.h == 0) { if (c.getPlayer() != null && !c.getLevel().isClientSide()) c.getPlayer().sendOverlayMessage(Component.translatable("door.backrooms.shutter_room")); return InteractionResult.FAIL; }
        if (!(c.getLevel() instanceof ServerLevel L)) return InteractionResult.SUCCESS;
        ShutterEntity e = put(L, s.main, s.facing, s.w, s.h);
        e.gather(c.getPlayer());
        L.playSound(null, s.main, net.minecraft.sounds.SoundEvents.NETHERITE_BLOCK_PLACE, net.minecraft.sounds.SoundSource.BLOCKS, 1, 1);
        c.getItemInHand().consume(s.w, c.getPlayer());
        return InteractionResult.SUCCESS;
    }

    public static ShutterEntity put(Level l, BlockPos main, Direction f, int w, int h) {
        BlockState s = Facility.SHUTTER.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, f).setValue(BlockStateProperties.OPEN, true);
        for (int v = 0; v <= h; v++) for (int u = 0; u < w; u++) l.setBlock(ShutterBlock.cell(main, f, u, v), s.setValue(ShutterBlock.U, u).setValue(ShutterBlock.V, v), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        ShutterEntity e = (ShutterEntity) l.getBlockEntity(main);
        e.begin(w, h);
        e.power();
        return e;
    }
}
