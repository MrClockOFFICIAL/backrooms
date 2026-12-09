package net.lal.backrooms.clock.client;

import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.clock.CarEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.Identifier;

public class CarRenderer extends MobRenderer<CarEntity, CarRenderState, CarModel> {
    private static final Identifier[] TEX = new Identifier[5];
    static {
        for (int i = 0; i < 5; i++) TEX[i] = Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "textures/entity/suburb_car_" + i + ".png");
    }

    public CarRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new CarModel(ctx.bakeLayer(CarModel.LAYER)), 1.2f);
    }

    @Override
    public CarRenderState createRenderState() {
        return new CarRenderState();
    }

    @Override
    public void extractRenderState(CarEntity e, CarRenderState s, float pt) {
        super.extractRenderState(e, s, pt);
        s.variant = e.variant();
        s.flash = e.flashing();
    }

    @Override
    public Identifier getTextureLocation(CarRenderState s) {
        return TEX[Math.floorMod(s.variant, 5)];
    }
}
