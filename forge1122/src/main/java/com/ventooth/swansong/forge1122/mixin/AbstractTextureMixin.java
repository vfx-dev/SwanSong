package com.ventooth.swansong.forge1122.mixin;

import com.ventooth.swansong.forge1122.PBRHolder;
import com.ventooth.swansong.sufrace.PBRTextureState;

import net.minecraft.client.renderer.texture.AbstractTexture;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractTexture.class)
public abstract class AbstractTextureMixin implements PBRHolder {
    @Unique
    private PBRTextureState swansong$pbr;

    @Inject(method = "<init>", at = @At("RETURN"))
    private void swansong$initPbr(CallbackInfo ci) {
        swansong$pbr = new PBRTextureState();
    }

    @Inject(method = "deleteGlTexture", at = @At("HEAD"))
    private void swansong$deletePbr(CallbackInfo ci) {
        swansong$pbr.reset("On Delete");
    }

    @Override
    public PBRTextureState swansong$pbr() {
        return swansong$pbr;
    }
}
