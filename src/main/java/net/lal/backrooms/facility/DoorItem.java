package net.lal.backrooms.facility;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/** A whole door, frame and all, put up in one go: centred on the block that's clicked, facing whoever puts it up. */
public class DoorItem extends Item {
    public final DoorKind kind;

    public DoorItem(DoorKind kind, Item.Properties p) { super(p); this.kind = kind; }

    /** Where it would go. {@code main}: the cell at the bottom left of the opening. */
    public record Spot(BlockPos main, Direction facing, boolean room) {}

    /** Where one would go if it were put up there now, and whether there's room. */
    public Spot spot(BlockPlaceContext c) {
        Direction f = c.getHorizontalDirection().getOpposite();
        BlockPos main = c.getClickedPos().relative(DoorBlock.right(f), -((kind.w() - 1) / 2));
        Level l = c.getLevel();
        boolean ok = true;
        for (BlockPos q : DoorBlock.cells(main, f, kind))
            if (l.isOutsideBuildHeight(q.getY()) || !l.getWorldBorder().isWithinBounds(q) || !l.getBlockState(q).canBeReplaced() || c.getPlayer() != null && !c.getPlayer().mayUseItemAt(q, c.getClickedFace(), c.getItemInHand())) { ok = false; break; }
        if (ok) {
            AABB all = new AABB(DoorBlock.cell(main, f, 0, 0)).minmax(new AABB(DoorBlock.cell(main, f, kind.w() + 1, kind.h())));
            ok = l.getEntities((Entity) null, all.deflate(.07), e -> e.isAlive() && e.blocksBuilding && !e.isSpectator()).isEmpty();
        }
        return new Spot(main, f, ok);
    }

    @Override
    public InteractionResult useOn(UseOnContext u) {
        BlockPlaceContext c = new BlockPlaceContext(u);
        Level l = c.getLevel();
        Player by = c.getPlayer();
        Spot s = spot(c);
        if (!s.room) {
            if (by != null && !l.isClientSide()) by.sendOverlayMessage(Component.translatable("door.backrooms.no_room", kind.w() + 2, kind.h() + 1));
            return InteractionResult.FAIL;
        }
        if (!(l instanceof ServerLevel)) return InteractionResult.SUCCESS;
        put(l, s.main, s.facing, kind, c.getItemInHand());
        l.playSound(null, s.main, net.minecraft.sounds.SoundEvents.NETHERITE_BLOCK_PLACE, net.minecraft.sounds.SoundSource.BLOCKS, 1, .7f);
        DoorEntity d = DoorBlock.door(l, s.main);
        d.ownPanel();
        d.gather(by);
        c.getItemInHand().consume(1, by);
        if (by != null) by.sendOverlayMessage(Component.translatable("door.backrooms.words_hint"));
        return InteractionResult.SUCCESS;
    }

    /** Puts one up, whatever's there. */
    public static DoorEntity put(Level l, BlockPos main, Direction facing, DoorKind k, net.minecraft.world.item.ItemStack from) {
        BlockState s = Facility.DOOR.defaultBlockState().setValue(DoorBlock.FACING, facing);
        for (int v = 0; v <= k.h(); v++) for (int u = 0; u <= k.w() + 1; u++)
            l.setBlock(DoorBlock.cell(main, facing, u, v), s.setValue(DoorBlock.U, u).setValue(DoorBlock.V, v), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        DoorEntity d = (DoorEntity) l.getBlockEntity(main);
        d.begin(k, from);
        for (BlockPos q : DoorBlock.cells(main, facing, k)) l.updateNeighborsAt(q, Facility.DOOR);
        d.power();
        return d;
    }
}
