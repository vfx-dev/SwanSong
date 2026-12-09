package com.ventooth.swansong.shader.loader;

import com.ventooth.swansong.shader.preprocessor.ShaderPreprocessor;
import it.unimi.dsi.fastutil.ints.IntList;
import java.util.regex.Pattern;

/** Legacy GLSL can write several draw buffers without an explicit DRAWBUFFERS directive. */
final class LegacyRenderTargets {
    private static final Pattern COMMENTS = Pattern.compile("/\\*.*?\\*/|//[^\\r\\n]*", Pattern.DOTALL);
    private static final Pattern OUTPUT = Pattern.compile("\\bgl_FragData\\s*\\[\\s*([0-7])\\s*\\]");

    private LegacyRenderTargets() {}

    static IntList resolve(IntList explicit, ShaderPreprocessor.PreprocessorStage2Suspend frag) {
        if (explicit != null || frag == null) return explicit;
        int[] targets = infer(frag.getString());
        return targets == null ? null : IntList.of(targets);
    }

    static int[] infer(String source) {
        if (source == null || !source.contains("gl_FragData")) return null;
        var output = OUTPUT.matcher(COMMENTS.matcher(source).replaceAll(""));
        int max = 0;
        while (output.find()) max = Math.max(max, output.group(1).charAt(0) - '0');
        if (max == 0) return null;
        int[] targets = new int[max + 1];
        for (int i = 0; i <= max; i++) targets[i] = i;
        return targets;
    }
}
