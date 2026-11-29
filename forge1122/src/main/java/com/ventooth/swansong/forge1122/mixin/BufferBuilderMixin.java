package com.ventooth.swansong.forge1122.mixin;

import com.ventooth.swansong.forge1122.ForgeVertexFormats;
import com.ventooth.swansong.tessellator.BlockVertexAttribs;

import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.vertex.VertexFormat;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.nio.Buffer;
import java.nio.IntBuffer;

@Mixin(BufferBuilder.class)
public abstract class BufferBuilderMixin {
    @Shadow
    private IntBuffer rawIntBuffer;

    @Shadow
    private int vertexCount;

    @Shadow
    private int drawMode;

    @Shadow
    private VertexFormat vertexFormat;

    @Shadow
    protected abstract void growBuffer(int increaseAmount);

    @Shadow
    protected abstract int getBufferSize();

    @Inject(method = "addVertexData", at = @At("HEAD"), cancellable = true)
    private void swansong$restride(int[] vertexData, CallbackInfo ci) {
        if (vertexFormat != ForgeVertexFormats.SHADER_BLOCK) {
            return;
        }
        ci.cancel();
        var stride = vertexData.length / 4;
        growBuffer(BlockVertexAttribs.STRIDE * 4);
        ((Buffer) rawIntBuffer).position(getBufferSize());
        for (int i = 0; i < 4; i++) {
            rawIntBuffer.put(vertexData, i * stride, 7);
            ((Buffer) rawIntBuffer).position(rawIntBuffer.position() + BlockVertexAttribs.INT_STRIDE - 7);
            BlockVertexAttribs.endVertex(rawIntBuffer, ++vertexCount, true);
        }
    }

    @Inject(method = "endVertex", at = @At("TAIL"))
    private void swansong$endVertex(CallbackInfo ci) {
        if (vertexFormat == ForgeVertexFormats.SHADER_BLOCK) {
            BlockVertexAttribs.endVertex(rawIntBuffer, vertexCount, drawMode == 7);
        }
    }
}
