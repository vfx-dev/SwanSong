package com.ventooth.swansong.forge1122.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.ventooth.swansong.forge1122.Render;
import com.ventooth.swansong.shader.StateGraph.Stack;

import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.RenderFish;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(RenderFish.class)
public abstract class RenderFishMixin {
    @WrapOperation(method = "doRender(Lnet/minecraft/entity/projectile/EntityFishHook;DDDFF)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/Tessellator;draw()V", ordinal = 1))
    private void swansong$wrapLine(Tessellator tessellator, Operation<Void> original) {
        if (Render.isManaged()) {
            Render.bindWhiteTexture();
            Render.push(Stack.Leash);
            try {
                original.call(tessellator);
            } finally {
                Render.pop(Stack.Leash);
            }
        } else {
            original.call(tessellator);
        }
    }
}
