/*
 * Swansong
 *
 * Copyright 2025 Ven, FalsePattern
 *
 * This software is licensed under the Open Software License version
 * 3.0. The full text of this license can be found in https://opensource.org/licenses/OSL-3.0
 * or in the LICENSES directory which is distributed along with the software.
 */

package com.ventooth.swansong.shader.mappings;

import com.ventooth.swansong.resources.pack.ShaderPack;
import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import it.unimi.dsi.fastutil.ints.IntSet;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.val;
import org.apache.commons.lang3.StringUtils;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public class BlockIDRemapper {
    private static final String PROP_FILE_NAME = "block.properties";
    private static final int UNMAPPED = Integer.MIN_VALUE;

    private final @NotNull Long2IntOpenHashMap ids;

    public int remap(int id, int meta) {
        val outputId = ids.get(key(id, meta));
        return outputId == UNMAPPED ? id : outputId;
    }

    private static long key(int id, int meta) {
        return (long) meta << 32 | (id & 0xFFFFFFFFL);
    }

    public static @Nullable BlockIDRemapper createRemapper(@NotNull ShaderPack pack, BlockStateLookup lookup) {
        val path = pack.absolutize(null, PROP_FILE_NAME);
        try {
            if (!pack.has(path)) {
                return null;
            }
        } catch (IOException e) {
            return null;
        }

        val properties = new OrderedProperties();
        try (val input = pack.get(path)) {
            properties.load(input);
        } catch (IOException e) {
            return null;
        }
        return parse(properties, lookup);
    }

    static @Nullable BlockIDRemapper parse(Iterable<Map.Entry<String, String>> properties, BlockStateLookup lookup) {
        val ids = new Long2IntOpenHashMap();
        ids.defaultReturnValue(UNMAPPED);
        for (val prop : properties) {
            val key = prop.getKey();
            final int outputId;
            try {
                outputId = Integer.parseInt(key.startsWith("block.") ? key.substring("block.".length()) : key);
            } catch (NumberFormatException ignored) {
                continue;
            }
            for (val part : StringUtils.split(prop.getValue(), null)) {
                parsePattern(outputId, part, ids, lookup);
            }
        }
        // TODO: Figure out some kind of logging? Append to report probably.
        return ids.isEmpty() ? null : new BlockIDRemapper(ids);
    }

    private static void parsePattern(int outputId,
                                     @NotNull String pattern,
                                     Long2IntOpenHashMap ids,
                                     BlockStateLookup lookup) {
        val parts = StringUtils.split(pattern, ':');
        final String modId;
        final String block;
        final int filterStartOffset;
        if (parts.length >= 2 && isBlockName(parts[1])) {
            modId = parts[0];
            block = parts[1];
            filterStartOffset = 2;
        } else {
            modId = "minecraft";
            block = parts[0];
            filterStartOffset = 1;
        }
        if (block.isEmpty()) {
            //TODO log warning
            return;
        }
        val states = resolveBlockStates(modId, block, lookup);
        if (states == null) {
            //TODO log warning
            return;
        }

        IntSet metas = null;
        val properties = new HashMap<String, Set<String>>();
        for (int i = filterStartOffset; i < parts.length; i++) {
            val filter = parts[i];
            val eq = filter.indexOf('=');
            if (eq >= 0) {
                properties.put(filter.substring(0, eq), Set.copyOf(Arrays.asList(StringUtils.split(filter.substring(eq + 1), ','))));
                continue;
            }
            if (filter.isEmpty() || !Character.isDigit(filter.charAt(0))) {
                //TODO log warning
                return;
            }
            val list = IntParsingUtils.parseUnsignedIntMulti(filter);
            if (list == null) {
                //TODO log warning
                return;
            }
            if (metas == null) {
                metas = new IntOpenHashSet();
            }
            metas.addAll(list);
        }

        for (val state : states) {
            if (matches(state, metas, properties)) {
                val key = key(state.id(), state.meta());
                if (!ids.containsKey(key)) {
                    ids.put(key, outputId);
                }
            }
        }
    }

    private static boolean matches(BlockStateInfo state, @Nullable IntSet metas, Map<String, Set<String>> properties) {
        if (metas != null && !metas.contains(state.meta())) {
            return false;
        }
        for (val property : properties.entrySet()) {
            val value = state.properties().get(property.getKey());
            if (value == null || !property.getValue().contains(value)) {
                return false;
            }
        }
        return true;
    }

    private static boolean isBlockName(@NotNull String str) {
        return !str.isEmpty() && !Character.isDigit(str.charAt(0)) && !str.contains("=");
    }

    private static @Nullable List<BlockStateInfo> resolveBlockStates(@NotNull String modId,
                                                                     @NotNull String blockName,
                                                                     BlockStateLookup lookup) {
        if (!Character.isDigit(blockName.charAt(0))) {
            return lookup.findBlockStates(modId, blockName);
        }
        val ids = IntParsingUtils.parseUnsignedIntMulti(blockName);
        if (ids == null) {
            return null;
        }
        val states = new ArrayList<BlockStateInfo>();
        for (int i = 0; i < ids.size(); i++) {
            states.addAll(lookup.findBlockStates(ids.getInt(i)));
        }
        return states;
    }
}
