package com.ventooth.swansong.forge1122.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.ventooth.swansong.forge1122.Render;
import com.ventooth.swansong.shader.StateGraph.Stack;

import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.entity.Entity;

import org.spongepowered.asm.mixin.Mixin;

@Mixin(RenderManager.class)
public abstract class RenderManagerMixin {
    @WrapMethod(method = "renderDebugBoundingBox")
    private void swansong$hitbox(Entity entity, double x, double y, double z, float entityYaw, float partialTicks, Operation<Void> original) {
        if (Render.isManaged()) {
            if (Render.isShadowPass()) {
                return;
            }
            Render.push(Stack.AABBOutline);
            Render.bindWhiteTexture();
            Render.fullBrightLightmap();
        }
        try {
            original.call(entity, x, y, z, entityYaw, partialTicks);
        } finally {
            Render.pop(Stack.AABBOutline);
        }
    }
}
