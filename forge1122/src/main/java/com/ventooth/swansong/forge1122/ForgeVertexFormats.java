package com.ventooth.swansong.forge1122;

import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.client.renderer.vertex.VertexFormat;
import net.minecraft.client.renderer.vertex.VertexFormatElement;
import net.minecraft.client.renderer.vertex.VertexFormatElement.EnumType;
import net.minecraft.client.renderer.vertex.VertexFormatElement.EnumUsage;

public final class ForgeVertexFormats {
    public static final VertexFormat SHADER_BLOCK = new VertexFormat(DefaultVertexFormats.BLOCK)
            .addElement(new VertexFormatElement(0, EnumType.BYTE, EnumUsage.PADDING, 4))
            .addElement(new VertexFormatElement(0, EnumType.SHORT, EnumUsage.PADDING, 4))
            .addElement(new VertexFormatElement(0, EnumType.FLOAT, EnumUsage.PADDING, 2))
            .addElement(new VertexFormatElement(0, EnumType.BYTE, EnumUsage.PADDING, 4));

    private ForgeVertexFormats() {
    }
}
