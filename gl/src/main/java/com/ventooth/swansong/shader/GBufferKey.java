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

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

public final class GBufferKey {
    private static final AtomicInteger COUNT = new AtomicInteger();

    public static final GBufferKey BASIC = new GBufferKey(ShaderTypes.gbuffers_basic);
    public static final GBufferKey SKYBASIC = new GBufferKey(ShaderTypes.gbuffers_skybasic);
    public static final GBufferKey TEXTURED = new GBufferKey(ShaderTypes.gbuffers_textured);
    public static final GBufferKey ARMOR_GLINT = new GBufferKey(ShaderTypes.gbuffers_armor_glint);
    public static final GBufferKey SPIDEREYES = new GBufferKey(ShaderTypes.gbuffers_spidereyes);
    public static final GBufferKey BEACONBEAM = new GBufferKey(ShaderTypes.gbuffers_beaconbeam);
    public static final GBufferKey CLOUDS = new GBufferKey(ShaderTypes.gbuffers_clouds);
    public static final GBufferKey SKYTEXTURED = new GBufferKey(ShaderTypes.gbuffers_skytextured);
    public static final GBufferKey TEXTURED_LIT = new GBufferKey(ShaderTypes.gbuffers_textured_lit);
    public static final GBufferKey ENTITIES = new GBufferKey(ShaderTypes.gbuffers_entities);
    public static final GBufferKey WEATHER = new GBufferKey(ShaderTypes.gbuffers_weather);
    public static final GBufferKey HAND = new GBufferKey(ShaderTypes.gbuffers_hand);
    public static final GBufferKey HAND_WATER = new GBufferKey(ShaderTypes.gbuffers_hand_water);
    public static final GBufferKey TERRAIN = new GBufferKey(ShaderTypes.gbuffers_terrain);
    public static final GBufferKey WATER = new GBufferKey(ShaderTypes.gbuffers_water);
    public static final GBufferKey BLOCK = new GBufferKey(ShaderTypes.gbuffers_block);

    public static final List<GBufferKey> BUILTIN = List.of(
            BASIC, SKYBASIC, TEXTURED, ARMOR_GLINT, SPIDEREYES, BEACONBEAM, CLOUDS, SKYTEXTURED,
            TEXTURED_LIT, ENTITIES, WEATHER, HAND, HAND_WATER, TERRAIN, WATER, BLOCK);

    public final ShaderId id;
    final int index;

    public GBufferKey(ShaderId id) {
        this.id = id;
        this.index = COUNT.getAndIncrement();
    }

    static int count() {
        return COUNT.get();
    }

    @Override
    public String toString() {
        return id.toString();
    }
}
