package com.ventooth.swansong.forge1122;

import com.ventooth.swansong.resources.ShaderPackManager;

import net.minecraftforge.common.config.Config;
import net.minecraftforge.common.config.ConfigManager;

@Config(modid = "swansong",
        category = "shaders")
public final class SwanSongConfig {
    public static String currentShaderPack = ShaderPackManager.DISABLED_SHADER_PACK_NAME;

    public static boolean enableReferenceShaderPack = false;

    @Config.RangeDouble(min = 0.5, max = 2)
    public static double renderQuality = 1;

    @Config.RangeDouble(min = 0.5, max = 2)
    public static double shadowQuality = 1;

    @Config.RangeDouble(min = 0.5, max = 2)
    public static double handDepth = 1;

    public static boolean allowDepthOfField = false;

    private SwanSongConfig() {
    }

    public static void save() {
        ConfigManager.sync("swansong", Config.Type.INSTANCE);
    }
}
