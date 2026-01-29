package com.example.examplemod;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.WolfRenderer;
import net.minecraft.client.renderer.entity.layers.WolfCollarLayer;
import net.minecraft.client.renderer.entity.state.WolfRenderState;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.animal.wolf.Wolf;

public final class CorgiRenderer extends WolfRenderer {
    private static final ResourceLocation CORGI_STANDARD =
            ResourceLocation.fromNamespaceAndPath(ExampleMod.MODID, "textures/entity/corgi.png");
    private static final ResourceLocation CORGI_BLUE =
            ResourceLocation.fromNamespaceAndPath(ExampleMod.MODID, "textures/entity/corgi_blue.png");
    private static final ResourceLocation CORGI_RED =
            ResourceLocation.fromNamespaceAndPath(ExampleMod.MODID, "textures/entity/corgi_red.png");

    private int currentVariant = 0;

    public CorgiRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
        this.layers.removeIf(layer -> layer instanceof WolfCollarLayer);
    }

    @Override
    public void extractRenderState(Wolf entity, WolfRenderState state, float partialTick) {
        super.extractRenderState(entity, state, partialTick);
        // Store the variant when extracting render state
        if (entity instanceof CorgiEntity corgi) {
            this.currentVariant = corgi.getVariant();
        }
    }

    @Override
    public ResourceLocation getTextureLocation(WolfRenderState state) {
        return switch (currentVariant) {
            case 1 -> CORGI_BLUE;
            case 2 -> CORGI_RED;
            default -> CORGI_STANDARD;
        };
    }
}
