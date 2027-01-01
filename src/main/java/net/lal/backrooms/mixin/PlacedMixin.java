package net.lal.backrooms.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.lal.backrooms.facility.Placed;
import net.lal.backrooms.level1.WorkerEntity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.context.BlockPlaceContext;

/** What somebody puts up in the Parking Lot is written down, if it's something its workers would take out of a wall. */
@Mixin(BlockItem.class)
public abstract class PlacedMixin {
    @Inject(method = "place", at = @At("RETURN"))
    private void backrooms$placed(BlockPlaceContext c, CallbackInfoReturnable<InteractionResult> cir) {
        if (cir.getReturnValue().consumesAction() && c.getLevel() instanceof ServerLevel L && L.dimension() == net.lal.backrooms.level1.Level1.KEY && WorkerEntity.repairable(L.getBlockState(c.getClickedPos())))
            Placed.get(L).add(c.getClickedPos());
    }
}
