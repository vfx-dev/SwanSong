package com.ventooth.swansong.forge1122.mixin;

import com.llamalad7.mixinextras.injector.WrapWithCondition;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.ventooth.swansong.forge1122.SwanSongForge;
import com.ventooth.swansong.shader.StateGraph.Node;

import net.minecraft.client.renderer.EntityRenderer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.ItemRenderer;
import net.minecraft.client.renderer.RenderGlobal;

import org.lwjgl.opengl.GL11;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Slice;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.nio.FloatBuffer;

@Mixin(EntityRenderer.class)
public abstract class EntityRendererMixin {
    @Unique
    private static boolean swansong$active() {
        return SwanSongForge.ENGINE.isInitializedImpl();
    }

    @Unique
    private static void swansong$moveTo(Node node) {
        if (swansong$active()) {
            SwanSongForge.ENGINE.graph().moveTo(node);
        }
    }

    @WrapMethod(method = "renderWorld")
    private void swansong$renderWorld(float partialTicks, long finishTimeNano, Operation<Void> original) {
        if (swansong$active()) {
            SwanSongForge.ENGINE.beginRenderWorld();
        }
        original.call(partialTicks, finishTimeNano);
        if (swansong$active() &&
            SwanSongForge.ENGINE.graph()
                                .isManaged()) {
            SwanSongForge.ENGINE.graph()
                                .moveTo(Node.Unmanaged);
        }
    }

    @Inject(method = "renderWorldPass", at = @At(value = "INVOKE_STRING", target = "Lnet/minecraft/profiler/Profiler;endStartSection(Ljava/lang/String;)V", args = "ldc=clear"))
    private void swansong$renderBegin(CallbackInfo ci) {
        swansong$moveTo(Node.RenderBegin);
    }

