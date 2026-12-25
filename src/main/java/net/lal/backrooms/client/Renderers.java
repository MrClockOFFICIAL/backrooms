package net.lal.backrooms.client;

import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;

/** Renderer registration, all in one place. */
public final class Renderers {
    private Renderers() {}

    public static <T extends Entity> void entity(EntityType<? extends T> type, EntityRendererProvider<T> provider) {
        net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry.register(type, provider);
    }

    public static <T extends BlockEntity, S extends BlockEntityRenderState> void blockEntity(
            BlockEntityType<? extends T> type, BlockEntityRendererProvider<T, S> provider) {
        net.fabricmc.fabric.api.client.rendering.v1.BlockEntityRendererRegistry.register(type, provider);
    }
}
