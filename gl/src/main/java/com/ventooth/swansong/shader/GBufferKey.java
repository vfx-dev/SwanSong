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

import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import lombok.val;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

// TODO: [VEN_PLS_REVIEW] do the static fallback chains still match OF?
public final class GBufferKey {
    private static final AtomicInteger COUNT = new AtomicInteger();

    public static final GBufferKey BASIC = builtin("gbuffers_basic", null);
    public static final GBufferKey SKYBASIC = builtin("gbuffers_skybasic", BASIC);
    public static final GBufferKey TEXTURED = builtin("gbuffers_textured", BASIC);
    public static final GBufferKey ARMOR_GLINT = builtin("gbuffers_armor_glint", TEXTURED);
    public static final GBufferKey SPIDEREYES = builtin("gbuffers_spidereyes", TEXTURED);
    public static final GBufferKey BEACONBEAM = builtin("gbuffers_beaconbeam", TEXTURED);
    public static final GBufferKey CLOUDS = builtin("gbuffers_clouds", TEXTURED);
    public static final GBufferKey SKYTEXTURED = builtin("gbuffers_skytextured", TEXTURED);
    public static final GBufferKey TEXTURED_LIT = builtin("gbuffers_textured_lit", TEXTURED);
    public static final GBufferKey ENTITIES = builtin("gbuffers_entities", TEXTURED_LIT);
    public static final GBufferKey WEATHER = builtin("gbuffers_weather", TEXTURED_LIT);
    public static final GBufferKey HAND = builtin("gbuffers_hand", TEXTURED_LIT);
    public static final GBufferKey HAND_WATER = builtin("gbuffers_hand_water", HAND);
    public static final GBufferKey TERRAIN = builtin("gbuffers_terrain", TEXTURED_LIT);
    public static final GBufferKey WATER = builtin("gbuffers_water", TERRAIN);
    public static final GBufferKey BLOCK = builtin("gbuffers_block", TERRAIN);

    public static final List<GBufferKey> BUILTIN = List.of(
            BASIC, SKYBASIC, TEXTURED, ARMOR_GLINT, SPIDEREYES, BEACONBEAM, CLOUDS, SKYTEXTURED,
            TEXTURED_LIT, ENTITIES, WEATHER, HAND, HAND_WATER, TERRAIN, WATER, BLOCK);

    public final ShaderId id;
    public final @Nullable GBufferKey fallback;
    public final boolean required;
    final int index;

    public GBufferKey(ShaderId id, @Nullable GBufferKey fallback, boolean required) {
        this.id = id;
        this.fallback = fallback;
        this.required = required;
        this.index = COUNT.getAndIncrement();
    }

    private static GBufferKey builtin(String name, @Nullable GBufferKey fallback) {
        return new GBufferKey(ShaderId.of(name), fallback, true);
    }

    static Map<ShaderId, ShaderId> fallbacks(List<GBufferKey> keys) {
        val map = new Object2ObjectOpenHashMap<ShaderId, ShaderId>();
        for (val key : keys) {
            if (key.fallback != null) {
                map.put(key.id, key.fallback.id);
            }
        }
        return map;
    }

    static int count() {
        return COUNT.get();
    }

    @Override
    public String toString() {
        return id.toString();
    }
}
