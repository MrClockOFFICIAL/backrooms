package net.lal.backrooms.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.lal.backrooms.facility.Asked;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntitySpawnRequest;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

/** Remembers of a creature that somebody asked for it (an egg, a command) or that it was saved there: those may be in a sealed room. */
@Mixin(EntityType.class)
public abstract class WhyHereMixin {
    @Inject(method = "create(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/EntitySpawnRequest;)Lnet/minecraft/world/entity/Entity;", at = @At("RETURN"))
    private void backrooms$why(Level level, EntitySpawnRequest asked, CallbackInfoReturnable<Entity> cir) {
        EntitySpawnReason why = asked.reason();
        if (cir.getReturnValue() instanceof Asked a && (why == EntitySpawnReason.SPAWN_ITEM_USE || why == EntitySpawnReason.COMMAND || why == EntitySpawnReason.LOAD || why == EntitySpawnReason.DIMENSION_TRAVEL
                || why == EntitySpawnReason.DISPENSER || why == EntitySpawnReason.BUCKET)) a.backrooms$ask();
    }
}
