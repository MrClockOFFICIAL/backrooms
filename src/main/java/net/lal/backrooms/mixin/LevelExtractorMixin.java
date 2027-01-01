package net.lal.backrooms.mixin;

import net.lal.backrooms.level1.client.DriftView;
import net.lal.backrooms.longstair.client.StairView;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.SectionUpdateTracker;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.extract.LevelExtractor;
import net.minecraft.client.renderer.state.level.LevelRenderState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The endless staircase: what's drawn after somebody is moved along it has to be right in the very first frame ({@link StairView}); and the same in the Parking Lot ({@link DriftView}). */
@Mixin(LevelExtractor.class)
public class LevelExtractorMixin {
    @Shadow @Final private LevelRenderer levelRenderer;
    @Shadow private ClientLevel level;
    @Shadow private SectionUpdateTracker sectionUpdateTracker;
    @Shadow @Final private LevelRenderState levelRenderState;
    @Shadow private double prevCamRotX;

    @Inject(method = "extract", at = @At("HEAD"))
    private void backrooms$moved(DeltaTracker t, Camera c, float pt, CallbackInfo ci) {
        if (StairView.moved(level, c) | DriftView.moved(level, c)) prevCamRotX = Double.NaN;                 // (it only looks again at what's in view if you've turned)
    }

    /** In a jumpscare, one more thing in the room: a picture of what killed you, that no one else sees and nothing can touch. */
    @Inject(method = "extractVisibleEntities", at = @At("TAIL"))
    private void backrooms$scare(Camera c, Frustum f, DeltaTracker t, LevelRenderState state, CallbackInfo ci) {
        state.entityRenderStates.addAll(net.lal.backrooms.scare.client.Scares.creatures());
    }

    @Inject(method = "applyFrustum", at = @At("TAIL"))
    private void backrooms$visible(Frustum f, CallbackInfo ci) { StairView.visible(level, levelRenderer, f); DriftView.visible(level, levelRenderer, f); }

    @Inject(method = "extract", at = @At("TAIL"))
    private void backrooms$ahead(DeltaTracker t, Camera c, float pt, CallbackInfo ci) {
        StairView.ahead(level, levelRenderer, sectionUpdateTracker, levelRenderState.sectionUpdateRenderStates);
        DriftView.ahead(level, levelRenderer, sectionUpdateTracker, levelRenderState.sectionUpdateRenderStates);
    }
}
