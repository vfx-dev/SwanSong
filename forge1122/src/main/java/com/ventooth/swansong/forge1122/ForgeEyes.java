package com.ventooth.swansong.forge1122;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.ventooth.swansong.shader.StateGraph.Stack;

import net.minecraft.client.renderer.GlStateManager;

import org.lwjgl.opengl.GL11;

public final class ForgeEyes {
    private ForgeEyes() {
    }

    public static void wrap(Runnable body) {
        if (Render.isManaged()) {
            if (Render.isShadowPass()) {
                return;
            }
            Render.push(Stack.SpiderEyes);
        }
        try {
            body.run();
        } finally {
            if (Render.isManaged()) {
                GlStateManager.alphaFunc(GL11.GL_GREATER, 0.1F);
            }
            Render.pop(Stack.SpiderEyes);
        }
    }

    public static void alphaTest(Operation<Void> original) {
        if (Render.isManaged()) {
            GlStateManager.enableAlpha();
            GlStateManager.alphaFunc(GL11.GL_GREATER, 0F);
        } else {
            original.call();
        }
    }

    public static void blend(GlStateManager.SourceFactor src, GlStateManager.DestFactor dst, Operation<Void> original) {
        if (Render.isManaged()) {
            original.call(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
        } else {
            original.call(src, dst);
        }
    }
}
