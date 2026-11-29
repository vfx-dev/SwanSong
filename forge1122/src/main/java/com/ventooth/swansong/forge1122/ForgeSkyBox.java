package com.ventooth.swansong.forge1122;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;

public final class ForgeSkyBox {
    private ForgeSkyBox() {
    }

    public static void preSkyList() {
        var state = SwanSongForge.ENGINE.state();
        state.setUpPosition();
        var fogColor = state.fogColor();
        GlStateManager.color((float) fogColor.x(), (float) fogColor.y(), (float) fogColor.z(), 1F);
        double farDistance = Minecraft.getMinecraft().gameSettings.renderDistanceChunks * 16;
        double xzq = farDistance * 0.9238;
        double xzp = farDistance * 0.3826;
        double xzn = -xzp;
        double xzm = -xzq;
        double top = 16f;
        double bot = -state.camPos().y();
        var tessellator = Tessellator.getInstance();
        var buffer = tessellator.getBuffer();
        buffer.begin(7, DefaultVertexFormats.POSITION);
        buffer.pos(xzn, bot, xzm).endVertex();
        buffer.pos(xzn, top, xzm).endVertex();
        buffer.pos(xzm, top, xzn).endVertex();
        buffer.pos(xzm, bot, xzn).endVertex();
        buffer.pos(xzm, bot, xzn).endVertex();
        buffer.pos(xzm, top, xzn).endVertex();
        buffer.pos(xzm, top, xzp).endVertex();
        buffer.pos(xzm, bot, xzp).endVertex();
        buffer.pos(xzm, bot, xzp).endVertex();
        buffer.pos(xzm, top, xzp).endVertex();
        buffer.pos(xzn, top, xzp).endVertex();
        buffer.pos(xzn, bot, xzp).endVertex();
        buffer.pos(xzn, bot, xzp).endVertex();
        buffer.pos(xzn, top, xzp).endVertex();
        buffer.pos(xzp, top, xzq).endVertex();
        buffer.pos(xzp, bot, xzq).endVertex();
        buffer.pos(xzp, bot, xzq).endVertex();
        buffer.pos(xzp, top, xzq).endVertex();
        buffer.pos(xzq, top, xzp).endVertex();
        buffer.pos(xzq, bot, xzp).endVertex();
        buffer.pos(xzq, bot, xzp).endVertex();
        buffer.pos(xzq, top, xzp).endVertex();
        buffer.pos(xzq, top, xzn).endVertex();
        buffer.pos(xzq, bot, xzn).endVertex();
        buffer.pos(xzq, bot, xzn).endVertex();
        buffer.pos(xzq, top, xzn).endVertex();
        buffer.pos(xzp, top, xzm).endVertex();
        buffer.pos(xzp, bot, xzm).endVertex();
        buffer.pos(xzp, bot, xzm).endVertex();
        buffer.pos(xzp, top, xzm).endVertex();
        buffer.pos(xzn, top, xzm).endVertex();
        buffer.pos(xzn, bot, xzm).endVertex();
        tessellator.draw();
        var skyColor = state.skyColor();
        GlStateManager.color((float) skyColor.x(), (float) skyColor.y(), (float) skyColor.z(), 1F);
    }
}
