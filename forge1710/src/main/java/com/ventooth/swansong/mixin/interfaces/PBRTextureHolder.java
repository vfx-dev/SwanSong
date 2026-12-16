/*
 * Swansong
 *
 * Copyright 2025 Ven, FalsePattern
 *
 * This software is licensed under the Open Software License version
 * 3.0. The full text of this license can be found in https://opensource.org/licenses/OSL-3.0
 * or in the LICENSES directory which is distributed along with the software.
 */
package com.ventooth.swansong.mixin.interfaces;

import com.ventooth.swansong.surface.PBRTextureState;

import net.minecraft.util.ResourceLocation;

public interface PBRTextureHolder {
    PBRTextureState swan$pbr();

    /**
     * Called on texture load to initialize the base texture
     *
     * @param base Base texture location
     * @param width Base texture width
     * @param height Base texture height
     * @param blur If the base texture is using nearest or linear scaling
     * @param clamp If the base texture is clamped or tiling
     */
    default void swan$baseInit(ResourceLocation base, int width, int height, boolean blur, boolean clamp) {
        if (swan$supportsPbr()) {
            swan$pbr().init(base.toString(), width, height, blur, clamp, swan$isAtlas());
        } else {
            swan$pbr().reset("On Re-Init");
        }
    }

    /**
     * @return {@code true} if this texture supports PBR.
     *
     * @apiNote This exists as this interface is implemented top-level, with this method overridden by specific textures that actually need PBR containers
     */
    default boolean swan$supportsPbr() {
        return false;
    }

    /**
     * @return {@code true} if this texture is an atlas.
     *
     * @apiNote Used to mark the texture as an atlas for special case handling
     */
    default boolean swan$isAtlas() {
        return false;
    }
}
