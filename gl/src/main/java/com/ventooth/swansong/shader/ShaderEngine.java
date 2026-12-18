/*
 * Swansong
 *
 * Copyright 2025 Ven, FalsePattern
 *
 * This software is licensed under the Open Software License version
 * 3.0. The full text of this license can be found in https://opensource.org/licenses/OSL-3.0
 * or in the LICENSES directory which is distributed along with the software.
 */

package com.ventooth.swansong.shader;

import com.ventooth.swansong.gl.LwjglCompat;
import com.ventooth.swansong.EnvInfo;
import com.ventooth.swansong.Share;
import com.ventooth.swansong.debug.DebugMarker;
import com.ventooth.swansong.debug.GLDebugGroups;
import com.ventooth.swansong.debug.GLSimpleDebug;
import com.ventooth.swansong.gl.GLSampler;
import com.ventooth.swansong.resources.ShaderPackManager;
import com.ventooth.swansong.resources.pack.DimensionInfo;
import com.ventooth.swansong.shader.StateGraph.Node;
import com.ventooth.swansong.shader.compile.AttribMapping;
import com.ventooth.swansong.shader.config.ConfigEntry;
import com.ventooth.swansong.shader.loader.config.PackLocalizer;
import com.ventooth.swansong.shader.shaderobjects.CompositeShader;
import com.ventooth.swansong.shader.shaderobjects.GBufferShader;
import com.ventooth.swansong.shader.shaderobjects.ManagedShader;
import com.ventooth.swansong.shader.shaderobjects.ShadowShader;
import com.ventooth.swansong.shader.texbuf.CompositePipeline;
import com.ventooth.swansong.surface.CustomTexture2D;
import com.ventooth.swansong.surface.CustomTexture;
import com.ventooth.swansong.surface.Framebuffer;
import com.ventooth.swansong.surface.HFNoiseTexture2D;
import com.ventooth.swansong.surface.PBRLoader;
import com.ventooth.swansong.surface.PBRTextureState;
import com.ventooth.swansong.surface.Texture2D;
import com.ventooth.swansong.todo.tess.DanglingWiresTess;
import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectMaps;
import it.unimi.dsi.fastutil.objects.AbstractObjectList;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import it.unimi.dsi.fastutil.objects.ObjectList;
import it.unimi.dsi.fastutil.objects.ObjectLists;
import lombok.val;
import org.apache.logging.log4j.Logger;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4d;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL30;
import org.lwjgl.opengl.GL33;

import java.nio.DoubleBuffer;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

// [ShaderType] -> Had a resource location, and can create a Managed Program
// Provided defaults are: composite-style and gbuffers-style

// [ManagedShader] -> Is created by a ShaderType, generally contains references to the OpenGL handles.
// Also manages the uniforms and framebuffer attachments relevant to itself.

// [GLShader/GLProgram] -> Containers for OpenGL handles
// Loose, open, no magic or implicit behaviour, simple wrappers on top of the opengl functions

// TODO: [VEN_PLS_REVIEW] is init/reload/deinit the right lifecycle?
public abstract class ShaderEngine<STATE extends ShaderState> {
    public static final boolean DO_GRAPH_LOG = false;
    public static final Logger log = Share.getLogger();

    final ShaderEntityData shaderData = ShaderEntityData.get();

    private final Matrix4d tempMat4 = new Matrix4d();
    private final DoubleBuffer tempDoubleBuffer = BufferUtils.createDoubleBuffer(16);

    @Nullable FixedEngineState fixed;

    protected final STATE state;
    protected final HostRenderer host;
    protected final ShadowPassRenderer shadowPass;

    /// runtime varying state

    // TODO: [CUSTOM_TEX] Do we want to keep it loose like this?
    private final Map<String, java.util.List<CustomTexture>> customTextures = new java.util.HashMap<>();
    private Map<CompositeTextureData, Texture2D> compositeCustomTex = Collections.emptyMap();
    private Map<CompositeTextureData, Texture2D> deferredCustomTex = Collections.emptyMap();

    // TODO: [CUSTOM_TEX] Do we bundle this with the custom textures?
    private Texture2D noiseTex;
    private Texture2D defaultNormals;
    private Texture2D defaultSpecular;
    private final PBRLoader pbrLoader;

    private DrawBuffers buffers;
    private Set<CompositeTextureData> sampledTextures = EnumSet.noneOf(CompositeTextureData.class);

    private @Nullable CompositePipeline deferredPipeline;
    private @Nullable CompositePipeline compositePipeline;
    private @Nullable CompositePipeline finalPipeline;
    private Framebuffer mcFramebuffer;
    private Texture2D mcTexture;
    private @Nullable GLSampler blitSrcSampler;

    private final AbstractObjectList<ManagedShader> shaderStack = new ObjectArrayList<>();

    /**
     * Currently only valid for Lifecycle events, prefer use of {@link ShaderEngine#isInitializedImpl}
     */
    private boolean shaderPackLoaded = false;

    private boolean needsFramebufferResize;
    private boolean needsShaderPackReload;
    private @Nullable DimensionInfo lastDimension;

    private boolean useShaderLocked = false;
    private int shaderSwitches = 0;
    private int prevFrameShaderSwitches = 0;
    private final List<Node> graphLog = new ArrayList<>();

    private final StateGraph graph;
    private final ShadersCompositeMesh compositeMesh = new ShadersCompositeMesh();

