/*
 * Swansong
 *
 * Copyright 2025 Ven, FalsePattern
 *
 * This software is licensed under the Open Software License version
 * 3.0. The full text of this license can be found in https://opensource.org/licenses/OSL-3.0
 * or in the LICENSES directory which is distributed along with the software.
 */
package com.ventooth.swansong.mixin.mixins.client.texture;

import com.ventooth.swansong.mixin.interfaces.PBRTextureHolder;
import com.ventooth.swansong.sufrace.PBRTextureState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.client.renderer.texture.AbstractTexture;

@Mixin(AbstractTexture.class)
public abstract class AbstractTextureMixin implements PBRTextureHolder {
    @Unique
    private PBRTextureState swan$pbr;

    @Inject(method = "<init>",
            at = @At("RETURN"),
            require = 1)
    private void pbr_PostInit(CallbackInfo ci) {
        swan$pbr = new PBRTextureState();
    }

    /**
     * @implNote Reset happens before the main texture is deleted
     */
    @Inject(method = "deleteGlTexture",
            at = @At("HEAD"),
            require = 1)
    private void pbr_TexDeinit(CallbackInfo ci) {
        swan$pbr.reset("On Delete");
    }

    @Override
    public PBRTextureState swan$pbr() {
        return swan$pbr;
    }
}
