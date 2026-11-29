package com.ventooth.swansong.forge1122.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.ventooth.swansong.forge1122.Render;
import com.ventooth.swansong.shader.StateGraph.Stack;

import net.minecraft.client.gui.FontRenderer;

import org.spongepowered.asm.mixin.Mixin;

@Mixin(value = FontRenderer.class, priority = 1100)
public abstract class FontRendererMixin {
    @WrapMethod(method = "drawStringWithShadow")
    private int swansong$text(String text, float x, float y, int color, Operation<Integer> original) {
        Render.push(Stack.Text);
        try {
            return original.call(text, x, y, color);
        } finally {
            Render.pop(Stack.Text);
        }
    }

    @WrapMethod(method = "drawString(Ljava/lang/String;III)I")
    private int swansong$text(String text, int x, int y, int color, Operation<Integer> original) {
        Render.push(Stack.Text);
        try {
            return original.call(text, x, y, color);
        } finally {
            Render.pop(Stack.Text);
        }
    }

    @WrapMethod(method = "drawString(Ljava/lang/String;FFIZ)I")
    private int swansong$text(String text, float x, float y, int color, boolean dropShadow, Operation<Integer> original) {
        Render.push(Stack.Text);
        try {
            return original.call(text, x, y, color, dropShadow);
        } finally {
            Render.pop(Stack.Text);
        }
    }
}
