package com.ventooth.swansong.forge1122;

import com.ventooth.swansong.forge1122.mixin.TextureAtlasSpriteAccessor;
import com.ventooth.swansong.sufrace.PBRLoader;
import com.ventooth.swansong.sufrace.PBRTextureState;

import net.minecraft.client.renderer.texture.TextureAtlasSprite;

import org.jetbrains.annotations.Nullable;

public final class PBRAnimation {
    private final TextureAtlasSprite sprite;
    private final int @Nullable [][][] normals;
    private final int @Nullable [][][] specular;
    private int frame;

    public PBRAnimation(TextureAtlasSprite sprite, int @Nullable [][][] normals, int @Nullable [][][] specular) {
        this.sprite = sprite;
        this.normals = normals;
        this.specular = specular;
    }

    public void update(PBRLoader loader, PBRTextureState atlas, int mipLevels) {
        var accessor = (TextureAtlasSpriteAccessor) sprite;
        var index = accessor.getAnimationMetadata()
                            .getFrameIndex(accessor.getFrameCounter());
        if (index == frame || index < 0) {
            return;
        }
        frame = index;
        loader.uploadAtlasSprite(atlas,
                                 new PBRLoader.AtlasSprite(sprite.getOriginX(), sprite.getOriginY(), sprite.getIconWidth(), sprite.getIconHeight(), frame(normals, index), frame(specular, index)),
                                 mipLevels);
    }

    private static int @Nullable [][] frame(int @Nullable [][][] frames, int index) {
        return frames == null ? null : frames[index % frames.length];
    }
}
