package com.ventooth.swansong.forge1122.mixin;

import com.ventooth.swansong.tessellator.BlockVertexAttribs;

import net.minecraft.client.renderer.VboRenderList;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(VboRenderList.class)
public abstract class VboRenderListMixin {
    @ModifyConstant(method = "setupArrayPointers", constant = @Constant(intValue = 28), require = 4)
    private int swansong$stride(int stride) {
        return BlockVertexAttribs.STRIDE;
    }

    @Inject(method = "setupArrayPointers", at = @At("TAIL"))
    private void swansong$attribs(CallbackInfo ci) {
        BlockVertexAttribs.enableVbo();
    }

    @Inject(method = "renderChunkLayer", at = @At("TAIL"))
    private void swansong$disableAttribs(CallbackInfo ci) {
        BlockVertexAttribs.disable();
    }
}
