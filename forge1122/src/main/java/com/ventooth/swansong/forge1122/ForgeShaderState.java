package com.ventooth.swansong.forge1122;

import com.google.common.collect.Iterables;
import com.ventooth.swansong.shader.ShaderState;
import com.ventooth.swansong.shader.WorldSample;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.init.MobEffects;
import net.minecraft.item.Item;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.biome.Biome;

import java.util.HashMap;
import java.util.Map;

public final class ForgeShaderState extends ShaderState {
    @Override
    public double cameraX() {
        var e = Minecraft.getMinecraft().getRenderViewEntity();
        return e == null ? 0 : e.lastTickPosX + (e.posX - e.lastTickPosX) * getSubTick();
    }

    @Override
    public double cameraY() {
        var e = Minecraft.getMinecraft().getRenderViewEntity();
        return e == null ? 0 : e.lastTickPosY + (e.posY - e.lastTickPosY) * getSubTick();
    }

    @Override
    public double cameraZ() {
        var e = Minecraft.getMinecraft().getRenderViewEntity();
        return e == null ? 0 : e.lastTickPosZ + (e.posZ - e.lastTickPosZ) * getSubTick();
    }

    @Override
    public double celestialAngle() {
        var world = Minecraft.getMinecraft().world;
        return world == null ? 0 : world.getCelestialAngle(getSubTick());
    }

    @Override
    public double farPlane() {
        return Minecraft.getMinecraft().gameSettings.renderDistanceChunks * 16;
    }

    @Override
    public boolean isGuiHidden() {
        return Minecraft.getMinecraft().gameSettings.hideGUI;
    }

    @Override
    public double screenBrightness() {
        return Minecraft.getMinecraft().gameSettings.gammaSetting;
    }

    @Override
    public int displayWidth() {
        return Minecraft.getMinecraft().displayWidth;
    }

    @Override
    public int displayHeight() {
        return Minecraft.getMinecraft().displayHeight;
    }

    @Override
    public int heldItemId() {
        var player = Minecraft.getMinecraft().player;
        if (player == null) {
            return -1;
        }
        var stack = player.getHeldItemMainhand();
        return stack.isEmpty() ? -1 : Item.getIdFromItem(stack.getItem());
    }

    @Override
    public int heldBlockLightValue() {
        var player = Minecraft.getMinecraft().player;
        if (player == null) {
            return 0;
        }
        var stack = player.getHeldItemMainhand();
        if (stack.isEmpty()) {
            return 0;
        }
        var block = Block.getBlockFromItem(stack.getItem());
        return block.getDefaultState()
                    .getLightValue();
    }

    @Override
    public WorldSample sampleWorld() {
        var mc = Minecraft.getMinecraft();
        var world = mc.world;
        var camera = mc.getRenderViewEntity();
        if (world == null || camera == null) {
            return WorldSample.EMPTY;
        }
        var partialTick = (float) getSubTick();
        var player = mc.player;
        var eyeInWater = 0;
        var sleeping = camera instanceof EntityLivingBase living && living.isPlayerSleeping();
        if (mc.gameSettings.thirdPersonView == 0 && !sleeping) {
            if (camera.isInsideOfMaterial(Material.WATER)) {
                eyeInWater = 1;
            } else if (camera.isInsideOfMaterial(Material.LAVA)) {
                eyeInWater = 2;
            }
        }
        var nightVision = 0D;
        var blindnessTicks = 0;
        if (player != null) {
            if (player.isPotionActive(MobEffects.NIGHT_VISION)) {
                nightVision = mc.entityRenderer.getNightVisionBrightness(player, partialTick);
            }
            var blindness = player.getActivePotionEffect(MobEffects.BLINDNESS);
            if (blindness != null) {
                blindnessTicks = blindness.getDuration();
            }
        }
        var skyColor = world.getSkyColor(camera, partialTick);
        var camPos = camPosInt();
        var pos = new BlockPos(camPos.x(), camPos.y(), camPos.z());
        var biome = world.getBiome(pos);
        return new WorldSample(eyeInWater,
                               nightVision,
                               blindnessTicks,
                               camera.getBrightnessForRender(),
                               world.getRainStrength(partialTick),
                               world.getWorldTime(),
                               world.getTotalWorldTime(),
                               world.getMoonPhase(),
                               skyColor.x,
                               skyColor.y,
                               skyColor.z,
                               Biome.getIdForBiome(biome),
                               biome.getTemperature(pos),
                               biome.getRainfall());
    }

    @Override
    public Map<String, Integer> biomeConstants() {
        var biomes = Iterables.toArray(Biome.REGISTRY, Biome.class);
        var constants = new HashMap<>(legacyBiomeConstants(biomes, Biome::getBiomeName, Biome::getIdForBiome));
        legacyBiomeConstants(biomes,
                             biome -> Biome.REGISTRY.getNameForObject(biome).getPath(),
                             Biome::getIdForBiome).forEach(constants::putIfAbsent);
        return constants;
    }
}
