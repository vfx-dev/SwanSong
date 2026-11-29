package com.ventooth.swansong.forge1122;

import com.ventooth.swansong.shader.StateGraph.Stack;

import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.texture.DynamicTexture;

public final class Render {
    private static DynamicTexture whiteTexture;

    private Render() {
    }

    public static boolean isManaged() {
        return SwanSongForge.ENGINE.graph().isManaged();
    }

    public static boolean isShadowPass() {
        return SwanSongForge.ENGINE.graph().isShadowPass();
    }

    public static void push(Stack stack) {
        if (isManaged()) {
            SwanSongForge.ENGINE.graph().push(stack);
        }
    }

    public static void pop(Stack stack) {
        if (isManaged()) {
            SwanSongForge.ENGINE.graph().pop(stack);
        }
    }

    public static void resetEntityColor() {
        SwanSongForge.ENGINE.state().resetEntityColor();
    }

    public static void bindWhiteTexture() {
        if (whiteTexture == null) {
            whiteTexture = new DynamicTexture(1, 1);
            whiteTexture.getTextureData()[0] = -1;
            whiteTexture.updateDynamicTexture();
        }
        GlStateManager.bindTexture(whiteTexture.getGlTextureId());
    }

    public static void fullBrightLightmap() {
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240F, 240F);
    }
}
