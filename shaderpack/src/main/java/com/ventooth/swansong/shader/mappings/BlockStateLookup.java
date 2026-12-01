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

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public interface BlockStateLookup {
    default List<BlockStateInfo> findBlockStates(String modId, String blockName) {
        return List.of();
    }

    default List<BlockStateInfo> findBlockStates(int blockId) {
        var states = new ArrayList<BlockStateInfo>(16);
        for (int meta = 0; meta < 16; meta++) {
            states.add(new BlockStateInfo(blockId, meta, Map.of()));
        }
        return states;
    }
}
