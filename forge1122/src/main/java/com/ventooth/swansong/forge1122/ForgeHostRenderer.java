package com.ventooth.swansong.forge1122;

import com.ventooth.swansong.resources.pack.DimensionInfo;
import com.ventooth.swansong.shader.HostRenderer;
import com.ventooth.swansong.shader.Report;

import net.minecraft.block.Block;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.EntityRenderer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.util.text.TextFormatting;

import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.io.InputStream;
import java.time.LocalTime;

public final class ForgeHostRenderer implements HostRenderer {
    private static final String CHAT_PREFIX = "[" +
                                              TextFormatting.BLUE + "Swan" +
                                              TextFormatting.AQUA + "Song" +
                                              TextFormatting.RESET +
                                              "] ";

    private final ForgeShaderPackManager shaderPacks = new ForgeShaderPackManager(Minecraft.getMinecraft().gameDir.toPath());

    @Override
    public InputStream openResource(String location) throws IOException {
        return Minecraft.getMinecraft()
                        .getResourceManager()
                        .getResource(new ResourceLocation(location))
                        .getInputStream();
    }

    @Override
    public ForgeShaderPackManager shaderPacks() {
        return shaderPacks;
    }

    @Override
    public boolean isHandVisible() {
        var mc = Minecraft.getMinecraft();
        var camera = mc.getRenderViewEntity();
        if (camera == null) {
            return false;
        }
        var sleeping = camera instanceof EntityLivingBase living && living.isPlayerSleeping();
        return !mc.gameSettings.hideGUI && mc.gameSettings.thirdPersonView == 0 && !sleeping;
    }

    @Override
    public double fieldOfView(float partialTick) {
        return Minecraft.getMinecraft().entityRenderer.getFOVModifier(partialTick, false);
    }

    @Override
    public double farPlaneDistance() {
        return Minecraft.getMinecraft().entityRenderer.farPlaneDistance;
    }

    @Override
    public void applyCameraEffects(float partialTick) {
        var mc = Minecraft.getMinecraft();
        mc.entityRenderer.hurtCameraEffect(partialTick);
        if (mc.gameSettings.viewBobbing) {
            mc.entityRenderer.applyBobbing(partialTick);
        }
    }

    @Override
    public void renderFirstPersonItem(float partialTick) {
        var mc = Minecraft.getMinecraft();
        mc.entityRenderer.enableLightmap();
        mc.getItemRenderer()
          .renderItemInFirstPerson(partialTick);
        mc.entityRenderer.disableLightmap();
    }

    @Override
    public double anaglyphOffset() {
        return Minecraft.getMinecraft().gameSettings.anaglyph ? 1 : 0;
    }

    @Override
    public int anaglyphField() {
        return EntityRenderer.anaglyphField;
    }

    @Override
    public void bindMainFramebuffer(boolean setViewport) {
        Minecraft.getMinecraft()
                 .getFramebuffer()
                 .bindFramebuffer(setViewport);
    }

    @Override
    public void resetLightmapCoords() {
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240F, 240F);
    }

    @Override
    public void reloadChunkRenderers() {
        Minecraft.getMinecraft().renderGlobal.loadRenderers();
    }

    @Override
    public @Nullable DimensionInfo currentDimension() {
        var world = Minecraft.getMinecraft().world;
        if (world == null) {
            return null;
        }
        var provider = world.provider;
        return new DimensionInfo(provider.getDimension(),
                                 provider.getDimensionType()
                                         .getName(),
                                 provider.getClass());
    }

    @Override
    public int mainFramebufferId() {
        return Minecraft.getMinecraft()
                        .getFramebuffer().framebufferObject;
    }

    @Override
    public int mainFramebufferTexture() {
        return Minecraft.getMinecraft()
                        .getFramebuffer().framebufferTexture;
    }

    @Override
    public int mainFramebufferWidth() {
        return Minecraft.getMinecraft()
                        .getFramebuffer().framebufferWidth;
    }

    @Override
    public int mainFramebufferHeight() {
        return Minecraft.getMinecraft()
                        .getFramebuffer().framebufferHeight;
    }

    @Override
    public void onEngineInit() {
    }

    @Override
    public void onEngineDeinit() {
    }

    @Override
    public double handDepth() {
        return 0.125 * SwanSongConfig.handDepth;
    }

    @Override
    public double renderQuality() {
        return SwanSongConfig.renderQuality;
    }

    @Override
    public double shadowQuality() {
        return SwanSongConfig.shadowQuality;
    }

    @Override
    public boolean allowDepthOfField() {
        return SwanSongConfig.allowDepthOfField;
    }

    @Override
    public @Nullable Integer findBlockId(String modId, String blockName) {
        var id = new ResourceLocation(modId, blockName);
        return Block.REGISTRY.containsKey(id) ? Block.getIdFromBlock(Block.REGISTRY.getObject(id)) : null;
    }

    @Override
    public void onLifecycle(Lifecycle stage) {
    }

    @Override
    public void reportToChat(Report report) {
        if (report.erroredShaders.isEmpty()) {
            return;
        }
        chat("-----------------");
        chat(TextFormatting.YELLOW +
             LocalTime.now()
                      .toString());
        chat(TextFormatting.RED + "Failed to load shaders:");
        for (var shader : report.erroredShaders) {
            chat("  " + TextFormatting.RED + shader);
        }
        chat(TextFormatting.YELLOW + "Check the log for more details");
        chat("-----------------");
    }

    private static void chat(String message) {
        var player = Minecraft.getMinecraft().player;
        if (player != null) {
            player.sendMessage(new TextComponentString(CHAT_PREFIX + message));
        }
    }

    @Override
    public void invalidateTextureBindings() {
        for (var texture : GlStateManager.textureState) {
            texture.textureName = -1;
        }
        GlStateManager.activeTextureUnit = 0;
    }
}
