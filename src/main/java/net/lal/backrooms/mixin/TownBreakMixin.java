package net.lal.backrooms.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.clock.ClockBlocks;
import net.lal.backrooms.clock.ClockDimension;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;

/** Everything in the clock town can be broken: the furniture it shares with the levels where nothing can, as well. */
@Mixin(BlockBehaviour.BlockStateBase.class)
public abstract class TownBreakMixin {
    @Inject(method = "getDestroyProgress", at = @At("HEAD"), cancellable = true)
    private void backrooms$town(Player player, BlockGetter level, BlockPos pos, CallbackInfoReturnable<Float> cir) {
        if (!(level instanceof Level l) || l.dimension() != ClockDimension.KEY) return;
        BlockState s = (BlockState) (Object) this;
        if (s.getDestroySpeed(level, pos) >= 0 || s.is(ClockBlocks.CLOCK_CRACK) || !BuiltInRegistries.BLOCK.getKey(s.getBlock()).getNamespace().equals(BackroomsMod.MOD_ID)) return;
        cir.setReturnValue(player.getDestroySpeed(s) / 45);
    }
}
