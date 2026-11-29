package com.ventooth.swansong.forge1122.mixin;

import com.ventooth.swansong.forge1122.Render;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.tileentity.TileEntityEndPortalRenderer;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.tileentity.TileEntityEndGateway;
import net.minecraft.tileentity.TileEntityEndPortal;
import net.minecraft.util.ResourceLocation;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(TileEntityEndPortalRenderer.class)
public abstract class TileEntityEndPortalRendererMixin {
    @Shadow
    @Final
    private static ResourceLocation END_PORTAL_TEXTURE;

    @Inject(method = "render(Lnet/minecraft/tileentity/TileEntityEndPortal;DDDFIF)V", at = @At("HEAD"), cancellable = true)
    private void swansong$packPortal(TileEntityEndPortal portal,
                                     double x,
                                     double y,
                                     double z,
                                     float partialTicks,
                                     int destroyStage,
                                     float alpha,
                                     CallbackInfo ci) {
        if (!Render.isManaged() || portal instanceof TileEntityEndGateway) {
            return;
        }
        ci.cancel();
        if (Render.isShadowPass()) {
            return;
        }
        GlStateManager.disableLighting();
        Minecraft.getMinecraft()
                 .getTextureManager()
                 .bindTexture(END_PORTAL_TEXTURE);
        var tessellator = Tessellator.getInstance();
        var buffer = tessellator.getBuffer();
        buffer.begin(7, DefaultVertexFormats.BLOCK);
        float time = (Minecraft.getSystemTime() % 700000L) / 700000F;
        buffer.pos(x, y + 0.75, z)
              .color(0.075F, 0.15F, 0.2F, 1F)
              .tex(time, time)
              .lightmap(240, 240)
              .endVertex();
        buffer.pos(x, y + 0.75, z + 1)
              .color(0.075F, 0.15F, 0.2F, 1F)
              .tex(time, time + 0.2F)
              .lightmap(240, 240)
              .endVertex();
        buffer.pos(x + 1, y + 0.75, z + 1)
              .color(0.075F, 0.15F, 0.2F, 1F)
              .tex(time + 0.2F, time + 0.2F)
              .lightmap(240, 240)
              .endVertex();
        buffer.pos(x + 1, y + 0.75, z)
              .color(0.075F, 0.15F, 0.2F, 1F)
              .tex(time + 0.2F, time)
              .lightmap(240, 240)
              .endVertex();
        tessellator.draw();
        GlStateManager.enableLighting();
    }
}
