package com.ventooth.swansong.forge1122.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.ventooth.swansong.forge1122.Render;

import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.renderer.tileentity.TileEntitySignRenderer;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(TileEntitySignRenderer.class)
public abstract class TileEntitySignRendererMixin {
    @WrapOperation(method = "render(Lnet/minecraft/tileentity/TileEntitySign;DDDFIF)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/FontRenderer;drawString(Ljava/lang/String;III)I"), require = 2)
    private int swansong$skipShadowText(FontRenderer font, String text, int x, int y, int color, Operation<Integer> original) {
        if (Render.isShadowPass()) {
            return 0;
        }
        return original.call(font, text, x, y, color);
    }
}
