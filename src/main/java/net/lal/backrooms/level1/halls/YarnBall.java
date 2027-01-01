package net.lal.backrooms.level1.halls;

import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** A ball of yarn. Use it to let it out, and again to stop: while it's out (it glints), and in your hand, it leaves a thread along the floor wherever you go. */
public final class YarnBall extends Item {
    /** How many blocks there are in one. */
    public static final int LONG = HallsConfig.get().yarn;

    public YarnBall(Properties p) { super(p); }

    public static boolean out(ItemStack s) { return s.has(DataComponents.ENCHANTMENT_GLINT_OVERRIDE); }

    @Override
    public InteractionResult use(Level l, Player p, InteractionHand hand) {
        ItemStack s = p.getItemInHand(hand);
        if (l.isClientSide()) return InteractionResult.SUCCESS;
        if (out(s)) s.remove(DataComponents.ENCHANTMENT_GLINT_OVERRIDE); else s.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
        l.playSound(null, p.blockPosition(), SoundEvents.WOOL_PLACE, SoundSource.PLAYERS, .5f, out(s) ? 1.3f : .9f);
        return InteractionResult.SUCCESS;
    }

    @Override
    public void inventoryTick(ItemStack s, ServerLevel L, Entity e, EquipmentSlot slot) {
        if (slot == null || slot.getType() != EquipmentSlot.Type.HAND || !out(s) || !(e instanceof Player p) || p.isSpectator() || !p.onGround()) return;
        lay(L, p, s);
    }

    /** A bit more of it, where somebody's standing, if there's none there. */
    public static boolean lay(ServerLevel L, Player p, ItemStack s) {
        BlockPos at = BlockPos.containing(p.getX(), p.getY() + .1, p.getZ());
        BlockState was = L.getBlockState(at), thread = Thread.at(L, at);
        if (!was.isAir() || !thread.canSurvive(L, at)) return false;
        L.setBlock(at, thread, Block.UPDATE_ALL);
        if (p.hasInfiniteMaterials()) return true;
        s.setDamageValue(s.getDamageValue() + 1);
        if (s.getDamageValue() >= LONG) s.shrink(1);
        return true;
    }
}
