package net.lal.backrooms.mixin;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import net.lal.backrooms.Ahead;
import net.minecraft.server.level.ChunkMap;
import net.minecraft.server.level.ServerLevel;

/** The backrooms' levels load no farther than their fog lets anyone see. */
@Mixin(ChunkMap.class)
public class ViewDistanceMixin {
    @Shadow @Final ServerLevel level;

    @ModifyVariable(method = "setServerViewDistance", at = @At("HEAD"), argsOnly = true)
    private int backrooms$fog(int chunks) {
        return Math.min(chunks, Ahead.farthest(level.dimension()));
    }
}
