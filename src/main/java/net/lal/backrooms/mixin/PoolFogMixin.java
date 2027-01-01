package net.lal.backrooms.mixin;

import net.lal.backrooms.pools.client.PoolClient;
import net.minecraft.client.renderer.fog.FogData;
import net.minecraft.client.renderer.fog.FogRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The poolrooms' mint rooms are mint only by fog: the fog colour is pulled to a green and closed in a little. And the floors under the deck are darker the deeper they are. (The rest is untouched.) */
@Mixin(FogRenderer.class)
public abstract class PoolFogMixin {
    @Inject(method = "setupFog", at = @At("RETURN"), require = 0)
    private void backrooms$tint(CallbackInfoReturnable<FogData> cir) {
        FogData d = cir.getReturnValue();
        if (d == null) return;
        place(d);
        net.lal.backrooms.fun.client.FunClient.fog(d);
        net.lal.backrooms.longstair.client.StairClient.fog(d);
        net.lal.backrooms.fisher_mill.client.FlourFog.fog(d);
        net.lal.backrooms.clock.client.TownMachines.fog(d);
        net.lal.backrooms.collective.client.CollectiveFog.fog(d);
        net.lal.backrooms.scare.client.Scares.fog(d);
        float a = PoolClient.fog();                                                     // and what fills the whole floor now and then: white, or the chlorine's yellow-green
        if (a < 0.005f) return;
        boolean gas = PoolClient.gas();
        float c = Math.min(1, a * 1.4f), lit = 1 - PoolClient.dark() * 0.75f, end = 90 * (float) Math.pow((gas ? 13f : 7f) / 90, a);
        d.color.set(d.color.x + ((gas ? 0.68f : 0.84f) * lit - d.color.x) * c, d.color.y + ((gas ? 0.74f : 0.88f) * lit - d.color.y) * c, d.color.z + ((gas ? 0.26f : 0.89f) * lit - d.color.z) * c, d.color.w);
        d.environmentalStart = Math.min(d.environmentalStart, 0);
        d.renderDistanceStart = Math.min(d.renderDistanceStart, 0);
        d.environmentalEnd = Math.min(d.environmentalEnd, end);
        d.renderDistanceEnd = Math.min(d.renderDistanceEnd, end);
    }

    @org.spongepowered.asm.mixin.Unique
    private static void place(FogData d) {
        float k = PoolClient.dark();
        if (k > 0.01f) {                                                               // under the deck: the distance goes dark, and closes in
            float m = (1 - k * 1.1f) * (PoolClient.tint() == 4 ? 0.5f : 1);                   // (water fog brightens as your eyes get used to it: not down here)
            d.color.set(d.color.x * m, d.color.y * m, d.color.z * m, d.color.w);
            d.environmentalStart *= 1 - k;
            d.environmentalEnd = Math.min(d.environmentalEnd, 190 - 150 * k);
        }
        if (PoolClient.tint() == 5) {                                                   // the steam corridors: warm haze, a few blocks and no more
            d.color.set(0.86f, 0.84f, 0.79f, d.color.w);
            d.environmentalStart = d.renderDistanceStart = 0f;
            d.environmentalEnd = Math.min(d.environmentalEnd, 9f);
            d.renderDistanceEnd = Math.min(d.renderDistanceEnd, 9f);
            return;
        }
        if (PoolClient.tint() == 7) {                                                   // the greenhouse: a warm haze under the glass
            d.color.set(0.90f, 0.93f, 0.84f, d.color.w);
            d.environmentalStart = d.renderDistanceStart = 2f;
            d.environmentalEnd = Math.min(d.environmentalEnd, 60f);
            d.renderDistanceEnd = Math.min(d.renderDistanceEnd, 60f);
            return;
        }
        if (PoolClient.tint() != 1) return;
        d.color.set(d.color.x * 0.35f + 0.30f * 0.65f, d.color.y * 0.35f + 0.85f * 0.65f, d.color.z * 0.35f + 0.65f * 0.65f, d.color.w);
        d.environmentalStart = 0f;
        d.environmentalEnd = Math.min(d.environmentalEnd, 56f);
        d.renderDistanceStart = 0f;
        d.renderDistanceEnd = Math.min(d.renderDistanceEnd, 56f);
    }
}
