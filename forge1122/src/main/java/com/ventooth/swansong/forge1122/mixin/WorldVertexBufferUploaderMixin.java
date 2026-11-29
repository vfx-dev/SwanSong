package com.ventooth.swansong.forge1122.mixin;

import com.ventooth.swansong.forge1122.ForgeVertexFormats;
import com.ventooth.swansong.tessellator.BlockVertexAttribs;

import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.WorldVertexBufferUploader;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(WorldVertexBufferUploader.class)
public abstract class WorldVertexBufferUploaderMixin {
    @Inject(method = "draw", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/GlStateManager;glDrawArrays(III)V"))
    private void swansong$enableAttribs(BufferBuilder builder, CallbackInfo ci) {
        if (ForgeVertexFormats.SHADER_BLOCK.equals(builder.getVertexFormat())) {
            BlockVertexAttribs.enableClient(builder.getByteBuffer());
        }
    }

    @Inject(method = "draw", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/GlStateManager;glDrawArrays(III)V", shift = At.Shift.AFTER))
    private void swansong$disableAttribs(BufferBuilder builder, CallbackInfo ci) {
        if (ForgeVertexFormats.SHADER_BLOCK.equals(builder.getVertexFormat())) {
            BlockVertexAttribs.disable();
        }
    }
}
