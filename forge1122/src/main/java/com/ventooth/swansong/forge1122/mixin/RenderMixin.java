package com.ventooth.swansong.forge1122.mixin;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.ventooth.swansong.forge1122.Render;
import com.ventooth.swansong.forge1122.SwanSongForge;

import net.minecraft.entity.Entity;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(net.minecraft.client.renderer.entity.Render.class)
public abstract class RenderMixin {
    @WrapWithCondition(method = "doRenderShadowAndFire", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/entity/Render;renderShadow(Lnet/minecraft/entity/Entity;DDDFF)V"))
    private boolean swansong$circleShadow(net.minecraft.client.renderer.entity.Render<?> renderer,
                                          Entity entity,
                                          double x,
                                          double y,
                                          double z,
                                          float alpha,
                                          float partialTicks) {
        if (!SwanSongForge.ENGINE.isInitializedImpl()) {
            return true;
        }
        if (SwanSongForge.ENGINE.shadowPassExists()) {
            return false;
        }
        Render.resetEntityColor();
        Render.fullBrightLightmap();
        return true;
    }

    @Inject(method = "renderLivingLabel", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/entity/Render;getFontRendererFromRenderManager()Lnet/minecraft/client/gui/FontRenderer;"), cancellable = true)
    private void swansong$nameTag(CallbackInfo ci) {
        if (Render.isManaged()) {
            if (Render.isShadowPass()) {
                ci.cancel();
                return;
            }
            Render.resetEntityColor();
            Render.bindWhiteTexture();
        }
    }
}
