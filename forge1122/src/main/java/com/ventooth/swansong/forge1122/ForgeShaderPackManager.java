package com.ventooth.swansong.forge1122;

import com.ventooth.swansong.resources.ShaderPackManager;
import com.ventooth.swansong.resources.pack.ShaderPack;
import com.ventooth.swansong.shader.loader.config.PackLocalizer;

import java.nio.file.Path;

public final class ForgeShaderPackManager extends ShaderPackManager {
    public ForgeShaderPackManager(Path gameDir) {
        super(gameDir);
    }

    @Override
    protected boolean referencePackEnabled() {
        return SwanSongConfig.enableReferenceShaderPack;
    }

    @Override
    public PackLocalizer localizer(ShaderPack pack) {
        return new ForgePackLocalizer(pack);
    }

    @Override
    protected void onSettingsChanged() {
        SwanSongConfig.currentShaderPack = getCurrentShaderPackName();
        SwanSongConfig.save();
        SwanSongForge.ENGINE.scheduleShaderPackReload();
    }
}
