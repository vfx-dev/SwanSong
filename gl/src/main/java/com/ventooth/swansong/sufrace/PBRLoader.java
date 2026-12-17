/*
 * Swansong
 *
 * Copyright 2025 Ven, FalsePattern
 *
 * This software is licensed under the Open Software License version
 * 3.0. The full text of this license can be found in https://opensource.org/licenses/OSL-3.0
 * or in the LICENSES directory which is distributed along with the software.
 */
package com.ventooth.swansong.sufrace;

import com.ventooth.swansong.Share;
import com.ventooth.swansong.gl.GLTexture;
import com.ventooth.swansong.shader.HostRenderer;
import com.ventooth.swansong.shader.ShaderSamplers;
import lombok.val;
import org.apache.logging.log4j.Logger;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL14;

import javax.imageio.ImageIO;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.nio.IntBuffer;
import java.util.Arrays;
import java.util.List;
import java.util.function.Function;

public final class PBRLoader {
    private static final Logger log = Share.getLogger();

    private static final int NORM_DEFAULT_COL = 0xFF7F7FFF;
    private static final int SPEC_DEFAULT_COL = 0x00000000;
    private static final int UPLOAD_CHUNK = 4194304;

    private final HostRenderer host;

    private int @Nullable [] intArray;
    private @Nullable IntBuffer intBuffer;

    public PBRLoader(HostRenderer host) {
        this.host = host;
    }

    public static String mapLocation(String base, char suffix) throws IllegalArgumentException {
        if (!base.endsWith(".png")) {
            throw new IllegalArgumentException("Texture location does not end with '.png': " + base);
        }
        return base.substring(0, base.length() - ".png".length()) + "_" + suffix + ".png";
    }

    public PBRTexture2D.Bundle load(PBRTextureState tex) {
        val norm = host.normalMapping() ? load(tex, 'n') : null;
        val spec = host.specularMapping() ? load(tex, 's') : null;
        // Avoid state pollution
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, 0);

