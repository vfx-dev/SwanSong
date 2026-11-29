package com.ventooth.swansong.forge1122;

import com.ventooth.swansong.shader.DrawBuffers;
import com.ventooth.swansong.shader.ShadowFrustum;
import com.ventooth.swansong.shader.ShadowPassRenderer;
import com.ventooth.swansong.shader.ShadowProperties;
import com.ventooth.swansong.shader.StateGraph.Node;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ActiveRenderInfo;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.culling.ICamera;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.util.BlockRenderLayer;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraftforge.client.ForgeHooksClient;

public final class ForgeShadowPassRenderer implements ShadowPassRenderer {
    private final ShadowFrustum frustum = new ShadowFrustum();
    private final ICamera camera = new ICamera() {
        @Override
        public boolean isBoundingBoxInFrustum(AxisAlignedBB box) {
            return frustum.testAab((float) box.minX,
                                   (float) box.minY,
                                   (float) box.minZ,
                                   (float) box.maxX,
                                   (float) box.maxY,
                                   (float) box.maxZ);
        }

        @Override
        public void setPosition(double x, double y, double z) {
        }
    };
    private int frame = Integer.MIN_VALUE;

    @Override
    public void renderShadowPass(ShadowProperties shadow, DrawBuffers buffers) {
        var engine = SwanSongForge.ENGINE;
        var mc = Minecraft.getMinecraft();
        var renderGlobal = mc.renderGlobal;
        var viewEntity = mc.getRenderViewEntity();
        var partialTick = engine.state()
                                .getSubTick();
        OpenGlHelper.glBindFramebuffer(OpenGlHelper.GL_FRAMEBUFFER, 0);
        engine.graph()
              .moveTo(Node.ShadowBegin);
        var perspective = mc.gameSettings.thirdPersonView;
        mc.gameSettings.thirdPersonView = 1;
        GlStateManager.matrixMode(5889);
        GlStateManager.pushMatrix();
        GlStateManager.matrixMode(5888);
        GlStateManager.pushMatrix();
        mc.entityRenderer.setupCameraTransform(partialTick, 2);
        engine.state()
              .setCameraShadow(shadow.resolution, shadow.distance, shadow.fov, shadow.intervalSize);
        ActiveRenderInfo.updateRenderInfo(mc.player, false);
        buffers.shadow.bindDraw();
        GlStateManager.clearColor(1F, 1F, 1F, 1F);
        GlStateManager.clear(16640);
        frustum.shadowModelViewMatrix.set(engine.state()
                                                .shadowModelView());
        frustum.begin();
        for (var info : renderGlobal.renderInfos) {
            var bounds = info.renderChunk.boundingBox;
            frustum.addShadowReceiver((float) bounds.minX,
                                      (float) bounds.minY,
                                      (float) bounds.minZ,
                                      (float) bounds.maxX,
                                      (float) bounds.maxY,
                                      (float) bounds.maxZ);
        }
        frustum.end();
        GlStateManager.shadeModel(7425);
        GlStateManager.enableDepth();
        GlStateManager.depthFunc(515);
        GlStateManager.depthMask(true);
        GlStateManager.colorMask(true, true, true, true);
        GlStateManager.disableCull();
        mc.getTextureManager()
          .bindTexture(TextureMap.LOCATION_BLOCKS_TEXTURE);
        GlStateManager.matrixMode(5888);
        GlStateManager.pushMatrix();
        GlStateManager.enableAlpha();
        renderGlobal.displayListEntitiesDirty = true;
        var renderChunksMany = mc.renderChunksMany;
        mc.renderChunksMany = false;
        renderGlobal.setupTerrain(viewEntity, partialTick, camera, frame++, true);
        mc.renderChunksMany = renderChunksMany;
        engine.graph()
              .moveTo(Node.ShadowChunk0);
        renderGlobal.renderBlockLayer(BlockRenderLayer.SOLID, partialTick, 2, viewEntity);
        renderGlobal.renderBlockLayer(BlockRenderLayer.CUTOUT_MIPPED, partialTick, 2, viewEntity);
        renderGlobal.renderBlockLayer(BlockRenderLayer.CUTOUT, partialTick, 2, viewEntity);
        GlStateManager.shadeModel(7424);
        GlStateManager.alphaFunc(516, 0.1F);
        GlStateManager.matrixMode(5888);
        GlStateManager.popMatrix();
        GlStateManager.pushMatrix();
        RenderHelper.enableStandardItemLighting();
        ForgeHooksClient.setRenderPass(0);
        renderGlobal.renderEntities(viewEntity, camera, partialTick);
        ForgeHooksClient.setRenderPass(-1);
        RenderHelper.disableStandardItemLighting();
        GlStateManager.matrixMode(5888);
        GlStateManager.popMatrix();
        engine.unlockShader();
        engine.blitDepth(buffers.shadowDepthTex0, buffers.shadowDepthTex1);
        buffers.shadow.bind();
        engine.lockShader();
        GlStateManager.depthMask(true);
        GlStateManager.disableBlend();
        GlStateManager.enableCull();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        GlStateManager.alphaFunc(516, 0.1F);
        mc.getTextureManager()
          .bindTexture(TextureMap.LOCATION_BLOCKS_TEXTURE);
        GlStateManager.shadeModel(7425);
        engine.graph()
              .moveTo(Node.ShadowChunk1);
        renderGlobal.renderBlockLayer(BlockRenderLayer.TRANSLUCENT, partialTick, 2, viewEntity);
        GlStateManager.shadeModel(7424);
        GlStateManager.depthMask(true);
        GlStateManager.enableCull();
        GlStateManager.disableBlend();
        engine.graph()
              .moveTo(Node.ShadowLast);
        mc.gameSettings.thirdPersonView = perspective;
        if (shadow.depthMipmapEnabled(0)) {
            engine.genMipmap(buffers.shadowDepthTex0);
        }
        if (shadow.depthMipmapEnabled(1)) {
            engine.genMipmap(buffers.shadowDepthTex1);
        }
        if (shadow.colorMipmapEnabled(0)) {
            engine.genMipmap(buffers.shadowColorTex0);
        }
        if (shadow.colorMipmapEnabled(1)) {
            engine.genMipmap(buffers.shadowColorTex1);
        }
        GlStateManager.matrixMode(5888);
        GlStateManager.popMatrix();
        GlStateManager.matrixMode(5889);
        GlStateManager.popMatrix();
        GlStateManager.matrixMode(5888);
        OpenGlHelper.glBindFramebuffer(OpenGlHelper.GL_FRAMEBUFFER, 0);
        renderGlobal.displayListEntitiesDirty = true;
        mc.getTextureManager()
          .bindTexture(TextureMap.LOCATION_BLOCKS_TEXTURE);
    }
}
