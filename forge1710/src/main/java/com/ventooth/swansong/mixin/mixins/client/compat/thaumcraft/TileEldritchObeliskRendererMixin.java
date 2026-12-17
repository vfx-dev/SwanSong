/*
 * Swansong
 *
 * Copyright 2025 Ven, FalsePattern
 *
 * This software is licensed under the Open Software License version
 * 3.0. The full text of this license can be found in https://opensource.org/licenses/OSL-3.0
 * or in the LICENSES directory which is distributed along with the software.
 */

package com.ventooth.swansong.mixin.mixins.client.compat.thaumcraft;

import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalBooleanRef;
import com.ventooth.swansong.api.ShaderStateInfo;
import com.ventooth.swansong.platform.ArchaicShaderEngine;
import com.ventooth.swansong.platform.McPrograms;
import com.ventooth.swansong.platform.McShaderIds;
import lombok.val;
import org.lwjgl.opengl.GL11;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import thaumcraft.client.renderers.tile.TileEldritchObeliskRenderer;

import net.minecraft.tileentity.TileEntity;

@Mixin(TileEldritchObeliskRenderer.class)
public abstract class TileEldritchObeliskRendererMixin {
    @Shadow(remap = false)
    private boolean inrange;

    @Inject(method = "renderTileEntityAt",
            at = @At(value = "INVOKE",
                     target = "Lorg/lwjgl/opengl/GL11;glPushMatrix()V",
                     ordinal = 0,
                     remap = false),
            require = 1)
    private void prePortals(TileEntity te,
                            double x,
                            double y,
                            double z,
                            float f,
                            CallbackInfo ci,
                            @Share("lighting_off") LocalBooleanRef lightingOff,
                            @Share("portal_pass") LocalBooleanRef portalPass) {
        lightingOff.set(false);
        portalPass.set(false);
        if (!inrange) {
            return;
        }

        val engine = ArchaicShaderEngine.get();
        if (engine.graph().isManaged()) {
            if (ShaderStateInfo.shadowPassActive()) {
                inrange = false;
                return;
            }

            GL11.glDisable(GL11.GL_LIGHTING);
            lightingOff.set(true);
            if (engine.hasProgram(McPrograms.PORTAL)) {
                engine.graph().push(McPrograms.Portal);
                engine.state().nextBlockEntity(McShaderIds.endPortalBlockId());
                engine.state().updatePortalEye(false, false, false, true);
                portalPass.set(true);
            } else {
                inrange = false;
            }
        }
    }

    @Inject(method = "renderTileEntityAt",
            at = @At(value = "INVOKE",
                     target = "Lorg/lwjgl/opengl/GL11;glPopMatrix()V",
                     ordinal = 0,
                     remap = false),
            require = 1)
    private void postPortals(TileEntity te,
                             double x,
                             double y,
                             double z,
                             float f,
                             CallbackInfo ci,
                             @Share("lighting_off") LocalBooleanRef lightingOff,
                             @Share("portal_pass") LocalBooleanRef portalPass) {
        if (lightingOff.get()) {
            GL11.glEnable(GL11.GL_LIGHTING);
        }
        if (portalPass.get()) {
            val engine = ArchaicShaderEngine.get();
            engine.state().nextBlockEntity(McShaderIds.blockEntityId(te));
            engine.graph().pop(McPrograms.Portal);
        }
    }
}
