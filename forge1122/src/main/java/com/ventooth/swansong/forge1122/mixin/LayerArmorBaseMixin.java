package com.ventooth.swansong.forge1122.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.ventooth.swansong.forge1122.Render;
import com.ventooth.swansong.shader.StateGraph.Stack;

import net.minecraft.client.model.ModelBase;
import net.minecraft.client.renderer.entity.RenderLivingBase;
import net.minecraft.client.renderer.entity.layers.LayerArmorBase;
import net.minecraft.entity.EntityLivingBase;

import org.spongepowered.asm.mixin.Mixin;

@Mixin(LayerArmorBase.class)
public abstract class LayerArmorBaseMixin {
    @WrapMethod(method = "renderEnchantedGlint")
    private static void swansong$glint(RenderLivingBase<?> renderer, EntityLivingBase entity, ModelBase model,
                                       float limbSwing, float limbSwingAmount,
                                       float partialTicks, float ageInTicks,
                                       float netHeadYaw, float headPitch, float scale, Operation<Void> original) {
        if (Render.isManaged()) {
            if (Render.isShadowPass()) {
                return;
            }
            Render.push(Stack.ArmorGlint);
        }
        try {
            original.call(renderer, entity, model, limbSwing, limbSwingAmount, partialTicks, ageInTicks, netHeadYaw, headPitch, scale);
        } finally {
            Render.pop(Stack.ArmorGlint);
        }
    }
}
