package com.ventooth.swansong.forge1122.mixin;

import com.ventooth.swansong.forge1122.Render;
import com.ventooth.swansong.forge1122.SwanSongForge;

import net.minecraft.client.renderer.entity.layers.LayerEnderDragonDeath;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LayerEnderDragonDeath.class)
public abstract class LayerEnderDragonDeathMixin {
    @Inject(method = "doRenderLayer(Lnet/minecraft/entity/boss/EntityDragon;FFFFFFF)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/RenderHelper;disableStandardItemLighting()V"))
    private void swansong$whiteBeams(CallbackInfo ci) {
        if (SwanSongForge.ENGINE.isInitializedImpl()) {
            Render.bindWhiteTexture();
            Render.fullBrightLightmap();
        }
    }
}
