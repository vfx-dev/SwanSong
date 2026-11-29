package com.ventooth.swansong.forge1122.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.ventooth.swansong.forge1122.ForgeVertexFormats;
import com.ventooth.swansong.forge1122.SwanSongForge;
import com.ventooth.swansong.shader.ShaderEntityData;

import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.renderer.BlockRendererDispatcher;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.chunk.RenderChunk;
import net.minecraft.client.renderer.vertex.VertexFormat;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(RenderChunk.class)
public abstract class RenderChunkMixin {
    @ModifyArg(method = "<init>", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/vertex/VertexBuffer;<init>(Lnet/minecraft/client/renderer/vertex/VertexFormat;)V"))
    private VertexFormat swansong$bufferFormat(VertexFormat format) {
        return ForgeVertexFormats.SHADER_BLOCK;
    }

    @ModifyArg(method = "preRenderBlocks", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/BufferBuilder;begin(ILnet/minecraft/client/renderer/vertex/VertexFormat;)V"))
    private VertexFormat swansong$builderFormat(VertexFormat format) {
        return ForgeVertexFormats.SHADER_BLOCK;
    }

    @WrapOperation(method = "rebuildChunk", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/BlockRendererDispatcher;renderBlock(Lnet/minecraft/block/state/IBlockState;Lnet/minecraft/util/math/BlockPos;Lnet/minecraft/world/IBlockAccess;Lnet/minecraft/client/renderer/BufferBuilder;)Z"))
    private boolean swansong$entityData(BlockRendererDispatcher dispatcher,
                                        IBlockState state,
                                        BlockPos pos,
                                        IBlockAccess world,
                                        BufferBuilder builder,
                                        Operation<Boolean> original) {
        var block = state.getBlock();
        var meta = block.getMetaFromState(state);
        var data = ShaderEntityData.get();
        data.pushEntityBlock(SwanSongForge.ENGINE.remapBlockID(Block.getIdFromBlock(block), meta),
                             state.getRenderType()
                                  .ordinal(),
                             meta);
        try {
            return original.call(dispatcher, state, pos, world, builder);
        } finally {
            data.popEntity();
        }
    }
}
