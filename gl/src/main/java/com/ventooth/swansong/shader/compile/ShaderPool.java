/*
 * Swansong
 *
 * Copyright 2025 Ven, FalsePattern
 *
 * This software is licensed under the Open Software License version
 * 3.0. The full text of this license can be found in https://opensource.org/licenses/OSL-3.0
 * or in the LICENSES directory which is distributed along with the software.
 */

package com.ventooth.swansong.shader.compile;

import com.ventooth.swansong.shader.ShaderId;

import it.unimi.dsi.fastutil.objects.Object2ObjectMap;
import it.unimi.dsi.fastutil.objects.Object2ObjectMaps;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectOpenHashSet;
import it.unimi.dsi.fastutil.objects.ObjectSet;
import lombok.RequiredArgsConstructor;
import lombok.val;
import org.jetbrains.annotations.Nullable;

import java.util.Map;

@RequiredArgsConstructor
public class ShaderPool implements IShaderPool {
    private final Map<ShaderId, ShaderId> fallbacks;
    private volatile Object2ObjectMap<ShaderId, CompiledProgram> programs = new Object2ObjectOpenHashMap<>();
    private volatile ObjectSet<ShaderId> borrowed = new ObjectOpenHashSet<>();
    private volatile boolean dead = false;
    private volatile ObjectSet<String> disabled;

    public synchronized void insertShader(ShaderId loc, CompiledProgram program) {
        if (dead) {
            throw new IllegalStateException("Shader pool was deinitialized!");
        }
        val wasBorrowed = borrowed.remove(loc);
        val old = programs.put(loc, program);
        if (old != null && !wasBorrowed) {
            old.program()
               .glDeleteProgram();
        }
    }

    @Override
    public synchronized @Nullable CompiledProgram borrowShader(ShaderId loc, boolean essential) {
        if (dead) {
            throw new IllegalStateException("Shader pool was deinitialized!");
        }
        var shader = programs.get(loc);
        if (shader == null) {
            return null;
        }

        if (disabled != null) {
            if (isDisabled(shader.path())) {
                val fallback = fallbacks.get(loc);
                return fallback == null ? null : borrowShader(fallback, essential);
            }
            val source = shader.actualShaderType();
            if (!source.equals(loc)) {
                val sourceShader = programs.get(source);
                if (sourceShader != null && isDisabled(sourceShader.path())) {
                    return borrowShader(source, essential);
                }
            }
        }
        borrowed.add(loc);
        return shader;
    }

    private boolean isDisabled(String path) {
        return disabled.contains(path) || disabled.contains(path.substring(path.lastIndexOf('/') + 1));
    }

    public synchronized void setDisabled(ObjectSet<String> disabled) {
        this.disabled = disabled;
    }

    @Override
    public synchronized void close() {
        if (dead) {
            return;
        }
        dead = true;
        Object2ObjectMaps.fastForEach(programs, entry -> {
            if (borrowed.contains(entry.getKey())) {
                return;
            }
            entry.getValue()
                 .program()
                 .glDeleteProgram();
        });
        programs = null;
        borrowed = null;
        disabled = null;
    }
}
