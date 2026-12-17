/*
 * Swansong
 *
 * Copyright 2025 Ven, FalsePattern
 *
 * This software is licensed under the Open Software License version
 * 3.0. The full text of this license can be found in https://opensource.org/licenses/OSL-3.0
 * or in the LICENSES directory which is distributed along with the software.
 */

package com.ventooth.swansong.shader;

import com.ventooth.swansong.EnvInfo;
import com.ventooth.swansong.debug.DebugMarker;
import com.ventooth.swansong.resources.ShaderPackManager;
import com.ventooth.swansong.resources.pack.DimensionInfo;
import com.ventooth.swansong.resources.pack.InternalShaderPack;
import com.ventooth.swansong.shader.compile.IShaderPool;
import com.ventooth.swansong.shader.compile.ShaderCompiler;
import com.ventooth.swansong.shader.loader.ShaderLoader;
import com.ventooth.swansong.shader.loader.ShaderLoaderInParams;
import com.ventooth.swansong.shader.shaderobjects.BlitShader;
import com.ventooth.swansong.shader.shaderobjects.CompositeShader;
import com.ventooth.swansong.shader.shaderobjects.GBufferShader;
import com.ventooth.swansong.shader.shaderobjects.ManagedShader;
import com.ventooth.swansong.shader.shaderobjects.ShadowShader;
import com.ventooth.swansong.shader.uniform.GeneralUniforms;
import com.ventooth.swansong.shader.uniform.Uniform;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import it.unimi.dsi.fastutil.objects.ObjectList;
import it.unimi.dsi.fastutil.objects.ObjectLists;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Cleanup;
import lombok.NoArgsConstructor;
import lombok.val;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

