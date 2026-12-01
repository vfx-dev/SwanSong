package com.ventooth.swansong.forge1122;

import com.ventooth.swansong.resources.pack.DimensionInfo;
import com.ventooth.swansong.shader.HostRenderer;
import com.ventooth.swansong.shader.Report;
import com.ventooth.swansong.shader.mappings.BlockStateInfo;

import net.minecraft.block.Block;
import net.minecraft.block.properties.IProperty;
import net.minecraft.block.state.IBlockState;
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
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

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
    public List<BlockStateInfo> findBlockStates(String modId, String blockName) {
        var id = new ResourceLocation(modId, blockName);
        return Block.REGISTRY.containsKey(id) ? blockStates(Block.REGISTRY.getObject(id)) : List.of();
    }

    @Override
    public List<BlockStateInfo> findBlockStates(int blockId) {
        var block = Block.getBlockById(blockId);
        return Block.getIdFromBlock(block) == blockId ? blockStates(block) : List.of();
    }

    private static List<BlockStateInfo> blockStates(Block block) {
        var id = Block.getIdFromBlock(block);
        var states = new ArrayList<BlockStateInfo>();
        for (var meta = 0; meta < 16; meta++) {
            IBlockState state;
            try {
                state = block.getStateFromMeta(meta);
            } catch (RuntimeException e) {
                continue;
            }
            if (block.getMetaFromState(state) != meta) {
                continue;
            }
            var properties = new HashMap<String, String>();
            for (var entry : state.getProperties().entrySet()) {
                properties.put(entry.getKey().getName(), valueName(entry.getKey(), entry.getValue()));
            }
            states.add(new BlockStateInfo(id, meta, properties));
        }
        return states;
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static String valueName(IProperty property, Comparable value) {
        return property.getName(value);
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
