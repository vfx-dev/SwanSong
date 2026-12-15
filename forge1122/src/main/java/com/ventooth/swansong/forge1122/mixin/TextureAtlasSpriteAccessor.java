package com.ventooth.swansong.forge1122.mixin;

import net.minecraft.client.resources.data.AnimationMetadataSection;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(TextureAtlasSprite.class)
public interface TextureAtlasSpriteAccessor {
    @Accessor
    AnimationMetadataSection getAnimationMetadata();

    @Accessor
    int getFrameCounter();
}