    protected ShaderEngine(STATE state, HostRenderer host, ShadowPassRenderer shadowPass, StateGraph.Order stageOrder) {
        this.state = state;
        this.host = host;
        this.pbrLoader = new PBRLoader(host);
        this.shadowPass = shadowPass;
        this.graph = new StateGraph(this, stageOrder);
    }

    public STATE state() {
        return state;
    }

    public PBRLoader pbr() {
        return pbrLoader;
    }

    public HostRenderer host() {
        return host;
    }

    public ShadersCompositeMesh compositeMesh() {
        return compositeMesh;
    }

    public StateGraph graph() {
        return graph;
    }

    public ShaderPackManager shaderPacks() {
        return host.shaderPacks();
    }

    /**
     * {@return the gbuffer programs to load} Override to add programs to {@link GBufferKey#BUILTIN}.
     */
    protected List<GBufferKey> gBufferKeys() {
        return GBufferKey.BUILTIN;
    }

    /**
     * {@return the vertex attribute locations bound when compiling programs}
     */
    protected List<AttribMapping> vertexAttribs() {
        return DanglingWiresTess.attribs;
    }

    public Logger log() {
        return log;
    }

    public boolean doGraphLog() {
        return DO_GRAPH_LOG;
    }

    public List<Node> graphLog() {
        return graphLog;
    }

    public int prevFrameShaderSwitches() {
        return prevFrameShaderSwitches;
    }

    public PackLocalizer locale() {
        return fixed == null ? null : fixed.locale;
    }

    public ConfigEntry.RootScreen configScreen() {
        return fixed == null ? null : fixed.configScreen;
    }

    public boolean isInitializedImpl() {
        return fixed != null;
    }

    public boolean hasProgram(GBufferKey key) {
        if (fixed == null) {
            return false;
        }
        val program = fixed.manager.get(key);
        return program != null && !program.isFallback();
    }

    public boolean shadowPassExists() {
        if (fixed == null) {
            return false;
        } else {
            return fixed.shadow != null;
        }
    }

    void renderHand() {
        sampleCenterDepth();
        DebugMarker.GENERIC.insert("PRE_COPY_DEPTH_2");
        copyDepth(buffers.depthTex2, CompositeTextureData.depthtex2);
        DebugMarker.GENERIC.insert("POST_COPY_DEPTH_2");

        if (!state.isHeldItemTranslucent()) {
            if (host.isHandVisible()) {
                renderHand(false);
            }
        }

        DebugMarker.GENERIC.insert("PRE_COPY_DEPTH_0");
        copyDepth(buffers.depthTex0, CompositeTextureData.depthtex0);
        DebugMarker.GENERIC.insert("POST_COPY_DEPTH_0");

        DebugMarker.GENERIC.insert("PRE_COPY_DEPTH_1");
        copyDepth(buffers.depthTex1, CompositeTextureData.depthtex1);
        DebugMarker.GENERIC.insert("POST_COPY_DEPTH_1");
    }

