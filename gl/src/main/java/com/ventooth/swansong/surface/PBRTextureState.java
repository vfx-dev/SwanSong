/*
 * Swansong
 *
 * Copyright 2025 Ven, FalsePattern
 *
 * This software is licensed under the Open Software License version
 * 3.0. The full text of this license can be found in https://opensource.org/licenses/OSL-3.0
 * or in the LICENSES directory which is distributed along with the software.
 */
package com.ventooth.swansong.surface;

import com.ventooth.swansong.Share;
import lombok.val;
import org.apache.logging.log4j.Logger;
import org.jetbrains.annotations.Nullable;

public final class PBRTextureState {
    private static final Logger log = Share.getLogger();

    private @Nullable String base;
    private @Nullable TextureMeta meta;
    private int width = -1;
    private int height = -1;
    private boolean atlas;
    private @Nullable PBRTexture2D.Bundle maps;

    public void init(String base, int width, int height, boolean blur, boolean clamp, boolean atlas) {
        reset("On Re-Init");
        this.base = base;
        this.meta = new TextureMeta(blur, clamp);
        this.width = width;
        this.height = height;
        this.atlas = atlas;
        log.debug("Initial load: {}", this);
    }

    public void reset(String reason) {
        if (maps != null) {
            val norm = maps.norm();
            if (norm != null) {
                norm.deinit();
            }
            val spec = maps.spec();
            if (spec != null) {
                spec.deinit();
            }
            log.debug("Deinit PBR {}: {}, (norm={}, spec={})",
                      reason,
                      maps.base(),
                      norm == null ? null : norm.loc(),
                      spec == null ? null : spec.loc());
        }
        base = null;
        meta = null;
        width = -1;
        height = -1;
        atlas = false;
        maps = null;
    }

    public boolean isValid() {
        return base != null && meta != null && width > 0 && height > 0;
    }

    public String base() {
        assert base != null : "Not loaded";
        return base;
    }

    public TextureMeta meta() {
        assert meta != null : "Not loaded";
        return meta;
    }

    public int width() {
        return width;
    }

    public int height() {
        return height;
    }

    public boolean atlas() {
        return atlas;
    }

    public @Nullable PBRTexture2D.Bundle maps() {
        return maps;
    }

    public void maps(@Nullable PBRTexture2D.Bundle maps) {
        this.maps = maps;
    }

    @Override
    public String toString() {
        if (!isValid()) {
            return "!UNKNOWN!";
        }
        return "base=[" + base + "] size=[" + width + 'x' + height + "] [blur=" + meta.blur() + ",clamp=" + meta.clamp() + ']';
    }
}
