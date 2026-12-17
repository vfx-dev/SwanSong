/*
 * Swansong
 *
 * Copyright 2025 Ven, FalsePattern
 *
 * This software is licensed under the Open Software License version
 * 3.0. The full text of this license can be found in https://opensource.org/licenses/OSL-3.0
 * or in the LICENSES directory which is distributed along with the software.
 */

package com.ventooth.swansong.pbr;

import com.ventooth.swansong.Share;
import com.ventooth.swansong.config.ShadersConfig;
import com.ventooth.swansong.mixin.interfaces.PBRTextureHolder;
import com.ventooth.swansong.mixin.interfaces.ShadersTextureAtlasSprite;
import com.ventooth.swansong.platform.ArchaicShaderEngine;
import com.ventooth.swansong.sufrace.PBRLoader;
import com.ventooth.swansong.sufrace.PBRTexture2D;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import it.unimi.dsi.fastutil.objects.ObjectList;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import lombok.val;
import org.apache.logging.log4j.Logger;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.opengl.GL11;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.client.renderer.texture.TextureUtil;
import net.minecraft.client.resources.IResource;
import net.minecraft.util.ResourceLocation;

import java.io.IOException;
import java.util.Arrays;
import java.util.List;

// TODO: Missing hooks for: Layered Textures (Horses) & Clocks/Compass in Item Frame
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class PBRTextureEngine {
    private static final Logger log = Share.getLogger();

    /**
     * Base color only for the base atlas itself.
     */
    private static final int BASE_ATLAS_DEFAULT_COL = 0x00000000;

    private static final int NORM_DEFAULT_COL = 0xFF7F7FFF;
    private static final int SPEC_DEFAULT_COL = 0x00000000;

    private static boolean isDefaultTexUnit = false;

    public static ResourceLocation currentlyLoadingAtlas = null;

    public static void isDefaultTexUnit(boolean toggle) {
        isDefaultTexUnit = toggle;
    }

    public static void bindPbrTex(@Nullable PBRTextureHolder pbrHolder) {
        assert ArchaicShaderEngine.isInitialized() &&
               ArchaicShaderEngine.get()
                                  .graph()
                                  .isManaged() : "Not in managed mode";

        // Probably dealing with the lightmap
        if (!isDefaultTexUnit) {
            return;
        }

        ArchaicShaderEngine.get()
                           .bindPbr(pbrHolder == null ? null : pbrHolder.swan$pbr());
    }

    public static void initAtlas(PBRTextureHolder pbrHolder, int mipLevels, float anisotropy) {
        final PBRTexture2D norm;
        if (ShadersConfig.NormalMapping.value) {
            norm = createAtlasTex(pbrHolder, mipLevels, anisotropy, 'n');
        } else {
            norm = null;
        }
        final PBRTexture2D spec;
        if (ShadersConfig.SpecularMapping.value) {
            spec = createAtlasTex(pbrHolder, mipLevels, anisotropy, 's');
        } else {
            spec = null;
        }
        // Avoid state pollution
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, 0);

        val pbr = pbrHolder.swan$pbr();
        pbr.maps(new PBRTexture2D.Bundle(pbr.base(), norm, spec));
        log.debug("Initialized PBR for atlas: {}", pbr.base());
    }

    private static @Nullable PBRTexture2D createAtlasTex(PBRTextureHolder pbrHolder,
                                                         int mipLevels,
                                                         float anisotropy,
                                                         char postfix) {
        val pbr = pbrHolder.swan$pbr();
        final String pbrLoc;
        try {
            pbrLoc = PBRLoader.mapLocation(pbr.base(), postfix);
        } catch (Exception e) {
            log.warn("Failed to decode atlas loc??: ", e);
            return null;
        }

        val width = pbr.width();
        val height = pbr.height();
        val glName = GL11.glGenTextures();
        TextureUtil.allocateTextureImpl(glName, mipLevels, width, height, anisotropy);

        return PBRTexture2D.ofWrapped(pbrLoc, width, height, glName);
    }

    //FalseTweaks mixin lands in here. Double check before modifying!
    public static void uploadAtlasSpritesAll(PBRTextureHolder pbrHolder,
                                             int baseGlName,
                                             ObjectList<TextureAtlasSprite> baseSprites,
                                             int mipmapLevels) {
        val pbrTex = pbrHolder.swan$pbr()
                              .maps();
        val norm = pbrTex.norm();
        val spec = pbrTex.spec();

        final int normGlName;
        final int specGlName;

        if (ShadersConfig.NormalMapping.value) {
            normGlName = norm != null ? norm.glName() : 0;
        } else {
            normGlName = 0;
        }

        if (ShadersConfig.SpecularMapping.value) {
            specGlName = spec != null ? spec.glName() : 0;
        } else {
            specGlName = 0;
        }

        val normSprites = new ObjectArrayList<TextureAtlasSprite>();
        val specSprites = new ObjectArrayList<TextureAtlasSprite>();
        for (val sprite : baseSprites) {
            val shaderSprite = (ShadersTextureAtlasSprite) sprite;
            val normSprite = shaderSprite.swan$spriteNorm();
            if (normSprite != null) {
                normSprites.add(normSprite);
            }
            val specSprite = shaderSprite.swan$spriteSpec();
            if (specSprite != null) {
                specSprites.add(specSprite);
            }
        }

        val width = pbrHolder.swan$pbr()
                             .width();
        val height = pbrHolder.swan$pbr()
                              .height();

        // Always upload even if no sprites are present, because the default color still gets set!
        if (normGlName != 0) {
            log.debug("Uploading: {} sprites to: {}", normSprites.size(), norm.loc());
            uploadAtlasSpriteLayer(normGlName, normSprites, width, height, mipmapLevels, NORM_DEFAULT_COL);
        }
        if (specGlName != 0) {
            log.debug("Uploading: {} sprites to: {}", specSprites.size(), spec.loc());
            uploadAtlasSpriteLayer(specGlName, specSprites, width, height, mipmapLevels, SPEC_DEFAULT_COL);
        }

        log.debug("Uploading: {} sprites to: {}", baseSprites.size(), pbrHolder.swan$pbr()
                                                                                .base());
        uploadAtlasSpriteLayer(baseGlName, baseSprites, width, height, mipmapLevels, BASE_ATLAS_DEFAULT_COL);
        // Last bound texture will the be base atlas, so the correct state will be preserved
    }

    //FalseTweaks mixin lands in here. Double check before modifying!
    public static void updateAnimations(TextureMap map, List<TextureAtlasSprite> listAnimatedSprites, boolean updateNorm, boolean updateSpec) {
        val holder = (PBRTextureHolder) map;
        if (!holder.swan$pbr()
                   .isValid()) {
            return;
        }

        updateNorm &= ShadersConfig.NormalMapping.value;
        updateSpec &= ShadersConfig.SpecularMapping.value;
        if (!(updateNorm || updateSpec)) {
            return;
        }

        val pbrTex = holder.swan$pbr()
                           .maps();
        if (pbrTex == null) {
            return;
        }

        val norm = updateNorm ? pbrTex.norm() : null;
        val spec = updateSpec ? pbrTex.spec() : null;
        if (norm == null && spec == null) {
            return;
        }

        if (norm != null) {
            norm.bind();

            for (val sprite : listAnimatedSprites) {
                val spriteS = (ShadersTextureAtlasSprite) sprite;
                if (spriteS.swan$spriteNorm() != null) {
                    // TODO: Sync frame counter for compass and clock
                    //                    spriteS.swan$spriteNormal().frameCounter = sprite.frameCounter;

                    spriteS.swan$spriteNorm()
                           .updateAnimation();
                }
            }
        }

        if (spec != null) {
            spec.bind();

            for (val sprite : listAnimatedSprites) {
                val spriteS = (ShadersTextureAtlasSprite) sprite;
                if (spriteS.swan$spriteSpec() != null) {
                    // TODO: Sync frame counter for compass and clock
                    //                    spriteS.swan$spriteSpecular().frameCounter = sprite.frameCounter;

                    spriteS.swan$spriteSpec()
                           .updateAnimation();
                }
            }
        }

        TextureUtil.bindTexture(map.getGlTextureId());
    }

    private static void uploadAtlasSpriteLayer(int glName,
                                               ObjectList<TextureAtlasSprite> sprites,
                                               int width,
                                               int height,
                                               int mipLevels,
                                               int defaultCol) {
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, glName);

        mipLevels += 1;

        int[][] buf = new int[mipLevels][];
        for (int mip = 0; mip < mipLevels; mip++) {
            int w = width >> mip;
            int h = height >> mip;
            int[] currentMip = new int[w * h];
            buf[mip] = currentMip;
            Arrays.fill(currentMip, defaultCol);
        }
        for (val sprite : sprites) {
            int originX = sprite.getOriginX();
            int originY = sprite.getOriginY();
            int iconWidth = sprite.getIconWidth();
            int iconHeight = sprite.getIconHeight();
            int[][] frame = sprite.getFrameTextureData(0);
            int levels = Math.min(frame.length, mipLevels);
            for (int mip = 0; mip < levels; mip++) {
                int[] mipFrame = frame[mip];
                int x = originX >> mip;
                int y = originY >> mip;
                int w = iconWidth >> mip;
                int h = iconHeight >> mip;
                int imgW = width >> mip;
                val mipTex = buf[mip];
                for (int y1 = 0; y1 < h; y1++) {
                    int source = y1 * w;
                    int dest = (y + y1) * imgW + x;
                    System.arraycopy(mipFrame, source, mipTex, dest, w);
                }
            }
        }
        TextureUtil.uploadTextureMipmap(buf, width, height, 0, 0, false, false);
    }

    public static IResource getResource(ResourceLocation loc) throws IOException {
        return Minecraft.getMinecraft()
                        .getResourceManager()
                        .getResource(loc);
    }
}