        val maps = new PBRTexture2D.Bundle(tex.base(), norm, spec);
        log.debug("Initialized PBR Tex for: ({})->[norm={},spec={}]", maps.base(), norm != null, spec != null);
        return maps;
    }

    private @Nullable PBRTexture2D load(PBRTextureState tex, char suffix) {
        val baseLoc = tex.base();
        final String pbrLoc;
        try {
            pbrLoc = mapLocation(baseLoc, suffix);
        } catch (Exception e) {
            log.warn("Failed to load PBR texture: ", e);
            return null;
        }

        final InputStream is;
        try {
            is = host.openResource(pbrLoc);
        } catch (Exception e) {
            log.debug("PBR Texture not found: {}", pbrLoc);
            return null;
        }

        final BufferedImage img;
        try (is) {
            img = ImageIO.read(is);
        } catch (Exception e) {
            log.warn("Failed to decode image: " + pbrLoc, e);
            return null;
        }
        if (img == null) {
            log.warn("Failed to decode image: {}", pbrLoc);
            return null;
        }

        val width = tex.width();
        val height = tex.height();
        val pbrWidth = img.getWidth();
        val pbrHeight = img.getHeight();

        if (width != pbrWidth || height != pbrHeight) {
            log.warn("Size mismatch between ({})->[{}x{}] and ({})->[{}x{}]",
                     baseLoc,
                     width,
                     height,
                     pbrLoc,
                     pbrWidth,
                     pbrHeight);
            return null;
        }

        try {
            val size = width * height;
            val pixels = getIntArray(size);
            img.getRGB(0, 0, width, height, pixels, 0, width);

            val buf = getIntBuffer(size);
            buf.put(pixels, 0, size);
            buf.flip();

            val meta = tex.meta();
            val result = PBRTexture2D.ofIntBuffer(pbrLoc, width, height, meta.clamp(), meta.blur(), buf);
            log.debug("Loaded PBR Texture: {}", pbrLoc);
            return result;
        } catch (Exception e) {
            intArray = null;
            intBuffer = null;

            log.error("Unexpected error trying to load: " + pbrLoc, e);
            return null;
        }
    }

    /**
     * Allocates the normal and specular layers of an atlas whose base was just allocated.
     */
    public void allocateAtlas(PBRTextureState atlas, int mipLevels, boolean normals, boolean specular) {
        val base = atlas.base();
        val norm = normals ? allocateLayer(mapLocation(base, 'n'), atlas.width(), atlas.height(), mipLevels) : null;
        val spec = specular ? allocateLayer(mapLocation(base, 's'), atlas.width(), atlas.height(), mipLevels) : null;
        atlas.maps(new PBRTexture2D.Bundle(base, norm, spec));
        log.debug("Initialized PBR for atlas: {}", base);
    }

    private static PBRTexture2D allocateLayer(String loc, int width, int height, int mipLevels) {
        GL13.glActiveTexture(GL13.GL_TEXTURE0 + ShaderSamplers.GBuffer.normals());
        val texture = new GLTexture();
        texture.glGenTextures();
        texture.glBindTexture2D();
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL12.GL_TEXTURE_MAX_LEVEL, mipLevels);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL12.GL_TEXTURE_MIN_LOD, 0);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL12.GL_TEXTURE_MAX_LOD, mipLevels);
        GL11.glTexParameterf(GL11.GL_TEXTURE_2D, GL14.GL_TEXTURE_LOD_BIAS, 0F);
        for (int i = 0; i <= mipLevels; i++) {
            GL11.glTexImage2D(GL11.GL_TEXTURE_2D,
                              i,
                              GL11.GL_RGBA,
                              width >> i,
                              height >> i,
                              0,
                              GL12.GL_BGRA,
                              GL12.GL_UNSIGNED_INT_8_8_8_8_REV,
                              (IntBuffer) null);
        }
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, 0);
        GL13.glActiveTexture(GL13.GL_TEXTURE0);
        return new PBRTexture2D(loc, texture, width, height);
    }

    /**
     * Reads every frame of a sprite's normal or specular image, scaled to the sprite's width.
     */
    public int @Nullable [][] readSpriteFrames(String location, int width, int height) {
        final InputStream is;
        try {
            is = host.openResource(location);
        } catch (Exception e) {
            return null;
        }
        BufferedImage img;
        try (is) {
            img = ImageIO.read(is);
        } catch (Exception e) {
            log.warn("Failed to decode image: " + location, e);
            return null;
        }
        if (img == null) {
            log.warn("Failed to decode image: {}", location);
            return null;
        }
        if (img.getWidth() != width) {
            img = scaleImage(img, width);
        }
        if (img.getHeight() < height) {
            log.warn("Size mismatch for {}: expected at least {}x{}, got {}x{}", location, width, height, img.getWidth(), img.getHeight());
            return null;
        }
        val frames = new int[img.getHeight() / height][];
        for (int i = 0; i < frames.length; i++) {
            frames[i] = new int[width * height];
            img.getRGB(0, i * height, width, height, frames[i], 0, width);
        }
        return frames;
    }

    private static BufferedImage scaleImage(BufferedImage img, int width) {
        val w = img.getWidth();
        val height = img.getHeight() * width / w;
        val scaled = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        val g = scaled.createGraphics();
        val nearest = width >= w && width % w == 0;
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                           nearest ? RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR : RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.drawImage(img, 0, 0, width, height, null);
        g.dispose();
        return scaled;
    }

    /**
     * Fills the normal and specular layers of an atlas, using the default colors where a sprite has no data.
     */
    public void uploadAtlas(PBRTextureState atlas, List<AtlasSprite> sprites, int mipLevels) {
        val maps = atlas.maps();
        if (maps == null) {
            return;
        }
        GL13.glActiveTexture(GL13.GL_TEXTURE0 + ShaderSamplers.GBuffer.normals());
        if (maps.norm() != null) {
            uploadLayer(maps.norm(), sprites, AtlasSprite::normals, mipLevels, NORM_DEFAULT_COL);
        }
        if (maps.spec() != null) {
            uploadLayer(maps.spec(), sprites, AtlasSprite::specular, mipLevels, SPEC_DEFAULT_COL);
        }
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, 0);
        GL13.glActiveTexture(GL13.GL_TEXTURE0);
    }

    private void uploadLayer(PBRTexture2D layer,
                             List<AtlasSprite> sprites,
                             Function<AtlasSprite, int @Nullable [][]> data,
                             int mipLevels,
                             int defaultCol) {
        layer.bind();
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D,
                             GL11.GL_TEXTURE_MIN_FILTER,
                             mipLevels > 0 ? GL11.GL_NEAREST_MIPMAP_LINEAR : GL11.GL_NEAREST);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_NEAREST);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL11.GL_REPEAT);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL11.GL_REPEAT);
        int count = 0;
        for (int mip = 0; mip <= mipLevels; mip++) {
            val width = layer.width() >> mip;
            val height = layer.height() >> mip;
            if (width <= 0 || height <= 0) {
                break;
            }
            val rows = Math.max(1, Math.min(height, UPLOAD_CHUNK / width));
            val fill = getIntArray(width * rows);
            Arrays.fill(fill, 0, width * rows, defaultCol);
            val buf = getIntBuffer(width * rows);
            buf.put(fill, 0, width * rows);
            buf.flip();
            for (int y = 0; y < height; y += rows) {
                val n = Math.min(rows, height - y);
                buf.position(0)
                   .limit(width * n);
                GL11.glTexSubImage2D(GL11.GL_TEXTURE_2D, mip, 0, y, width, n, GL12.GL_BGRA, GL12.GL_UNSIGNED_INT_8_8_8_8_REV, buf);
            }
            for (val sprite : sprites) {
                if (uploadSprite(sprite, data.apply(sprite), mip) && mip == 0) {
                    count++;
                }
            }
        }
        log.debug("Uploaded: {} sprites to: {}", count, layer.loc());
    }

    public void uploadAtlasSprite(PBRTextureState atlas, AtlasSprite sprite, int mipLevels) {
        val maps = atlas.maps();
        if (maps == null) {
            return;
        }
        GL13.glActiveTexture(GL13.GL_TEXTURE0 + ShaderSamplers.GBuffer.normals());
        if (maps.norm() != null && sprite.normals() != null) {
            maps.norm()
                .bind();
            for (int mip = 0; mip <= mipLevels; mip++) {
                uploadSprite(sprite, sprite.normals(), mip);
            }
        }
        if (maps.spec() != null && sprite.specular() != null) {
            maps.spec()
                .bind();
            for (int mip = 0; mip <= mipLevels; mip++) {
                uploadSprite(sprite, sprite.specular(), mip);
            }
        }
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, 0);
        GL13.glActiveTexture(GL13.GL_TEXTURE0);
    }

    private boolean uploadSprite(AtlasSprite sprite, int @Nullable [][] pixels, int mip) {
        if (pixels == null || pixels.length <= mip || pixels[mip] == null) {
            return false;
        }
        val w = sprite.width() >> mip;
        val h = sprite.height() >> mip;
        if (w <= 0 || h <= 0) {
            return false;
        }
        val buf = getIntBuffer(w * h);
        buf.put(pixels[mip], 0, w * h);
        buf.flip();
        GL11.glTexSubImage2D(GL11.GL_TEXTURE_2D,
                             mip,
                             sprite.x() >> mip,
                             sprite.y() >> mip,
                             w,
                             h,
                             GL12.GL_BGRA,
                             GL12.GL_UNSIGNED_INT_8_8_8_8_REV,
                             buf);
        return true;
    }

    public record AtlasSprite(int x, int y, int width, int height, int @Nullable [][] normals, int @Nullable [][] specular) {
    }

    private int[] getIntArray(int size) {
        if (intArray == null || intArray.length < size) {
            intArray = new int[size];
            log.debug("Expanded int array to: {}", size);
        }
        return intArray;
    }

    private IntBuffer getIntBuffer(int size) {
        if (intBuffer == null || intBuffer.capacity() < size) {
            intBuffer = BufferUtils.createIntBuffer(size);
            log.debug("Expanded int buffer to: {}", size);
        }
        intBuffer.clear();
        return intBuffer;
    }
}
