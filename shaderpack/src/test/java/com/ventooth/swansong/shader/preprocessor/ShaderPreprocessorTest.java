/*
 * Swansong
 *
 * Copyright 2025 Ven, FalsePattern
 *
 * This software is licensed under the Open Software License version
 * 3.0. The full text of this license can be found in https://opensource.org/licenses/OSL-3.0
 * or in the LICENSES directory which is distributed along with the software.
 */

package com.ventooth.swansong.shader.preprocessor;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

class ShaderPreprocessorTest {
    @Test
    void lineCommentHidesBlockComment() {
        var code = preprocess("void main() {\n    // else /*if (mat < 10014)*/ { //\n    // }\n}\n");

        Assertions.assertFalse(code.contains("{ //"), code);
        Assertions.assertFalse(code.contains("10014"), code);
    }

    @Test
    void blockCommentHidesLineComment() {
        var code = preprocess("void main() { /* // */ float a; /* b */ float c; }\n");

        Assertions.assertTrue(code.contains("float a;"), code);
        Assertions.assertTrue(code.contains("float c; }"), code);
    }

    private static String preprocess(String source) {
        var pack = new FSProvider() {
            @Override
            public InputStream get(String path) {
                return new ByteArrayInputStream(("#version 120\n" + source).getBytes(StandardCharsets.UTF_8));
            }

            @Override
            public boolean has(String path) {
                return true;
            }
        };
        return new ShaderPreprocessor(pack).getString("test.fsh", true, stage1 -> {}, stage2 -> {});
    }
}
