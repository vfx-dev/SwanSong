package com.ventooth.swansong.forge1122.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.ventooth.swansong.forge1122.Render;
import com.ventooth.swansong.shader.StateGraph.Stack;

import net.minecraft.client.renderer.RenderItem;
import net.minecraft.client.renderer.block.model.IBakedModel;

import org.spongepowered.asm.mixin.Mixin;

@Mixin(RenderItem.class)
public abstract class RenderItemMixin {
    @WrapMethod(method = "renderEffect")
    private void swansong$glint(IBakedModel model, Operation<Void> original) {
        if (Render.isManaged()) {
            if (Render.isShadowPass()) {
                return;
            }
            Render.push(Stack.ArmorGlint);
        }
        try {
            original.call(model);
        } finally {
            Render.pop(Stack.ArmorGlint);
        }
    }
}
