package com.ventooth.swansong.forge1122.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.ventooth.swansong.forge1122.Render;
import com.ventooth.swansong.forge1122.ForgeSkyBox;
import com.ventooth.swansong.forge1122.SwanSongForge;
import com.ventooth.swansong.shader.MCRenderStage;
import com.ventooth.swansong.shader.StateGraph.Node;
import com.ventooth.swansong.shader.StateGraph.Stack;

import net.minecraft.block.Block;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.RenderGlobal;
import net.minecraft.client.renderer.chunk.ChunkRenderDispatcher;
import net.minecraft.client.renderer.chunk.RenderChunk;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.tileentity.TileEntityRendererDispatcher;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityList;
import net.minecraft.tileentity.TileEntity;
import net.minecraftforge.client.MinecraftForgeClient;

import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Set;

@Mixin(RenderGlobal.class)
public abstract class RenderGlobalMixin {
    @Unique
    private static boolean swansong$active() {
        return SwanSongForge.ENGINE.isInitializedImpl();
    }

    @Unique
    private static void swansong$moveTo(Node pass0, Node pass1, Node shadow0, Node shadow1) {
        if (swansong$active()) {
            var graph = SwanSongForge.ENGINE.graph();
            var second = MinecraftForgeClient.getRenderPass() == 1;
            if (graph.isShadowPass()) {
                graph.moveTo(second ? shadow1 : shadow0);
            } else {
                graph.moveTo(second ? pass1 : pass0);
            }
        }
    }

    @Unique
    private static void swansong$renderStage(MCRenderStage stage) {
        if (swansong$active()) {
            SwanSongForge.ENGINE.state().updateRenderStage(stage);
        }
    }

