package com.ventooth.swansong.forge1122.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import com.ventooth.swansong.forge1122.PBRHolder;
import com.ventooth.swansong.forge1122.Render;
import com.ventooth.swansong.forge1122.SwanSongForge;
import com.ventooth.swansong.shader.ShaderSamplers;

import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.texture.ITextureObject;
import net.minecraft.client.renderer.texture.TextureManager;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(TextureManager.class)
public abstract class TextureManagerMixin {
    @Inject(method = "bindTexture", at = @At("RETURN"))
    private void swansong$bindPbr(CallbackInfo ci, @Local ITextureObject texture) {
        if (Render.isManaged() && GlStateManager.activeTextureUnit == 0) {
            SwanSongForge.ENGINE.bindPbr(texture instanceof PBRHolder holder ? holder.swansong$pbr() : null);
            GlStateManager.textureState[ShaderSamplers.GBuffer.normals()].textureName = -1;
            GlStateManager.textureState[ShaderSamplers.GBuffer.specular()].textureName = -1;
        }
    }
}
