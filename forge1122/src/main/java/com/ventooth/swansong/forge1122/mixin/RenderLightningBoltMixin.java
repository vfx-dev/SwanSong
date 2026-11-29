package com.ventooth.swansong.forge1122.mixin;

import com.ventooth.swansong.forge1122.Render;
import com.ventooth.swansong.forge1122.SwanSongForge;

import net.minecraft.client.renderer.entity.RenderLightningBolt;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(RenderLightningBolt.class)
public abstract class RenderLightningBoltMixin {
    @Inject(method = "doRender(Lnet/minecraft/entity/effect/EntityLightningBolt;DDDFF)V", at = @At("HEAD"))
    private void swansong$whiteBolt(CallbackInfo ci) {
        if (SwanSongForge.ENGINE.isInitializedImpl()) {
            Render.bindWhiteTexture();
            Render.fullBrightLightmap();
        }
    }
}
