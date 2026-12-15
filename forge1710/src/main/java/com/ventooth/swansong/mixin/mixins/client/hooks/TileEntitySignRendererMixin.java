/*
 * Swansong
 *
 * Copyright 2025 Ven, FalsePattern
 *
 * This software is licensed under the Open Software License version
 * 3.0. The full text of this license can be found in https://opensource.org/licenses/OSL-3.0
 * or in the LICENSES directory which is distributed along with the software.
 */

package com.ventooth.swansong.mixin.mixins.client.hooks;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.ventooth.swansong.api.ShaderStateInfo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.renderer.tileentity.TileEntitySignRenderer;

@Mixin(TileEntitySignRenderer.class)
public abstract class TileEntitySignRendererMixin {
    @WrapOperation(method = "renderTileEntityAt(Lnet/minecraft/tileentity/TileEntitySign;DDDF)V",
                   at = @At(value = "INVOKE",
                            target = "Lnet/minecraft/client/gui/FontRenderer;drawString(Ljava/lang/String;III)I"),
                   require = 2)
    private int skip_ShadowText(FontRenderer font, String text, int x, int y, int color, Operation<Integer> original) {
        if (ShaderStateInfo.shadowPassActive()) {
            return 0;
        }
        return original.call(font, text, x, y, color);
    }
}
