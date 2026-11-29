package com.ventooth.swansong.forge1122.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.ventooth.swansong.forge1122.Render;
import com.ventooth.swansong.shader.StateGraph.Stack;

import net.minecraft.client.renderer.tileentity.TileEntityBeaconRenderer;
import net.minecraft.tileentity.TileEntityBeacon;

import org.spongepowered.asm.mixin.Mixin;

@Mixin(TileEntityBeaconRenderer.class)
public abstract class TileEntityBeaconRendererMixin {
    @WrapMethod(method = "render(Lnet/minecraft/tileentity/TileEntityBeacon;DDDFIF)V")
    private void swansong$beacon(TileEntityBeacon te, double x, double y, double z, float partialTicks, int destroyStage, float alpha, Operation<Void> original) {
        Render.push(Stack.Beacon);
        try {
            original.call(te, x, y, z, partialTicks, destroyStage, alpha);
        } finally {
            Render.pop(Stack.Beacon);
        }
    }
}
