/*
 * Swansong
 *
 * Copyright 2025 Ven, FalsePattern
 *
 * This software is licensed under the Open Software License version
 * 3.0. The full text of this license can be found in https://opensource.org/licenses/OSL-3.0
 * or in the LICENSES directory which is distributed along with the software.
 */

package com.ventooth.swansong.shader.preprocessor.util;

import com.ventooth.swansong.shader.preprocessor.FSProvider;
import com.ventooth.swansong.shader.preprocessor.TaggedLine;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Map;

class RecursiveIncluderTest {
    @Test
    void spacedIncludeIsResolved() {
        var files = Map.of("/main", "# include \"lib\"\n\t#\tinclude \"lib2\"\n", "/lib", "LIB\n", "/lib2", "LIB2\n");
        var includer = new RecursiveIncluder(new FSProvider() {
            @Override
            public InputStream get(String path) {
                return new ByteArrayInputStream(files.get(path).getBytes(StandardCharsets.UTF_8));
            }

            @Override
            public boolean has(String path) {
                return files.containsKey(path);
            }
        });
        Assertions.assertTrue(includer.read("main"));
        var text = includer.lines().stream().map(TaggedLine::text).toList();
        Assertions.assertTrue(text.contains("LIB"), text.toString());
        Assertions.assertTrue(text.contains("LIB2"), text.toString());
        Assertions.assertTrue(text.stream().noneMatch(t -> t.contains("include")), text.toString());
    }
}
