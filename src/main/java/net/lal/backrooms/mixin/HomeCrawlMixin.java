package net.lal.backrooms.mixin;

import net.lal.backrooms.home.Home;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** In Liminal Home and Level Fun, sneaking at a gap one block high gets you down on your stomach, so you can crawl in: the game by itself only lets you go on crawling. */
@Mixin(Player.class)
public abstract class HomeCrawlMixin {
    @Inject(method = "getDesiredPose", at = @At("RETURN"), cancellable = true)
    private void backrooms$crawl(CallbackInfoReturnable<Pose> cir) {
        Player p = (Player) (Object) this;
        if (cir.getReturnValue() != Pose.CROUCHING || !Home.in(p.level()) && !net.lal.backrooms.fun.Fun.in(p.level())) return;
        BlockPos at = p.blockPosition();
        for (Direction d : Direction.Plane.HORIZONTAL) {
            BlockPos q = at.relative(d);
            var over = p.level().getBlockState(q.above()).getCollisionShape(p.level(), q.above());
            if (p.level().getBlockState(q).getCollisionShape(p.level(), q).isEmpty() && !over.isEmpty() && over.min(Direction.Axis.Y) < .4) { cir.setReturnValue(Pose.SWIMMING); return; }
        }
    }
}
