/*
 * Swansong
 *
 * Copyright 2025 Ven, FalsePattern
 *
 * This software is licensed under the Open Software License version
 * 3.0. The full text of this license can be found in https://opensource.org/licenses/OSL-3.0
 * or in the LICENSES directory which is distributed along with the software.
 */

package com.ventooth.swansong.shader.preprocessor.macro;

import com.ventooth.swansong.shader.preprocessor.Option;
import com.ventooth.swansong.shader.preprocessor.TaggedLine;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

class MacroInterpreterTest {
    @Test
    void normalizesDirectiveWhitespace() {
        Assertions.assertEquals("#if defined A && defined B", MacroInterpreter.normalizeDirective("\t#if\tdefined A && defined B"));
        Assertions.assertEquals("#ifdef A", MacroInterpreter.normalizeDirective("#  ifdef \t A"));
        Assertions.assertEquals("#if0", MacroInterpreter.normalizeDirective("#if0"));
        Assertions.assertEquals("#endif", MacroInterpreter.normalizeDirective("#endif\t\t"));
        Assertions.assertEquals("#else", MacroInterpreter.normalizeDirective("# else"));
        Assertions.assertEquals("#if (1)", MacroInterpreter.normalizeDirective("# if(1)"));
    }

    @Test
    void tabSeparatedIfKeepsNesting() {
        var src = List.of("#ifdef FSH",
                          "#if\tdefined A",
                          "a",
                          "#endif",
                          "fsh",
                          "#endif",
                          "#ifdef VSH",
                          "vsh",
                          "#endif");
        var lines = tag(src);
        var result = MacroInterpreter.interpret(new Int2ObjectOpenHashMap<>(),
                                                lines,
                                                List.of("__INTERNAL__", "test"),
                                                Map.of("VSH", Option.Value.Bool.True),
                                                false);
        Assertions.assertEquals(List.of("vsh"), live(result));
    }

    @Test
    void spacedDefineIsVisibleToSpacedIfdef() {
        var lines = tag(List.of("# define A", "# ifdef A", "right", "# else", "wrong", "# endif"));
        var result = MacroInterpreter.interpret(Option.Define.find(lines, false),
                                                lines,
                                                List.of("__INTERNAL__", "test"),
                                                Map.of(),
                                                false);
        Assertions.assertEquals(List.of("# define A", "right"), live(result));
    }

    private static List<TaggedLine> tag(List<String> src) {
        var lines = new ArrayList<TaggedLine>();
        for (int i = 0; i < src.size(); i++) {
            var txt = src.get(i);
            lines.add(new TaggedLine(1, i + 1, txt, true, txt.startsWith("#") ? TaggedLine.Tag.Macro : TaggedLine.Tag.Standard));
        }
        return lines;
    }

    private static List<String> live(MacroInterpreter.Result result) {
        return result.code()
                     .stream()
                     .map(TaggedLine::text)
                     .filter(t -> !t.startsWith("//"))
                     .toList();
    }
}
