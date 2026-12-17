package com.ventooth.swansong.forge1122.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.ventooth.swansong.forge1122.PBRHolder;

import net.minecraft.client.renderer.texture.SimpleTexture;
import net.minecraft.util.ResourceLocation;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

import java.awt.image.BufferedImage;

@Mixin(SimpleTexture.class)
public abstract class SimpleTextureMixin {
    @Shadow
    @Final
    protected ResourceLocation textureLocation;

    @WrapOperation(method = "loadTexture", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/texture/TextureUtil;uploadTextureImageAllocate(ILjava/awt/image/BufferedImage;ZZ)I"))
    private int swansong$initPbr(int textureId, BufferedImage image, boolean blur, boolean clamp, Operation<Integer> original) {
        ((PBRHolder) this).swansong$pbr().init(textureLocation.toString(), image.getWidth(), image.getHeight(), blur, clamp, false);
        return original.call(textureId, image, blur, clamp);
    }
}
