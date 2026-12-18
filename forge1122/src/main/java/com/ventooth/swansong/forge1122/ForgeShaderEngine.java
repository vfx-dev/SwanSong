package com.ventooth.swansong.forge1122;

import com.ventooth.swansong.shader.ShaderEngine;
import com.ventooth.swansong.shader.StateGraph;

import static com.ventooth.swansong.shader.StateGraph.Node.*;

public final class ForgeShaderEngine extends ShaderEngine<ForgeShaderState> {
    private static final StateGraph.Order STAGE_ORDER = StateGraph.Order.frame()
            .edge(ShadowBegin, ShadowChunk0)
            .edge(ShadowChunk0, ShadowEntities0, ShadowChunk1)
            .edge(ShadowEntities0, ShadowEntities0, ShadowBlockEntities0)
            .edge(ShadowBlockEntities0, ShadowEntities0, ShadowChunk1)
            .edge(ShadowChunk1, ShadowEntities1, ShadowLast)
            .edge(ShadowEntities1, ShadowEntities1, ShadowBlockEntities1)
            .edge(ShadowBlockEntities1, ShadowEntities1, ShadowLast)
            .edge(RenderBegin, RenderSkyBasic, RenderClouds, RenderChunk0)
            .edge(RenderSkyBasic, RenderSkyBasic, RenderSkyTextured, RenderClouds, RenderChunk0)
            .edge(RenderSkyTextured, RenderSkyBasic, RenderSkyTextured, RenderClouds, RenderChunk0)
            .edge(RenderClouds, RenderChunk0, RenderLast)
            .edge(RenderChunk0, RenderWeatherEntities0, RenderSelectionBox, RenderBlockDamage)
            .edge(RenderWeatherEntities0, RenderEntities0)
            .edge(RenderEntities0, RenderBlockEntities0)
            .edge(RenderBlockEntities0, RenderWeatherEntities0, RenderSelectionBox, RenderBlockDamage)
            .edge(RenderSelectionBox, RenderBlockDamage)
            .edge(RenderBlockDamage, RenderParticlesLit)
            .edge(RenderParticlesLit, RenderParticles)
            .edge(RenderParticles, RenderWeather)
            .edge(RenderWeather, RenderHand0)
            .edge(RenderHand0, RenderChunk1)
            .edge(RenderChunk1, RenderWeatherEntities1, RenderClouds, RenderLast)
            .edge(RenderWeatherEntities1, RenderEntities1)
            .edge(RenderEntities1, RenderBlockEntities1)
            .edge(RenderBlockEntities1, RenderWeatherEntities1, RenderClouds, RenderLast);

    public ForgeShaderEngine() {
        super(new ForgeShaderState(), new ForgeHostRenderer(), new ForgeShadowPassRenderer(), STAGE_ORDER);
    }
}
