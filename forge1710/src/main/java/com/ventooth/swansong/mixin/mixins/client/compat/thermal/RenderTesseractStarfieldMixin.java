/*
 * Swansong
 *
 * Copyright 2025 Ven, FalsePattern
 *
 * This software is licensed under the Open Software License version
 * 3.0. The full text of this license can be found in https://opensource.org/licenses/OSL-3.0
 * or in the LICENSES directory which is distributed along with the software.
 */

package com.ventooth.swansong.mixin.mixins.client.compat.thermal;

import cofh.thermalexpansion.block.ender.TileTesseract;
import cofh.thermalexpansion.render.RenderTesseractStarfield;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.ventooth.swansong.platform.ArchaicShaderEngine;
import com.ventooth.swansong.platform.McPrograms;
import com.ventooth.swansong.platform.McShaderIds;
import lombok.val;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;

import net.minecraft.tileentity.TileEntity;

@Mixin(RenderTesseractStarfield.class)
public abstract class RenderTesseractStarfieldMixin {
    @Shadow(remap = false)
    public abstract void renderTileEntityAt(TileTesseract tileTesseract, double v, double v1, double v2, float v3);

    @WrapMethod(method = "renderTileEntityAt(Lcofh/thermalexpansion/block/ender/TileTesseract;DDDF)V",
                remap = false,
                require = 1)
    private void wrapStarfieldRenderer(TileTesseract tile,
                                       double x,
                                       double y,
                                       double z,
                                       float partialTicks,
                                       Operation<Void> original) {
        val engine = ArchaicShaderEngine.getNullable();
        if (engine == null || !engine.graph().isManaged() || !engine.hasProgram(McPrograms.PORTAL)) {
            original.call(tile, x, y, z, partialTicks);
            return;
        }
        engine.graph().push(McPrograms.Portal);
        engine.state().nextBlockEntity(McShaderIds.endPortalBlockId());
        engine.state().updatePortalEye(true, true, true, true);
        original.call(tile, x, y, z, partialTicks);
        engine.state().nextBlockEntity(McShaderIds.blockEntityId(tile));
        engine.graph().pop(McPrograms.Portal);
    }

    /**
     * @author FalsePattern
     * @reason Shader Compat
     */
    @Overwrite
    public void renderTileEntityAt(TileEntity par1, double x, double y, double z, float partialTicks) {
        if (((TileTesseract) par1).isActive) {
            renderTileEntityAt((TileTesseract) par1, x, y, z, partialTicks);
        }
    }
}
