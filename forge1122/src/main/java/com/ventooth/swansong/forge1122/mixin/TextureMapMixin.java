package com.ventooth.swansong.forge1122.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.ventooth.swansong.forge1122.PBRAnimation;
import com.ventooth.swansong.forge1122.PBRHolder;
import com.ventooth.swansong.forge1122.SwanSongForge;
import com.ventooth.swansong.surface.PBRLoader;

import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.client.renderer.texture.TextureUtil;
import net.minecraft.util.ResourceLocation;

import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Mixin(TextureMap.class)
public abstract class TextureMapMixin {
    @Shadow
    @Final
    private String basePath;
    @Shadow
    private int mipmapLevels;
    @Shadow
    @Final
    private Map<String, TextureAtlasSprite> mapUploadedSprites;
    @Unique
    private final List<PBRAnimation> swansong$animations = new ArrayList<>();

    @WrapOperation(method = "finishLoading", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/texture/TextureUtil;allocateTextureImpl(IIII)V", remap = true), remap = false)
    private void swansong$allocatePbr(int textureId, int mipLevels, int width, int height, Operation<Void> original) {
        original.call(textureId, mipLevels, width, height);
        ((PBRHolder) this).swansong$pbr()
                          .init(basePath + "/atlas.png", width, height, false, true, true);
    }

    @Inject(method = "finishLoading", at = @At(value = "INVOKE", target = "Lnet/minecraftforge/client/ForgeHooksClient;onTextureStitchedPost(Lnet/minecraft/client/renderer/texture/TextureMap;)V", remap = false), remap = false)
    private void swansong$uploadPbr(CallbackInfo ci) {
        swansong$animations.clear();
        var pbr = ((PBRHolder) this).swansong$pbr();
        if (!pbr.isValid()) {
            return;
        }
        var host = SwanSongForge.ENGINE.host();
        var hasNormals = false;
        var hasSpecular = false;
        var sprites = new ArrayList<PBRLoader.AtlasSprite>();
        for (var sprite : mapUploadedSprites.values()) {
            var normals = host.normalMapping() ? swansong$read(sprite, "_n") : null;
            var specular = host.specularMapping() ? swansong$read(sprite, "_s") : null;
            if (normals == null && specular == null) {
                continue;
            }
            hasNormals |= normals != null;
            hasSpecular |= specular != null;
            sprites.add(new PBRLoader.AtlasSprite(sprite.getOriginX(), sprite.getOriginY(), sprite.getIconWidth(), sprite.getIconHeight(), normals == null ? null : normals[0], specular == null ? null : specular[0]));
            if (sprite.hasAnimationMetadata() && (normals != null && normals.length > 1 || specular != null && specular.length > 1)) {
                swansong$animations.add(new PBRAnimation(sprite, normals, specular));
            }
        }
        if (sprites.isEmpty()) {
            return;
        }
        var loader = SwanSongForge.ENGINE.pbr();
        loader.allocateAtlas(pbr, mipmapLevels, hasNormals, hasSpecular);
        loader.uploadAtlas(pbr, sprites, mipmapLevels);
    }

    @Inject(method = "updateAnimations", at = @At("RETURN"))
    private void swansong$animatePbr(CallbackInfo ci) {
        if (swansong$animations.isEmpty()) {
            return;
        }
        var pbr = ((PBRHolder) this).swansong$pbr();
        var loader = SwanSongForge.ENGINE.pbr();
        for (var animation : swansong$animations) {
            animation.update(loader, pbr, mipmapLevels);
        }
    }

    @Unique
    private int @Nullable [][][] swansong$read(TextureAtlasSprite sprite, String suffix) {
        var name = new ResourceLocation(sprite.getIconName() + suffix);
        var location = name.getNamespace() + ":" + basePath + "/" + name.getPath() + ".png";
        var frames = SwanSongForge.ENGINE.pbr().readSpriteFrames(location, sprite.getIconWidth(), sprite.getIconHeight());
        if (frames == null) {
            return null;
        }
        var mipped = new int[frames.length][][];
        for (int i = 0; i < frames.length; i++) {
            var data = new int[mipmapLevels + 1][];
            data[0] = frames[i];
            mipped[i] = TextureUtil.generateMipmapData(mipmapLevels, sprite.getIconWidth(), data);
        }
        return mipped;
    }
}