    @WrapOperation(method = "renderWorldPass", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/GlStateManager;viewport(IIII)V"))
    private void swansong$scaleViewport(int x, int y, int width, int height, Operation<Void> original) {
        if (swansong$active()) {
            var size = SwanSongForge.ENGINE.state()
                                           .viewSize();
            width = size.x();
            height = size.y();
        }
        original.call(x, y, width, height);
    }

    @Inject(method = "renderWorldPass", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/EntityRenderer;setupCameraTransform(FI)V", shift = At.Shift.AFTER))
    private void swansong$updateCamera(CallbackInfo ci) {
        if (swansong$active()) {
            SwanSongForge.ENGINE.state()
                                .updateCamera(true);
        }
    }

    @Inject(method = "renderWorldPass", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/RenderGlobal;renderSky(FI)V"))
    private void swansong$renderSky(CallbackInfo ci) {
        swansong$moveTo(Node.RenderSkyBasic);
    }

    @Inject(method = "renderCloudsCheck", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/RenderGlobal;renderClouds(FIDDD)V"))
    private void swansong$renderClouds(CallbackInfo ci) {
        swansong$moveTo(Node.RenderClouds);
    }

    @Inject(method = "renderWorldPass", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/RenderGlobal;renderBlockLayer(Lnet/minecraft/util/BlockRenderLayer;DILnet/minecraft/entity/Entity;)I", ordinal = 0))
    private void swansong$renderChunk0(CallbackInfo ci) {
        swansong$moveTo(Node.RenderChunk0);
    }

    @Inject(method = "renderWorldPass", at = @At(value = "FIELD", target = "Lnet/minecraft/client/Minecraft;objectMouseOver:Lnet/minecraft/util/math/RayTraceResult;", ordinal = 0))
    private void swansong$renderSelectionBox(CallbackInfo ci) {
        swansong$moveTo(Node.RenderSelectionBox);
    }

    @Inject(method = "renderWorldPass", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/RenderGlobal;drawBlockDamageTexture(Lnet/minecraft/client/renderer/Tessellator;Lnet/minecraft/client/renderer/BufferBuilder;Lnet/minecraft/entity/Entity;F)V"))
    private void swansong$renderBlockDamage(CallbackInfo ci) {
        swansong$moveTo(Node.RenderBlockDamage);
    }

    @Inject(method = "renderWorldPass", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/particle/ParticleManager;renderLitParticles(Lnet/minecraft/entity/Entity;F)V"))
    private void swansong$renderParticlesLit(CallbackInfo ci) {
        swansong$moveTo(Node.RenderParticlesLit);
    }

    @Inject(method = "renderWorldPass", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/particle/ParticleManager;renderParticles(Lnet/minecraft/entity/Entity;F)V"))
    private void swansong$renderParticles(CallbackInfo ci) {
        swansong$moveTo(Node.RenderParticles);
    }

    @Inject(method = "renderWorldPass", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/EntityRenderer;renderRainSnow(F)V"))
    private void swansong$renderWeather(CallbackInfo ci) {
        if (swansong$active()) {
            GlStateManager.enableDepth();
            GlStateManager.enableBlend();
            GlStateManager.blendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
            GlStateManager.enableAlpha();
            SwanSongForge.ENGINE.graph()
                                .moveTo(Node.RenderWeather);
        }
    }

    @Inject(method = "renderWorldPass", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/GlStateManager;depthMask(Z)V", ordinal = 1, shift = At.Shift.AFTER))
    private void swansong$renderHand(CallbackInfo ci) {
        swansong$moveTo(Node.RenderHand0);
    }

    @Inject(method = "renderWorldPass",
            slice = @Slice(
                    from = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/EntityRenderer;renderRainSnow(F)V")
            ),
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/texture/TextureManager;bindTexture(Lnet/minecraft/util/ResourceLocation;)V", ordinal = 0)
    )
    private void swansong$deferredPipeline(CallbackInfo ci) {
        if (swansong$active()) {
            SwanSongForge.ENGINE.runDeferredPipeline();
        }
    }

    @Inject(method = "renderWorldPass", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/RenderGlobal;renderBlockLayer(Lnet/minecraft/util/BlockRenderLayer;DILnet/minecraft/entity/Entity;)I", ordinal = 3))
    private void swansong$renderChunk1(CallbackInfo ci) {
        if (swansong$active()) {
            GlStateManager.depthMask(true);
            SwanSongForge.ENGINE.graph()
                                .moveTo(Node.RenderChunk1);
        }
    }

    @WrapOperation(method = "renderWorldPass", at = @At(value = "INVOKE", target = "Lnet/minecraftforge/client/ForgeHooksClient;dispatchRenderLast(Lnet/minecraft/client/renderer/RenderGlobal;F)V", remap = false))
    private void swansong$renderLast(RenderGlobal renderGlobal, float partialTicks, Operation<Void> original) {
        if (swansong$active()) {
            var engine = SwanSongForge.ENGINE;
            engine.graph()
                  .moveTo(Node.RenderLast);
            engine.finishRenderFinal();
            engine.graph()
                  .moveTo(Node.Unmanaged);
        }
        original.call(renderGlobal, partialTicks);
    }

    @WrapWithCondition(method = "renderHand", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/ItemRenderer;renderItemInFirstPerson(F)V"))
    private boolean swansong$skipVanillaHand(ItemRenderer instance, float partialTicks) {
        return !swansong$active();
    }

    @WrapWithCondition(method = "setupFog", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/GlStateManager;setFog(Lnet/minecraft/client/renderer/GlStateManager$FogMode;)V"))
    private boolean swansong$updateFogMode(GlStateManager.FogMode mode) {
        if (swansong$active()) {
            SwanSongForge.ENGINE.state()
                                .updateFogMode(mode.capabilityId);
        }
        return true;
    }

    @Inject(method = "setFogColorBuffer", at = @At("HEAD"))
    private void swansong$updateFogColor(float r, float g, float b, float a, CallbackInfoReturnable<FloatBuffer> cir) {
        if (swansong$active()) {
            SwanSongForge.ENGINE.state()
                                .updateFogColor(r, g, b);
        }
    }
}
