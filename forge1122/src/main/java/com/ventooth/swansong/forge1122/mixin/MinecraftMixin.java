package com.ventooth.swansong.forge1122.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.ventooth.swansong.EnvInfo;
import com.ventooth.swansong.forge1122.SwanSongConfig;
import com.ventooth.swansong.forge1122.SwanSongForge;
import com.ventooth.swansong.gl.GLEnvProbe;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.EntityRenderer;
import net.minecraft.client.renderer.RenderGlobal;
import net.minecraftforge.fml.common.Loader;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
public abstract class MinecraftMixin {
    @Inject(method = "init", at = @At("RETURN"))
    private void swansong$init(CallbackInfo ci) {
        var version = Loader.instance()
                            .getIndexedModList()
                            .get("swansong")
                            .getVersion();
        EnvInfo.init(GLEnvProbe.probe("1.12.2", version));
        SwanSongForge.ENGINE.shaderPacks().init(SwanSongConfig.currentShaderPack);
        SwanSongForge.ENGINE.firstInit();
    }

    @WrapOperation(method = "runGameLoop", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/EntityRenderer;updateCameraAndRender(FJ)V"))
    private void swansong$frame(EntityRenderer instance, float partialTicks, long nanoTime, Operation<Void> original) {
        var engine = SwanSongForge.ENGINE;
        engine.beginRenderAllPre();
        if (engine.isInitializedImpl()) {
            engine.state()
                  .updateSubTick(partialTicks);
            engine.beginRenderAll();
        }
        try {
            original.call(instance, partialTicks, nanoTime);
        } catch (Throwable t) {
            if (engine.isInitializedImpl()) {
                engine.abortFrame();
            }
            throw t;
        }
        if (engine.isInitializedImpl()) {
            engine.endRenderAll();
        }
    }

    @Redirect(method = "refreshResources", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/RenderGlobal;loadRenderers()V"))
    private void swansong$reloadShaderPack(RenderGlobal renderGlobal) {
        SwanSongForge.ENGINE.scheduleShaderPackReload();
    }

    @Inject(method = "updateFramebufferSize", at = @At("RETURN"))
    private void swansong$resize(CallbackInfo ci) {
        if (SwanSongForge.ENGINE.isInitializedImpl()) {
            SwanSongForge.ENGINE.scheduleFramebufferResize();
        }
    }
}
