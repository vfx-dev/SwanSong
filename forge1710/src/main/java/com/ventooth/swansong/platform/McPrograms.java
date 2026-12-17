/*
 * Swansong
 *
 * Copyright 2025 Ven, FalsePattern
 *
 * This software is licensed under the Open Software License version
 * 3.0. The full text of this license can be found in https://opensource.org/licenses/OSL-3.0
 * or in the LICENSES directory which is distributed along with the software.
 */

package com.ventooth.swansong.platform;

import com.ventooth.swansong.api.SwanSongAttributes;
import com.ventooth.swansong.shader.GBufferKey;
import com.ventooth.swansong.shader.MCRenderStage;
import com.ventooth.swansong.shader.ShaderEngine;
import com.ventooth.swansong.shader.ShaderId;
import com.ventooth.swansong.shader.StateGraph;
import com.ventooth.swansong.todo.tess.DanglingWiresTess.AttribMapping;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.util.List;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class McPrograms {
    public static final GBufferKey INSTANCED = new GBufferKey(ShaderId.of("gbuffers_instanced"), GBufferKey.ENTITIES, false);
    public static final GBufferKey PORTAL = new GBufferKey(ShaderId.of("gbuffers_portal"), GBufferKey.BLOCK, false);

    static final List<GBufferKey> KEYS = List.of(INSTANCED, PORTAL);
    static final List<AttribMapping> ATTRIBS = List.of(
            new AttribMapping(SwanSongAttributes.Instanced.staticPosition, "inst_Position"),
            new AttribMapping(SwanSongAttributes.Instanced.staticTexture, "inst_Texture"),
            new AttribMapping(SwanSongAttributes.Instanced.staticColor, "inst_Color"),
            new AttribMapping(SwanSongAttributes.Instanced.staticEntityData, "inst_EntityData"),
            new AttribMapping(SwanSongAttributes.Instanced.staticNormal, "inst_Normal"),
            new AttribMapping(SwanSongAttributes.Instanced.staticTangent, "inst_Tangent"),
            new AttribMapping(SwanSongAttributes.Instanced.staticMidTexture, "inst_MidTexture"),
            new AttribMapping(SwanSongAttributes.Instanced.staticEdgeTexture, "inst_EdgeTexture"),
            new AttribMapping(SwanSongAttributes.Instanced.dynamicModelMat, "inst_ModelMat"),
            new AttribMapping(SwanSongAttributes.Instanced.dynamicBrightnessR, "inst_BrightnessR"),
            new AttribMapping(SwanSongAttributes.Instanced.dynamicBrightnessG, "inst_BrightnessG"),
            new AttribMapping(SwanSongAttributes.Instanced.dynamicBrightnessB, "inst_BrightnessB")
    );

    public static final StateGraph.Stack Instanced = new StateGraph.Stack("Instanced") {
        @Override
        protected void push(ShaderEngine<?> e, StateGraph.Node currentNode) {
            e.state().pushRenderStage();
            e.state().updateRenderStage(MCRenderStage.ENTITIES);
            pushShader(e);
            use(e, INSTANCED);
        }

        @Override
        protected void pop(ShaderEngine<?> e, StateGraph.Node currentNode) {
            e.state().popRenderStage();
            popShader(e);
        }
    };

    public static final StateGraph.Stack Portal = new StateGraph.Stack("Portal") {
        @Override
        protected void push(ShaderEngine<?> e, StateGraph.Node currentNode) {
            e.state().pushRenderStage();
            e.state().updateRenderStage(MCRenderStage.BLOCK_ENTITIES);
            if (currentNode.isRender) {
                pushShader(e);
                use(e, PORTAL);
            }
        }

        @Override
        protected void pop(ShaderEngine<?> e, StateGraph.Node currentNode) {
            e.state().popRenderStage();
            if (currentNode.isRender) {
                popShader(e);
            }
        }
    };
}