    private void sampleCenterDepth() {
        assert fixed != null : "Not Initialized";

        if (fixed.depthSampler != null) {
            buffers.tempDepth.bindRead();

            // TODO: .attachToFramebufferDepth() only attaches directly to a FB, here we use the READ binding ONLY!
            GL30.glFramebufferTexture2D(GL30.GL_READ_FRAMEBUFFER,
                                        GL30.GL_DEPTH_ATTACHMENT,
                                        GL11.GL_TEXTURE_2D,
                                        buffers.gDepthTex.glName(),
                                        0);

            val viewSize = state.viewSize();
            val centerX = viewSize.x() / 2;
            val centerY = viewSize.y() / 2;
            fixed.depthSampler.scheduleSample(centerX, centerY);

            GL30.glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, 0);
        }
    }

    public void beginRenderAllPre() {
        if (isInitializedImpl()) {
            return;
        }
        if (!needsShaderPackReload) {
            return;
        }
        doShaderPackReload();
    }

    public void beginRenderAll() {
        needsFramebufferResize = state.updateViewSize(host.renderQuality());
        val dimension = host.currentDimension();
        if (fixed != null && dimension != null && !dimension.equals(lastDimension)) {
            lastDimension = dimension;
            if (!Objects.equals(fixed.pack.getWorldSpecialization(dimension), fixed.pack.getWorldSpecialization(fixed.dimension))) {
                needsShaderPackReload = true;
            }
        }
        if (needsShaderPackReload) {
            if (!doShaderPackReload()) {
                return;
            }
        } else if (needsFramebufferResize) {
            doFramebufferResize();
        }
        needsShaderPackReload = false;
        needsFramebufferResize = false;

        assert fixed != null : "Not Initialized";
        prevFrameShaderSwitches = shaderSwitches;
        if (DO_GRAPH_LOG) {
            graphLog.clear();
            graphLog.addAll(graph.graphLog);
            graph.graphLog.clear();
        }
        shaderSwitches = 0;

        use(null);
        mcFramebuffer.bind();
    }

    public void endRenderAll() {

    }

    private void alphaClear() {
        GL11.glPushAttrib(GL11.GL_ALL_ATTRIB_BITS);

        GL11.glColorMask(false, false, false, true);
        GL11.glClearColor(1F, 1F, 1F, 1F);
        GL11.glClear(GL11.GL_COLOR_BUFFER_BIT);

        GL11.glPopAttrib();
    }

    private void renderHand(boolean isTranslucent) {
        assert fixed != null : "Not Initialized";

        val partialTick = state.getSubTick();
        val anaglyph = host.anaglyphOffset();
        val anaglyphField = host.anaglyphField();

        // Some weird state is leaked somewhere in the pipeline, and this ensures we're working with the base value
        host.resetLightmapCoords();
        GL11.glPushAttrib(GL11.GL_ALL_ATTRIB_BITS);

        GL11.glMatrixMode(GL11.GL_PROJECTION);
        GL11.glPushMatrix();

        // TODO: [VEN_PLS_REVIEW] should HandDepth scale the hand projection like this?
        val handDepth = host.handDepth();

        {
            val fov = Math.toRadians(host.fieldOfView(partialTick));
            val aspect = state.aspectRatio();
            val near = 0.05;
            val far = host.farPlaneDistance() * 2;
            tempDoubleBuffer.clear();
            tempMat4.scaling(1, 1, handDepth);
            if (anaglyph != 0) {
                tempMat4.translate((float) (-(anaglyphField * 2 - 1) * 0.07f * anaglyph), 0, 0);
            }
            tempMat4.perspective(fov, aspect, near, far);
            tempMat4.get(tempDoubleBuffer);
            LwjglCompat.glLoadMatrix(tempDoubleBuffer);
        }

        GL11.glMatrixMode(GL11.GL_MODELVIEW);
        GL11.glPushMatrix();
        GL11.glLoadIdentity();

        if (anaglyph != 0) {
            GL11.glTranslatef((float) ((anaglyphField * 2 - 1) * 0.1f * anaglyph), 0, 0);
        }

        host.applyCameraEffects(partialTick);

        val lastShader = fixed.manager.current();

        if (isTranslucent) {
            state.updateRenderStage(MCRenderStage.HAND_TRANSLUCENT);
            use(fixed.manager.get(GBufferKey.HAND_WATER));
        } else {
            state.updateRenderStage(MCRenderStage.HAND_SOLID);
            use(fixed.manager.get(GBufferKey.HAND));
        }

        GL11.glDepthMask(true);

        host.renderFirstPersonItem(partialTick);

        use(lastShader);

        GL11.glMatrixMode(GL11.GL_MODELVIEW);
        GL11.glPopMatrix();

        GL11.glMatrixMode(GL11.GL_PROJECTION);
        GL11.glPopMatrix();

        GL11.glPopAttrib();
        GL13.glActiveTexture(GL13.GL_TEXTURE0);
        host.invalidateTextureBindings();

        state.updateRenderStage(MCRenderStage.NONE);
    }

    private void captureLastDepth() {
        if (state.isHeldItemTranslucent()) {
            if (host.isHandVisible()) {
                renderHand(true);
            }
        }

        DebugMarker.GENERIC.insert("PRE_COPY_DEPTH_0");

        copyDepth(buffers.depthTex0, CompositeTextureData.depthtex0);

        DebugMarker.GENERIC.insert("POST_COPY_DEPTH_0");
    }

    private void renderComposite() {
        assert fixed != null : "Not Initialized";
        if (compositePipeline != null) {
            GLDebugGroups.RENDER_COMPOSITE.push();
            compositePipeline.run();
            GLDebugGroups.RENDER_COMPOSITE.pop();
        }
    }

    private void renderFinal() {
        assert fixed != null : "Not Initialized";
        val anaglyph = host.anaglyphOffset();

        if (finalPipeline != null) {
            // Actual shader pass doing it
            finalPipeline.run();
        } else {
            // Our poor blit...

            val src = buffers.gColor.get(CompositeTextureData.colortex0);
            val dst = mcTexture;

            if (Texture2D.sizeEquals(src, dst)) {
                use(fixed.manager.blit_color_identical);
            } else {
                use(fixed.manager.blit_color_mismatched);
            }
            // I'm paranoid.
            host.bindMainFramebuffer(false);

            GL13.glActiveTexture(GL13.GL_TEXTURE0 + CompositeTextureData.blitsrc.gpuIndex());
            src.bind();
            GL13.glActiveTexture(GL13.GL_TEXTURE0);
            host.invalidateTextureBindings();

            if (anaglyph != 0) {
                compositeMesh.drawWithAnaglyphField(host.anaglyphField());
            } else {
                compositeMesh.drawWithColor();
            }
            if (DebugMarker.isEnabled()) {
                DebugMarker.TEXTURE_COLOR_BLIT.insertFormat("{0} -> {1}", src.name(), mcTexture.name());
            }
        }
    }

    /**
     * Called once during initialization
     */
    public void firstInit() {
        if (fixed != null) {
            throw new IllegalStateException("First init called twice!");
        }

        log.info("Initializing for the very first time...");
        try {
            state.updateViewSize(host.renderQuality());
            doShaderPackReload();
        } catch (RuntimeException | Error e) {
            log.fatal("Failed to initialize: ", e);
            throw e;
        }
        log.info("Successful Init");
    }

    /**
     * Called to reload the shader
     */
    public void scheduleShaderPackReload() {
        log.debug("Scheduled ShaderPack Reload");
        needsShaderPackReload = true;
    }

    /**
     * Called any time the window resizes
     */
    public void scheduleFramebufferResize() {
        assert fixed != null : "Not Initialized";
        log.debug("Scheduled Framebuffer Resize");
        needsFramebufferResize = true;
    }

    // TODO: [VEN_PLS_REVIEW] does reload still clean up everything after the refactor?
    private boolean doShaderPackReload() {
        host.onLifecycle(HostRenderer.Lifecycle.RELOAD_SCHEDULED);

        deinit();
        if (ShaderPackManager.DISABLED_SHADER_PACK_NAME.equals(host.shaderPacks()
                                                                .getCurrentShaderPackName())) {
            // Resets the vanilla renderers, important as the baked geometry may have invalid blockids
            reloadMinecraftRenderersSafe();
            needsShaderPackReload = false;
            return false;
        }
        val report = new Report();
        try {
            init(report);

            val viewSize = state.viewSize();
            val width = viewSize.x();
            val height = viewSize.y();
            resizeFramebuffers(width, height, report);

            needsShaderPackReload = false;
            needsFramebufferResize = false;

            report.endTime = System.nanoTime();
            report.print();
            host.reportToChat(report);
            return true;
        } catch (RuntimeException e) {
            report.endTime = System.nanoTime();
            report.print();
            host.reportToChat(report);
            log.error("Caught internal error while loading shaderpack!");
            log.error("Please report this as a bug:", e);
            deinit();
            host.shaderPacks()
                .setShaderPackByName(ShaderPackManager.DISABLED_SHADER_PACK_NAME);
            reloadMinecraftRenderersSafe();
            needsShaderPackReload = false;
            return false;
        }
    }

    private void doFramebufferResize() {
        val viewSize = state.viewSize();
        val width = viewSize.x();
        val height = viewSize.y();
        resizeFramebuffers(width, height, null);
        needsFramebufferResize = false;
    }

    private void init(Report report) {
        GLSimpleDebug.flushError();

        report.startTime = System.nanoTime();
        lastDimension = host.currentDimension();
        fixed = FixedEngineState.init(this, lastDimension, report);
        // TODO: [VEN_PLS_REVIEW] safe to trust active uniforms to skip depth copies?
        sampledTextures = EnumSet.noneOf(CompositeTextureData.class);
        for (val shader : fixed.manager.loadedShaders) {
            for (val uniform : shader.getUniforms()
                                     .values()) {
                val id = BufferNameUtil.gbufferIndexFromName(uniform.name());
                if (id != null) {
                    sampledTextures.add(id);
                }
            }
        }
        use(null);

        compositeMesh.init();

        compositeCustomTex = new EnumMap<>(CompositeTextureData.class);
        deferredCustomTex = new EnumMap<>(CompositeTextureData.class);

        if (!fixed.textures.isEmpty()) {
            for (val stagedTex : fixed.textures) {
                val index = BufferNameUtil.gbufferIndexFromName(stagedTex.bufferName().replaceFirst("\\.[0-9]$", ""));
                if (index == null) {
                    Share.log.error("Unknown buffer index for custom texture: {}", stagedTex);
                    continue;
                }

                if (!java.util.Set.of("gbuffers", "composite", "deferred").contains(stagedTex.stage())) {
                    Share.log.error("Unknown stage for custom texture: {}", stagedTex);
                    continue;
                }
                if (index.gpuIndex() >= EnvInfo.get().maxTextureUnits) {
                    Share.log.error("Custom texture exceeds available texture units: {}", stagedTex);
                    continue;
                }
                val customTex = CustomTexture.load(index, fixed.pack, host, stagedTex.path());
                if (customTex == null) continue;
                customTextures.computeIfAbsent(stagedTex.stage(), _ -> new java.util.ArrayList<>()).add(customTex);
                if (customTex.image() != null) {
                    switch (stagedTex.stage()) {
                        case "composite" -> compositeCustomTex.put(index, customTex.image());
                        case "deferred" -> deferredCustomTex.put(index, customTex.image());
                    }
                }
                Share.log.debug("Loaded Custom Texture: {}", stagedTex);
                // TODO: Make format look like: deferred.colortex3<TAB>lib/textures/cloud-water.png<TAB>RGBA<TAB>256x256
                report.customTextures.put(stagedTex.path(),
                                          new Report.TextureInfo(customTex.width(),
                                                                 customTex.height(),
                                                                 BufferNameUtil.gbufferFormatNameFromEnum(customTex.internalFormat())));
            }
        }

        if (compositeCustomTex.isEmpty()) {
            compositeCustomTex = Collections.emptyMap();
        } else {
            compositeCustomTex = Collections.unmodifiableMap(compositeCustomTex);
        }
        if (deferredCustomTex.isEmpty()) {
            deferredCustomTex = Collections.emptyMap();
        } else {
            deferredCustomTex = Collections.unmodifiableMap(deferredCustomTex);
        }

        if (fixed.noiseTexPath != null) {
            val path = "/shaders/" + fixed.noiseTexPath;
            noiseTex = CustomTexture2D.load(fixed.pack, path);
            // TODO: [VEN_PLS_REVIEW] ok to fall back to generated noise when texture.noise fails?
            if (noiseTex == null) {
                Share.log.warn("Missing noise texture: {}", path);
                val size = fixed.noiseTexSize == null ? 256 : fixed.noiseTexSize;
                noiseTex = HFNoiseTexture2D.create(size, size);
            } else {
                // TODO: Make format look like: noise<TAB>lib/textures/noise.png<TAB>RGBA<TAB>128x128
                report.customTextures.put(fixed.noiseTexPath,
                                          new Report.TextureInfo(noiseTex.width(),
                                                                 noiseTex.height(),
                                                                 BufferNameUtil.gbufferFormatNameFromEnum(noiseTex.internalFormat())));
            }
        } else if (fixed.noiseTexSize != null) {
            noiseTex = HFNoiseTexture2D.create(fixed.noiseTexSize, fixed.noiseTexSize);
            // TODO: Make format look like: noise<TAB>(builtin)<TAB>RGBA<TAB>128x128
            report.customTextures.put("noise",
                                      new Report.TextureInfo(noiseTex.width(),
                                                             noiseTex.height(),
                                                             BufferNameUtil.gbufferFormatNameFromEnum(noiseTex.internalFormat())));
        }

        GL13.glActiveTexture(GL13.GL_TEXTURE0);
        defaultNormals = Texture2D.ofColoredPixel("default_normals", 0xFF7F7FFF);
        defaultSpecular = Texture2D.ofColoredPixel("default_specular", 0x00000000);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, 0);
        host.invalidateTextureBindings();

        if (fixed.compiledUniforms != null) {
            fixed.compiledUniforms.reset();
        }

        // Resets the vanilla renderers, important as the baked geometry may have invalid blockids
        reloadMinecraftRenderersSafe();

        if (EnvInfo.isMacOS()) {
            blitSrcSampler = null;
        } else {
            // This whole thing was a workaround for Nvidia screaming over the debug port
            // TL;DR the blit source is sometimes the shadow texture with hardware filtering enabled
            // Which technically breaks the spec, so the sampler gets overridden here
            blitSrcSampler = new GLSampler();
            blitSrcSampler.glGenSamplers();
            blitSrcSampler.glSamplerParameter(GL11.GL_TEXTURE_WRAP_S, GL11.GL_CLAMP);
            blitSrcSampler.glSamplerParameter(GL11.GL_TEXTURE_WRAP_T, GL11.GL_CLAMP);
            blitSrcSampler.glSamplerParameter(GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_NEAREST);
            blitSrcSampler.glSamplerParameter(GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_NEAREST);
        }

        if (!shaderPackLoaded) {
            shaderPackLoaded = true;
            host.onLifecycle(HostRenderer.Lifecycle.LOADED);
        }

        GLSimpleDebug.checkError();
    }

    private void deinit() {
        if (graph.isManaged()) {
            throw new IllegalStateException("Cannot deinit renderer while in managed mode!");
        }

        shaderData.reset();
        customTextures.values().forEach(textures -> textures.forEach(CustomTexture::deinit));
        customTextures.clear();
        compositeCustomTex = Collections.emptyMap();
        deferredCustomTex = Collections.emptyMap();

        if (noiseTex != null) {
            noiseTex.deinit();
            noiseTex = null;
        }
        if (defaultNormals != null) {
            defaultNormals.deinit();
            defaultNormals = null;
            defaultSpecular.deinit();
            defaultSpecular = null;
        }
        deinitFramebuffers();
        compositeMesh.deinit();
        shaderStack.clear();
        if (fixed != null) {
            fixed.deinit(host);
            fixed = null;
        }

        if (blitSrcSampler != null) {
            blitSrcSampler.glDeleteSampler();
            blitSrcSampler = null;
        }

        if (shaderPackLoaded) {
            shaderPackLoaded = false;
            host.onLifecycle(HostRenderer.Lifecycle.UNLOADED);
        }
    }

    public void runDeferredPipeline() {
        if (deferredPipeline != null) {
            GLDebugGroups.RENDER_DEFERRED.push();
            deferredPipeline.run();
            GLDebugGroups.RENDER_DEFERRED.pop();
            bindNormalsAndSpecular(null, null);
            host.invalidateTextureBindings();
        }
    }

    public void bindPbr(@Nullable PBRTextureState tex) {
        if (tex == null || !tex.isValid()) {
            bindNormalsAndSpecular(null, null);
            return;
        }
        var maps = tex.maps();
        if (maps == null) {
            GL13.glActiveTexture(GL13.GL_TEXTURE0 + ShaderSamplers.GBuffer.normals());
            maps = pbrLoader.load(tex);
            tex.maps(maps);
        }
        if (tex.atlas()) {
            state.updateAtlasSize(tex.width(), tex.height());
        } else {
            state.updateAtlasSize(0, 0);
        }
        bindNormalsAndSpecular(maps.norm(), maps.spec());
    }

    public void bindNormalsAndSpecular(@Nullable Texture2D normals, @Nullable Texture2D specular) {
        GL13.glActiveTexture(GL13.GL_TEXTURE0 + ShaderSamplers.GBuffer.normals());
        (normals != null ? normals : defaultNormals).bind();
        GL13.glActiveTexture(GL13.GL_TEXTURE0 + ShaderSamplers.GBuffer.specular());
        (specular != null ? specular : defaultSpecular).bind();
        GL13.glActiveTexture(GL13.GL_TEXTURE0 + ShaderSamplers.GBuffer.texture());
    }

    private void resizeFramebuffers(int width, int height, @Nullable Report report) {
        assert fixed != null : "Not Initialized";

        if (buffers == null) {
            initFramebuffers(width, height, report);
            return;
        }
        buffers.resize(width, height);

        if (deferredPipeline != null) {
            deferredPipeline.resize(width, height);
        }
        if (compositePipeline != null) {
            compositePipeline.resize(width, height);
        }
        if (finalPipeline != null) {
            finalPipeline.resize(width, height);
        }

        if (!DrawBuffers.isMinecraftUpToDate(host, mcFramebuffer, mcTexture)) {
            mcFramebuffer = DrawBuffers.wrapMinecraft(host);
            mcTexture = DrawBuffers.wrapMinecraftTexture(host);
            if (fixed.manager._final != null) {
                fixed.manager._final.framebuffer = mcFramebuffer;
            }
        }

        log.debug("Resized Framebuffer: {}x{}", width, height);
    }

    private void initFramebuffers(int width, int height, @Nullable Report report) {
        assert fixed != null : "Not Initialized";

        deinitFramebuffers();

        val fbBuilder = DrawBuffers.builder();
        fbBuilder.colorDrawBufferConfigs(fixed.colorDrawBufferConfigs);
        if (shadowPassExists()) {
            fbBuilder.shadow(fixed.shadow);
        }
        fbBuilder.width(width)
                 .height(height);
        buffers = fbBuilder.build();

        buffers.attachTo(fixed.manager.gBufferList);

        if (fixed.manager.deferredList != null) {
            deferredPipeline = CompositePipeline.buildPipeline(this,
                                                               "deferred",
                                                               "DA_",
                                                               fixed.colorDrawBufferConfigs,
                                                               deferredCustomTex,
                                                               customTextures.getOrDefault("deferred", java.util.List.of()),
                                                               buffers,
                                                               fixed.manager.deferredList,
                                                               width,
                                                               height,
                                                               report);
        }
        if (fixed.manager.compositeList != null) {
            compositePipeline = CompositePipeline.buildPipeline(this,
                                                                "composite",
                                                                "CA_",
                                                                fixed.colorDrawBufferConfigs,
                                                                compositeCustomTex,
                                                                customTextures.getOrDefault("composite", java.util.List.of()),
                                                                buffers,
                                                                fixed.manager.compositeList,
                                                                width,
                                                                height,
                                                                report);
        }

        mcTexture = DrawBuffers.wrapMinecraftTexture(host);
        mcFramebuffer = DrawBuffers.wrapMinecraft(host);

        if (fixed.manager._final != null) {
            fixed.manager._final.framebuffer = mcFramebuffer;
            finalPipeline = CompositePipeline.buildPipelineFinal(this,
                                                                 buffers,
                                                                 ObjectLists.singleton(fixed.manager._final),
                                                                 compositeCustomTex,
                                                                 customTextures.getOrDefault("composite", java.util.List.of()),
                                                                 report);
        }

        log.debug("Initialized Framebuffers");
    }

    private void deinitFramebuffers() {
        if (buffers != null) {
            buffers.deinit();
            buffers = null;
        }
        if (deferredPipeline != null) {
            deferredPipeline.deinit();
            deferredPipeline = null;
        }
        if (compositePipeline != null) {
            compositePipeline.deinit();
            compositePipeline = null;
        }
        if (finalPipeline != null) {
            finalPipeline.deinit();
            finalPipeline = null;
        }

        mcFramebuffer = null;
        if (fixed != null) {
            DrawBuffers.detach(fixed.manager.gBufferList);
            if (fixed.manager._final != null) {
                fixed.manager._final.framebuffer = null;
            }
        }

        log.debug("Deinitialized Framebuffers");
    }

    public void beginRenderWorld() {
        assert fixed != null : "Not Initialized";

        graph.moveTo(Node.BeginFrame);
        clearColorBufs();
        // TODO: [VEN_PLS_REVIEW] right fix for Temp_Color staying bound?
        mcFramebuffer.bind();

        if (fixed.depthSampler != null) {
            state.updateCenterDepth(fixed.depthSampler.getSample());
        } else {
            state.updateCenterDepth(1F); // TODO: This assumes that far depth is 1.0
        }

        state.updatePreRenderWorld();

        if (fixed.compiledUniforms != null) {
            fixed.compiledUniforms.update();
        }

        if (noiseTex != null) {
            GL13.glActiveTexture(GL13.GL_TEXTURE0 + CompositeTextureData.noisetex.gpuIndex());
            noiseTex.bind();
            GL13.glActiveTexture(GL13.GL_TEXTURE0);
            host.invalidateTextureBindings();
        }

        bindNormalsAndSpecular(null, null);
        host.invalidateTextureBindings();

        state.updateCelestialAngle();

        if (fixed.shadow != null) {
            shadowPass.renderShadowPass(fixed.shadow, buffers);
        }
    }

    /**
     * Experimental feature that might either be just left in, or put behind a toggle depending on perf overhead.
     * <p>
     * What we're doing is handing whatever will render in the RenderWorldLastEvent depth that excludes translucent geometry.
     * <p>
     * This is closer to what vanilla does, but in turn this will cost us an additional 3 full-screen depth blits.
     */
    public void finishRenderFinal() {
        state.updateRenderStage(MCRenderStage.NONE);

        captureLastDepth();
        // Composite first
        renderComposite();
        // Both binds the framebuffer AND sets the viewport!
        host.bindMainFramebuffer(true);
        // This will either blit, or like the shader figures it out
        renderFinal();
        alphaClear();
        loadSceneDepth();
        use(null);
    }

    private void loadSceneDepth() {
        assert fixed != null : "Not Initialized";

        if (blitSrcSampler != null) {
            blitSrcSampler.glBindSampler(CompositeTextureData.blitsrc.gpuIndex());
        }
        GL13.glActiveTexture(GL13.GL_TEXTURE0 + CompositeTextureData.blitsrc.gpuIndex());
        use(fixed.manager.blit_depth_mismatched);
        buffers.gDepthTex.bind();
        compositeMesh.drawWithDepth(false);
        if (blitSrcSampler != null) {
            GL33.glBindSampler(CompositeTextureData.blitsrc.gpuIndex(), 0);
        }
        GL13.glActiveTexture(GL13.GL_TEXTURE0);
        host.invalidateTextureBindings();
    }

    private void bindCustomTextures(java.util.List<CustomTexture> active) {
        for (val textures : customTextures.values()) {
            for (val texture : textures) {
                if (texture.target() != GL11.GL_TEXTURE_2D) {
                    GL13.glActiveTexture(GL13.GL_TEXTURE0 + texture.unit().gpuIndex());
                    GL11.glBindTexture(texture.target(), 0);
                }
            }
        }
        active.forEach(CustomTexture::bind);
    }

    public void bindCompositeTextures(Map<CompositeTextureData, Texture2D> textures, java.util.List<CustomTexture> custom) {
        for (val entry: textures.entrySet()) {
            GL13.glActiveTexture(GL13.GL_TEXTURE0 + entry.getKey().gpuIndex());
            entry.getValue().bind();
        }

        GL13.glActiveTexture(GL13.GL_TEXTURE0 + CompositeTextureData.depthtex0.gpuIndex());
        buffers.depthTex0.bind();
        GL13.glActiveTexture(GL13.GL_TEXTURE0 + CompositeTextureData.depthtex1.gpuIndex());
        buffers.depthTex1.bind();
        GL13.glActiveTexture(GL13.GL_TEXTURE0 + CompositeTextureData.depthtex2.gpuIndex());
        buffers.depthTex2.bind();
        bindCustomTextures(custom);

        GL13.glActiveTexture(GL13.GL_TEXTURE0);
        host.invalidateTextureBindings();
    }

    public void genMipmaps(ObjectList<Texture2D> mipInputs) {
        GL13.glActiveTexture(GL13.GL_TEXTURE0);
        for (val mipInput : mipInputs) {
            mipInput.bind();
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR_MIPMAP_LINEAR);
            GL30.glGenerateMipmap(GL11.GL_TEXTURE_2D);
            DebugMarker.TEXTURE_MIP_GEN.insert(mipInput.name());
        }
        host.invalidateTextureBindings();
    }

    public void genMipmap(@Nullable Texture2D tex) {
        if (tex == null) {
            return;
        }

        GL13.glActiveTexture(GL13.GL_TEXTURE0);
        tex.bind();
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR_MIPMAP_LINEAR);
        GL30.glGenerateMipmap(GL11.GL_TEXTURE_2D);
        host.invalidateTextureBindings();
    }

    public void blitColors(Int2ObjectMap<Texture2D> src, Int2ObjectMap<Texture2D> dst) {
        if (fixed == null) {
            Share.log.warn("Tried to blit colors with no state");
            return;
        }
        val count = src.size();
        if (count != dst.size()) {
            throw new AssertionError();
        }

        if (blitSrcSampler != null) {
            blitSrcSampler.glBindSampler(CompositeTextureData.blitsrc.gpuIndex());
        }

        GL13.glActiveTexture(GL13.GL_TEXTURE0 + CompositeTextureData.blitsrc.gpuIndex());

        val lastShader = fixed.manager.current();

        var sizeEq = true;
        for (val srcEntry : Int2ObjectMaps.fastIterable(src)) {
            val i = srcEntry.getIntKey();
            val srcTex = srcEntry.getValue();
            val dstTex = dst.get(i);
            if (!Texture2D.sizeEquals(srcTex, dstTex)) {
                sizeEq = false;
                break;
            }
        }

        if (sizeEq) {
            use(fixed.manager.blit_color_identical);
        } else {
            use(fixed.manager.blit_color_mismatched);
        }
        buffers.tempColor.bind();

        for (val srcEntry : Int2ObjectMaps.fastIterable(src)) {
            val index = srcEntry.getIntKey();

            // Bind Source Texture
            val srcTex = srcEntry.getValue();
            srcTex.bind();

            // Bind Destination Texture
            val dstTex = dst.get(index);
            if (dstTex == null) {
                throw new AssertionError();
            }
            dstTex.attachToFramebufferColor(GL30.GL_COLOR_ATTACHMENT0);

            // Draw using the regular composite
            compositeMesh.drawWithColor();

            if (DebugMarker.isEnabled()) {
                DebugMarker.TEXTURE_COLOR_BLIT.insertFormat("{0} -> {1}", srcTex.name(), dstTex.name());
            }
        }

        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, 0);

        GL13.glActiveTexture(GL13.GL_TEXTURE0);
        host.invalidateTextureBindings();

        if (blitSrcSampler != null) {
            GL33.glBindSampler(CompositeTextureData.blitsrc.gpuIndex(), 0);
        }

        use(lastShader);
    }

    private void copyDepth(Texture2D target, CompositeTextureData id) {
        if (sampledTextures.contains(id)) {
            blitDepth(buffers.gDepthTex, target);
        }
    }

    private void clearDepth(Texture2D target, CompositeTextureData id) {
        if (sampledTextures.contains(id)) {
            target.attachToFramebufferDepth();
            GL11.glClear(GL11.GL_DEPTH_BUFFER_BIT);
        }
    }

    public void blitDepth(Texture2D srcTex, Texture2D dstTex) {
        blitDepth(srcTex, dstTex, false);
    }

    public void blitDepth(Texture2D srcTex, Texture2D dstTex, boolean combine) {
        if (fixed == null) {
            Share.log.warn("Tried to blit depth with no state");
            return;
        }

        if (blitSrcSampler != null) {
            blitSrcSampler.glBindSampler(CompositeTextureData.blitsrc.gpuIndex());
        }

        GL13.glActiveTexture(GL13.GL_TEXTURE0 + CompositeTextureData.blitsrc.gpuIndex());

        val lastShader = fixed.manager.current();
        if (Texture2D.sizeEquals(srcTex, dstTex)) {
            use(fixed.manager.blit_depth_identical);
        } else {
            use(fixed.manager.blit_depth_mismatched);
        }

        buffers.tempDepth.bind();

        // Bind Source Texture
        srcTex.bind();

        // Bind Destination Texture
        dstTex.attachToFramebufferDepth();

        if (!combine) {
            GL11.glClear(GL11.GL_DEPTH_BUFFER_BIT);
        }

        // Draw using the regular composite (with depth only)
        compositeMesh.drawWithDepth(combine);

        if (DebugMarker.isEnabled()) {
            DebugMarker.TEXTURE_DEPTH_BLIT.insertFormat("{0} -> {1}", srcTex.name(), dstTex.name());
        }

        if (blitSrcSampler != null) {
            GL33.glBindSampler(CompositeTextureData.blitsrc.gpuIndex(), 0);
        }

        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, 0);

        GL13.glActiveTexture(GL13.GL_TEXTURE0);
        host.invalidateTextureBindings();
        use(lastShader);
    }

    public void clearColorBufs() {
        buffers.tempDepth.bind();

        buffers.gDepthTex.attachToFramebufferDepth();
        GL11.glClear(GL11.GL_DEPTH_BUFFER_BIT);
        clearDepth(buffers.depthTex0, CompositeTextureData.depthtex0);
        clearDepth(buffers.depthTex1, CompositeTextureData.depthtex1);
        clearDepth(buffers.depthTex2, CompositeTextureData.depthtex2);

        buffers.tempColor.bind();
        buffers.gColor.clear(state.fogColor());
    }

    private void reloadMinecraftRenderersSafe() {
        try {
            host.reloadChunkRenderers();
        } catch (Throwable t) {
            log.error("Caught exception while reloading minecraft renderers!", t);
        }
    }

    public int remapBlockID(int blockID, int meta) {
        //Thread safety
        val _state = fixed;
        if (_state != null && _state.remapper != null) {
            return _state.remapper.remap(blockID, meta);
        } else {
            return blockID;
        }
    }

    public void useCompositeShader(CompositeShader shader) {
        use(shader);
    }

    void pushShader() {
        shaderStack.push(fixed.manager.current());
    }

    void popShader() {
        if (shaderStack.isEmpty()) {
            throw new IllegalStateException("Tried to pop empty shader stack");
        }
        fixed.manager.use(shaderStack.pop());
    }

    public void abortFrame() {
        unlockShader();
        shaderStack.clear();
        ShaderEntityData.get().reset();
        graph.reset();
        use(null);
    }

    public void lockShader() {
        useShaderLocked = true;
    }

    public void unlockShader() {
        useShaderLocked = false;
    }

    void use(@Nullable ManagedShader shader) {
        if (useShaderLocked) {
            throw new IllegalStateException("Tried to switch shaders while locked!");
        }
        if (fixed == null) {
            Share.log.warn("Tried to bind shader with no state!");
            return;
        }
        if (!fixed.manager.use(shader)) {
            return;
        }
        shaderSwitches++;
        if (shader != null) {
            boolean resetTexture = false;
            val isGBuffer = shader instanceof GBufferShader;
            val isShadow = shader instanceof ShadowShader;
            if (isGBuffer) {
                if (buffers.shadowColorTex0 != null) {
                    GL13.glActiveTexture(GL13.GL_TEXTURE0 + CompositeTextureData.shadowcolor0.gpuIndex());
                    resetTexture = true;
                    buffers.shadowColorTex0.bind();
                }
                if (buffers.shadowColorTex1 != null) {
                    GL13.glActiveTexture(GL13.GL_TEXTURE0 + CompositeTextureData.shadowcolor1.gpuIndex());
                    resetTexture = true;
                    buffers.shadowColorTex1.bind();
                }
                if (buffers.shadowDepthTex0 != null) {
                    GL13.glActiveTexture(GL13.GL_TEXTURE0 + CompositeTextureData.shadowtex0.gpuIndex());
                    resetTexture = true;
                    buffers.shadowDepthTex0.bind();
                }
                if (buffers.shadowDepthTex1 != null) {
                    GL13.glActiveTexture(GL13.GL_TEXTURE0 + CompositeTextureData.shadowtex1.gpuIndex());
                    resetTexture = true;
                    buffers.shadowDepthTex1.bind();
                }
            }
            if (isGBuffer || isShadow) {
                bindCustomTextures(customTextures.getOrDefault("gbuffers", java.util.List.of()));
                resetTexture |= !customTextures.isEmpty();
            }
            if (resetTexture) {
                GL13.glActiveTexture(GL13.GL_TEXTURE0);
                host.invalidateTextureBindings();
            }
        }
    }
}