@NoArgsConstructor
@Builder(builderClassName = "Builder",
         access = AccessLevel.PRIVATE)
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class ShaderBinding {
    private @Nullable ManagedShader current = null;

    private @Nullable ObjectList<GBufferShader> gBufferList = null;
    private @Nullable ObjectList<ManagedShader> loadedShaders = null;

    private @Nullable GBufferShader basic = null;
    private @Nullable GBufferShader skybasic = null;

    private @Nullable GBufferShader textured = null;
    private @Nullable GBufferShader armor_glint = null;
    private @Nullable GBufferShader spidereyes = null;
    private @Nullable GBufferShader beaconbeam = null;
    private @Nullable GBufferShader clouds = null;
    private @Nullable GBufferShader skytextured = null;

    private @Nullable GBufferShader textured_lit = null;
    private @Nullable GBufferShader entities = null;
    private @Nullable GBufferShader weather = null;
    private @Nullable GBufferShader hand = null;
    private @Nullable GBufferShader hand_water = null;

    private @Nullable GBufferShader terrain = null;
    private @Nullable GBufferShader water = null;
    private @Nullable GBufferShader block = null;

    private @Nullable ShadowShader shadow = null;

    private @Nullable BlitShader blit_color_identical = null;
    private @Nullable BlitShader blit_depth_identical = null;
    private @Nullable BlitShader blit_color_mismatched = null;
    private @Nullable BlitShader blit_depth_mismatched = null;

    private @Nullable ObjectList<CompositeShader> deferredList = null;
    private @Nullable ObjectList<CompositeShader> compositeList = null;
    private @Nullable CompositeShader _final = null;

    private boolean isValid = false;

    public void init_implement_this_one(IShaderPool shaderPool,
                                        @Nullable DimensionInfo dimension,
                                        ShaderPackManager packs,
                                        GeneralUniforms uniforms,
                                        @Nullable List<Uniform<?>> customUniforms) throws ShaderException {
        // TODO: Implement this one pls
    }

    @Deprecated
    public static ShaderBinding init(IShaderPool shaderPool,
                                     @Nullable DimensionInfo dimension,
                                     ShaderPackManager packs,
                                     GeneralUniforms uniforms,
                                     @Nullable List<Uniform<?>> customUniforms) throws ShaderException {
        val b = builder();
        b.uniforms = uniforms;
        b.customUniforms = customUniforms;
        try {
            b.basic(b.gBuffer(shaderPool, ShaderTypes.gbuffers_basic));
            b.skybasic(b.gBuffer(shaderPool, ShaderTypes.gbuffers_skybasic));

            b.textured(b.gBuffer(shaderPool, ShaderTypes.gbuffers_textured));
            b.armor_glint(b.gBuffer(shaderPool, ShaderTypes.gbuffers_armor_glint));
            b.spidereyes(b.gBuffer(shaderPool, ShaderTypes.gbuffers_spidereyes));
            b.beaconbeam(b.gBuffer(shaderPool, ShaderTypes.gbuffers_beaconbeam));
            b.clouds(b.gBuffer(shaderPool, ShaderTypes.gbuffers_clouds));
            b.skytextured(b.gBuffer(shaderPool, ShaderTypes.gbuffers_skytextured));

            b.textured_lit(b.gBuffer(shaderPool, ShaderTypes.gbuffers_textured_lit));
            b.entities(b.gBuffer(shaderPool, ShaderTypes.gbuffers_entities));
            b.weather(b.gBuffer(shaderPool, ShaderTypes.gbuffers_weather));
            b.hand(b.gBuffer(shaderPool, ShaderTypes.gbuffers_hand));
            b.hand_water(b.gBuffer(shaderPool, ShaderTypes.gbuffers_hand_water));

            b.terrain(b.gBuffer(shaderPool, ShaderTypes.gbuffers_terrain));
            b.water(b.gBuffer(shaderPool, ShaderTypes.gbuffers_water));
            b.block(b.gBuffer(shaderPool, ShaderTypes.gbuffers_block));

            b.shadow(b.safeInit(ShadowShader.load(shaderPool, ShaderTypes.shadow, false)));


            {
                // TODO: This code is ASS, session terminated...
                val internalLoader = new ShaderLoader(InternalShaderPack.INSTANCE, packs, dimension);

                internalLoader.inExpectedShaders = ShaderTypes.internal;
                internalLoader.inParams = ShaderLoaderInParams.builder()
                                                              .handDepth(1)
                                                              .build();
                internalLoader.inShaderConfig = null;
                internalLoader.inEnvInfo = EnvInfo.get();

                internalLoader.load(null);
                @Cleanup val internalPool = ShaderCompiler.compile(internalLoader, ObjectLists.emptyList(), null);

                b.blit_color_identical(b.safeInit(BlitShader.load(internalPool,
                                                                  ShaderTypes.blit_color_identical,
                                                                  true)));
                b.blit_depth_identical(b.safeInit(BlitShader.load(internalPool,
                                                                  ShaderTypes.blit_depth_identical,
                                                                  true)));
                b.blit_color_mismatched(b.safeInit(BlitShader.load(internalPool,
                                                                   ShaderTypes.blit_color_mismatched,
                                                                   true)));
                b.blit_depth_mismatched(b.safeInit(BlitShader.load(internalPool,
                                                                   ShaderTypes.blit_depth_mismatched,
                                                                   true)));
                internalLoader.reset();
            }
            b.deferredList(b.composite(shaderPool, ShaderTypes.deferredList));
            b.compositeList(b.composite(shaderPool, ShaderTypes.compositeList));
            b._final(b.composite(shaderPool, ShaderTypes._final));

            b.isValid(true);
            return b.lockAndBuild();
        } catch (Throwable t) {
            safeDeinit(b.loadedShaders);
            throw t;
        }
    }

    public void deinit() {
        if (current != null) {
            current.end(true);
            current = null;
        }

        safeDeinit(loadedShaders);
        isValid = false;
    }

    public boolean use(@Nullable ManagedShader shader) {
        assert isValid;

        if (shader == current) {
            return false;
        }
        if (current != null) {
            current.end(shader == null);
            current = null;
        }

        if (shader != null) {
            shader.begin();
            current = shader;
            if (DebugMarker.isEnabled()) {
                DebugMarker.GENERIC.insert("Bind Shader: " + shader.loc());
            }
        }
        return true;
    }

    // region Getters
    public @Nullable ManagedShader current() {
        assert isValid;
        return current;
    }

    public @NotNull ObjectList<GBufferShader> gBufferList() {
        assert isValid;
        assert gBufferList != null;
        return gBufferList;
    }

    public @NotNull ObjectList<ManagedShader> loadedShaders() {
        assert isValid;
        assert loadedShaders != null;
        return loadedShaders;
    }

    public @NotNull GBufferShader basic() {
        assert isValid;
        assert basic != null;
        return basic;
    }

    public @NotNull GBufferShader skybasic() {
        assert isValid;
        assert skybasic != null;
        return skybasic;
    }

    public @NotNull GBufferShader textured() {
        assert isValid;
        assert textured != null;
        return textured;
    }

    public @NotNull GBufferShader armor_glint() {
        assert isValid;
        assert armor_glint != null;
        return armor_glint;
    }

    public @NotNull GBufferShader spidereyes() {
        assert isValid;
        assert spidereyes != null;
        return spidereyes;
    }

    public @NotNull GBufferShader beaconbeam() {
        assert isValid;
        assert beaconbeam != null;
        return beaconbeam;
    }

    public @NotNull GBufferShader clouds() {
        assert isValid;
        assert clouds != null;
        return clouds;
    }

    public @NotNull GBufferShader skytextured() {
        assert isValid;
        assert skytextured != null;
        return skytextured;
    }

    public @NotNull GBufferShader textured_lit() {
        assert isValid;
        assert textured_lit != null;
        return textured_lit;
    }

    public @NotNull GBufferShader entities() {
        assert isValid;
        assert entities != null;
        return entities;
    }

    public @NotNull GBufferShader weather() {
        assert isValid;
        assert weather != null;
        return weather;
    }

    public @NotNull GBufferShader hand() {
        assert isValid;
        assert hand != null;
        return hand;
    }

    public @NotNull GBufferShader hand_water() {
        assert isValid;
        assert hand_water != null;
        return hand_water;
    }

    public @NotNull GBufferShader terrain() {
        assert isValid;
        assert terrain != null;
        return terrain;
    }

    public @NotNull GBufferShader water() {
        assert isValid;
        assert water != null;
        return water;
    }

    public @NotNull GBufferShader block() {
        assert isValid;
        assert block != null;
        return block;
    }

    public @Nullable ShadowShader shadow() {
        assert isValid;
        return shadow;
    }

    public @NotNull BlitShader blit_color_identical() {
        assert isValid;
        assert blit_color_identical != null;
        return blit_color_identical;
    }

    public @NotNull BlitShader blit_depth_identical() {
        assert isValid;
        assert blit_depth_identical != null;
        return blit_depth_identical;
    }

    public @NotNull BlitShader blit_color_mismatched() {
        assert isValid;
        assert blit_color_mismatched != null;
        return blit_color_mismatched;
    }

    public @NotNull BlitShader blit_depth_mismatched() {
        assert isValid;
        assert blit_depth_mismatched != null;
        return blit_depth_mismatched;
    }

    public @Nullable ObjectList<CompositeShader> deferredList() {
        assert isValid;
        return deferredList;
    }

    public @Nullable ObjectList<CompositeShader> compositeList() {
        assert isValid;
        return compositeList;
    }

    public @Nullable CompositeShader _final() {
        assert isValid;
        return _final;
    }
    // endregion

    @SuppressWarnings("unused") //Lombok builder override
    private static class Builder {
        private GeneralUniforms uniforms;
        private @Nullable List<Uniform<?>> customUniforms;

        public Builder() {
            gBufferList = new ObjectArrayList<>();
            loadedShaders = new ObjectArrayList<>();
        }

        private ShaderBinding lockAndBuild() {
            gBufferList = ObjectLists.unmodifiable(gBufferList);
            loadedShaders = ObjectLists.unmodifiable(loadedShaders);
            return build();
        }

        private @NotNull GBufferShader gBuffer(IShaderPool pool, ShaderId loc) throws ShaderException {
            val shader = safeInit(GBufferShader.load(pool, loc, true));
            gBufferList.add(shader);
            return shader;
        }

        private @Nullable GBufferShader gBufferOpt(IShaderPool pool, ShaderId loc) throws ShaderException {
            val shader = safeInit(GBufferShader.load(pool, loc, false));
            if (shader == null) {
                return null;
            }
            gBufferList.add(shader);
            return shader;
        }

        private @Nullable ObjectList<CompositeShader> composite(IShaderPool pool, List<ShaderId> locs) {
            val list = new ObjectArrayList<CompositeShader>();
            for (val loc : locs) {
                val shader = composite(pool, loc);
                if (shader != null) {
                    list.add(shader);
                }
            }
            if (list.isEmpty()) {
                return null;
            }
            return list;
        }

        private @Nullable CompositeShader composite(IShaderPool pool, ShaderId loc) {
            return safeInit(CompositeShader.load(pool, loc, false));
        }

        @Contract("!null -> !null; null -> null")
        private @Nullable <T extends ManagedShader> T safeInit(@Nullable T shader) {
            if (shader == null) {
                return null;
            }
            shader.init(uniforms, customUniforms);
            loadedShaders.add(shader);
            return shader;
        }
    }

    private static void safeDeinit(List<? extends ManagedShader> shaders) {
        if (shaders == null) {
            return;
        }
        for (val shader : shaders) {
            if (shader != null) {
                shader.deinit();
            }
        }
    }
}