    @WrapOperation(method = "renderSky(FI)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/GlStateManager;enableTexture2D()V"))
    private void swansong$skyTextured(Operation<Void> original) {
        if (swansong$active() &&
            SwanSongForge.ENGINE.graph().isSky()) {
            SwanSongForge.ENGINE.graph().moveTo(Node.RenderSkyTextured);
        }
        original.call();
    }

    @WrapOperation(method = "renderSky(FI)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/GlStateManager;disableTexture2D()V"))
    private void swansong$skyBasic(Operation<Void> original) {
        if (swansong$active() &&
            SwanSongForge.ENGINE.graph().isSky()) {
            SwanSongForge.ENGINE.graph().moveTo(Node.RenderSkyBasic);
        }
        original.call();
    }

    @Inject(method = "renderSky(FI)V", at = @At(value = "FIELD", target = "Lnet/minecraft/client/renderer/RenderGlobal;vboEnabled:Z", ordinal = 0, opcode = Opcodes.GETFIELD))
    private void swansong$preSkyList(CallbackInfo ci) {
        if (swansong$active()) {
            ForgeSkyBox.preSkyList();
        }
    }

    @Inject(method = "renderSky(FI)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/GlStateManager;rotate(FFFF)V", ordinal = 4))
    private void swansong$preCelestialRotate(CallbackInfo ci) {
        if (swansong$active()) {
            SwanSongForge.ENGINE.state().preCelestialRotate();
        }
    }

    @Inject(method = "renderSky(FI)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/GlStateManager;rotate(FFFF)V", ordinal = 4, shift = At.Shift.AFTER))
    private void swansong$postCelestialRotate(CallbackInfo ci) {
        if (swansong$active()) {
            SwanSongForge.ENGINE.state().postCelestialRotate();
        }
    }

    @Inject(method = "renderSky(FI)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/texture/TextureManager;bindTexture(Lnet/minecraft/util/ResourceLocation;)V", ordinal = 0))
    private void swansong$sun(CallbackInfo ci) {
        swansong$renderStage(MCRenderStage.SUN);
    }

    @Inject(method = "renderSky(FI)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/texture/TextureManager;bindTexture(Lnet/minecraft/util/ResourceLocation;)V", ordinal = 1))
    private void swansong$moon(CallbackInfo ci) {
        swansong$renderStage(MCRenderStage.MOON);
    }

    @Inject(method = "renderSky(FI)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/GlStateManager;color(FFFF)V", ordinal = 1))
    private void swansong$stars(CallbackInfo ci) {
        swansong$renderStage(MCRenderStage.STARS);
    }

    @Inject(method = "renderEntities", at = @At(value = "INVOKE_STRING", target = "Lnet/minecraft/profiler/Profiler;endStartSection(Ljava/lang/String;)V", args = "ldc=global"))
    private void swansong$weatherEntities(CallbackInfo ci) {
        swansong$moveTo(Node.RenderWeatherEntities0,
                        Node.RenderWeatherEntities1,
                        Node.ShadowEntities0,
                        Node.ShadowEntities1);
    }

    @Inject(method = "renderEntities", at = @At(value = "INVOKE_STRING", target = "Lnet/minecraft/profiler/Profiler;endStartSection(Ljava/lang/String;)V", args = "ldc=entities"))
    private void swansong$entities(CallbackInfo ci) {
        swansong$moveTo(Node.RenderEntities0, Node.RenderEntities1, Node.ShadowEntities0, Node.ShadowEntities1);
    }

    @Inject(method = "renderEntities", at = @At(value = "INVOKE_STRING", target = "Lnet/minecraft/profiler/Profiler;endStartSection(Ljava/lang/String;)V", args = "ldc=blockentities"))
    private void swansong$blockEntities(CallbackInfo ci) {
        swansong$moveTo(Node.RenderBlockEntities0,
                        Node.RenderBlockEntities1,
                        Node.ShadowBlockEntities0,
                        Node.ShadowBlockEntities1);
    }

    @WrapOperation(method = "renderEntities", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/entity/RenderManager;renderEntityStatic(Lnet/minecraft/entity/Entity;FZ)V"))
    private void swansong$entityId(RenderManager instance,
                                   Entity entity,
                                   float partialTicks,
                                   boolean hideDebugBox,
                                   Operation<Void> original) {
        if (swansong$active()) {
            SwanSongForge.ENGINE.state().nextEntity(EntityList.getID(entity.getClass()));
        }
        original.call(instance, entity, partialTicks, hideDebugBox);
    }

    @WrapOperation(method = "renderEntities", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/tileentity/TileEntityRendererDispatcher;render(Lnet/minecraft/tileentity/TileEntity;FI)V"))
    private void swansong$blockEntityId(TileEntityRendererDispatcher instance,
                                        TileEntity blockEntity,
                                        float partialTicks,
                                        int destroyStage,
                                        Operation<Void> original) {
        if (swansong$active()) {
            var engine = SwanSongForge.ENGINE;
            engine.state().nextBlockEntity(engine.remapBlockID(Block.getIdFromBlock(blockEntity.getBlockType()),
                                                               blockEntity.getBlockMetadata()));
        }
        original.call(instance, blockEntity, partialTicks, destroyStage);
    }

    @WrapMethod(method = "drawBoundingBox(DDDDDDFFFF)V")
    private static void swansong$outline(double minX, double minY, double minZ, double maxX, double maxY, double maxZ, float red, float green, float blue, float alpha, Operation<Void> original) {
        if (Render.isManaged()) {
            if (Render.isShadowPass()) {
                return;
            }
            Render.push(Stack.AABBOutline);
        }
        try {
            original.call(minX, minY, minZ, maxX, maxY, maxZ, red, green, blue, alpha);
        } finally {
            Render.pop(Stack.AABBOutline);
        }
    }

    @WrapMethod(method = "drawBoundingBox(Lnet/minecraft/client/renderer/BufferBuilder;DDDDDDFFFF)V")
    private static void swansong$smoothOutline(BufferBuilder buffer, double minX, double minY, double minZ, double maxX, double maxY, double maxZ, float red, float green, float blue, float alpha, Operation<Void> original) {
        if (!Render.isManaged()) {
            original.call(buffer, minX, minY, minZ, maxX, maxY, maxZ, red, green, blue, alpha);
            return;
        }
        double[] x = {minX, minX, maxX, maxX, minX, minX, minX, maxX, maxX, minX, minX, minX, minX, maxX, maxX, maxX, maxX, maxX};
        double[] y = {minY, minY, minY, minY, minY, minY, maxY, maxY, maxY, maxY, maxY, maxY, minY, maxY, minY, maxY, minY, minY};
        double[] z = {minZ, minZ, minZ, maxZ, maxZ, minZ, minZ, minZ, maxZ, maxZ, minZ, maxZ, maxZ, maxZ, maxZ, minZ, minZ, minZ};
        float[] a = {0.0F, alpha, alpha, alpha, alpha, alpha, alpha, alpha, alpha, alpha, alpha, 0.0F, alpha, 0.0F, alpha, 0.0F, alpha, 0.0F};
        buffer.pos(x[0], y[0], z[0]).color(red, green, blue, a[0]).endVertex();
        for (int i = 1; i < x.length; i++) {
            if (a[i - 1] != a[i]) {
                buffer.pos(x[i - 1], y[i - 1], z[i - 1]).color(red, green, blue, a[i]).endVertex();
            }
            buffer.pos(x[i], y[i], z[i]).color(red, green, blue, a[i]).endVertex();
        }
    }

    @Inject(method = "drawSelectionBox", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/RenderGlobal;drawSelectionBoundingBox(Lnet/minecraft/util/math/AxisAlignedBB;FFFF)V"))
    private void swansong$blockOutlineState(CallbackInfo ci) {
        if (swansong$active()) {
            Render.bindWhiteTexture();
            Render.fullBrightLightmap();
        }
    }

    @WrapOperation(method = "setupTerrain", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/chunk/ChunkRenderDispatcher;updateChunkNow(Lnet/minecraft/client/renderer/chunk/RenderChunk;)Z"))
    private boolean swansong$dequeueNearBuild(ChunkRenderDispatcher dispatcher,
                                              RenderChunk chunk,
                                              Operation<Boolean> original,
                                              @Local Set<RenderChunk> queued) {
        queued.remove(chunk);
        return original.call(dispatcher, chunk);
    }
}
