package com.ventooth.swansong.forge1122;

import com.ventooth.swansong.resources.pack.ShaderPack;
import com.ventooth.swansong.shader.loader.config.LangPackLocalizer;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.I18n;

import java.util.List;

public final class ForgePackLocalizer extends LangPackLocalizer {
    public ForgePackLocalizer(ShaderPack pack) {
        super(pack,
              Minecraft.getMinecraft()
                       .getLanguageManager()
                       .getCurrentLanguage()
                       .getLanguageCode());
    }

    @Override
    public String modText(String key, Object... args) {
        return I18n.format(key, args);
    }

    @Override
    public List<String> wrapToWidth(String line, int maxWidthPx) {
        return Minecraft.getMinecraft().fontRenderer.listFormattedStringToWidth(line, maxWidthPx);
    }
}
