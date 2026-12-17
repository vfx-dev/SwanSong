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

import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import it.unimi.dsi.fastutil.objects.ObjectList;
import it.unimi.dsi.fastutil.objects.ObjectLists;
import lombok.NoArgsConstructor;
import lombok.val;
import org.jetbrains.annotations.Unmodifiable;

import java.util.Map;

@NoArgsConstructor
public final class ShaderTypes {
    public static final ShaderId shadow;

    public static final @Unmodifiable ObjectList<ShaderId> deferredList;
    public static final @Unmodifiable ObjectList<ShaderId> compositeList;

    public static final ShaderId _final;

    public static final @Unmodifiable ObjectList<ShaderId> general;

    static {
        val listBuilder = new ShaderTypeListBuilder();
        // @formatter:off

        // Shadows
        shadow                      = listBuilder.addSingle("shadow");
        // Composites
        deferredList                = listBuilder.addMulti("deferred", 100);
        compositeList               = listBuilder.addMulti("composite", 100);
        _final                      = listBuilder.addSingle("final");
        // @formatter:on

        general = listBuilder.build();
    }

    public static final ShaderId blit_color_identical;
    public static final ShaderId blit_depth_identical;
    public static final ShaderId blit_color_mismatched;
    public static final ShaderId blit_depth_mismatched;

    public static final @Unmodifiable ObjectList<ShaderId> internal;

    static {
        val listBuilder = new ShaderTypeListBuilder();

        // Blit
        blit_color_identical = listBuilder.addSingle("swansong:blit_identical/blit_color");
        blit_depth_identical = listBuilder.addSingle("swansong:blit_identical/blit_depth");
        blit_color_mismatched = listBuilder.addSingle("swansong:blit_mismatched/blit_color");
        blit_depth_mismatched = listBuilder.addSingle("swansong:blit_mismatched/blit_depth");


        internal = listBuilder.build();
    }

    public static final Map<ShaderId, ShaderId> internalFallbacks = Map.of(blit_color_identical, blit_color_mismatched,
                                                                           blit_depth_identical, blit_depth_mismatched);

    private static class ShaderTypeListBuilder {
        final ObjectList<ShaderId> list = new ObjectArrayList<>();

        @Unmodifiable
        ObjectList<ShaderId> addMulti(String baseName, int count) {
            val list = new ObjectArrayList<ShaderId>();
            list.add(addSingle(baseName));
            for (var i = 1; i < count; i++) {
                list.add(addSingle(baseName + i));
            }
            return ObjectLists.unmodifiable(list);
        }

        ShaderId addSingle(String name) {
            val loc = ShaderId.of(name);
            list.add(loc);
            return loc;
        }

        @Unmodifiable
        ObjectList<ShaderId> build() {
            return ObjectLists.unmodifiable(list);
        }
    }
}
