package com.ventooth.swansong.forge1122.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.ventooth.swansong.forge1122.Render;
import com.ventooth.swansong.shader.StateGraph.Stack;

import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.entity.EntityLiving;

import org.spongepowered.asm.mixin.Mixin;

@Mixin(RenderLiving.class)
public abstract class RenderLivingMixin {
    @WrapMethod(method = "renderLeash")
    private void swansong$leash(EntityLiving entity, double x, double y, double z, float entityYaw, float partialTicks, Operation<Void> original) {
        if (Render.isManaged() && entity.getLeashHolder() != null) {
            Render.bindWhiteTexture();
            Render.push(Stack.Leash);
            try {
                original.call(entity, x, y, z, entityYaw, partialTicks);
            } finally {
                Render.pop(Stack.Leash);
            }
        } else {
            original.call(entity, x, y, z, entityYaw, partialTicks);
        }
    }
}
