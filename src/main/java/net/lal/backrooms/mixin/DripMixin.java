package net.lal.backrooms.mixin;

import net.lal.backrooms.pools.FloorBlocks;
import net.lal.backrooms.pools.Poolrooms;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** No water drips through a floor in the poolrooms: the game's own drips under water are off there, but for the blocks tagged {@code backrooms:pool_drips}. */
@Mixin(ClientLevel.class)
public abstract class DripMixin {
    @Inject(method = "trySpawnDripParticles", at = @At("HEAD"), cancellable = true)
    private void backrooms$dry(BlockPos pos, BlockState state, ParticleOptions drip, boolean top, CallbackInfo ci) {
        ClientLevel self = (ClientLevel) (Object) this;
        if (self.dimension() == Poolrooms.KEY && net.lal.backrooms.pools.PoolConfig.get().noDrips && !state.is(FloorBlocks.DRIPS)) {
            Poolrooms.dripsStopped++;
            ci.cancel();
        }
    }
}
