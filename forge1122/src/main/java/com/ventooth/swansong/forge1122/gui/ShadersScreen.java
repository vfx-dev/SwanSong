package com.ventooth.swansong.forge1122.gui;

import com.ventooth.swansong.EnvInfo;
import com.ventooth.swansong.Share;
import com.ventooth.swansong.forge1122.SwanSongForge;
import com.ventooth.swansong.resources.ShaderPackManager;

import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiSlot;
import net.minecraft.client.resources.I18n;

import java.io.IOException;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.function.DoubleConsumer;
import java.util.function.DoubleSupplier;

import static com.ventooth.swansong.forge1122.SwanSongConfig.*;

public final class ShadersScreen extends GuiScreen {
    private static final int BUTTON_ID_BROWSE = 201;
    private static final int BUTTON_ID_EXIT = 202;
    private static final int BUTTON_ID_OPTIONS = 203;
    private static final double[] QUALITIES = {0.5, 0.7, 1, 1.5, 2};
    private static final double[] HAND_DEPTHS = {0.5, 1, 2};

    private final GuiScreen parent;
    private int updateTimer = -1;
    private PackList packs;
    private GuiButton optionsButton;

    public ShadersScreen(GuiScreen parent) {
        this.parent = parent;
    }

    @Override
    public void initGui() {
        var btnWidth = 120;
        var btnX = width - btnWidth - 10;
        var listWidth = width - btnWidth - 20;
        packs = new PackList(listWidth);
        buttonList.add(new OptionButton(0,
                                        btnX,
                                        30,
                                        btnWidth,
                                        "RenderQuality",
                                        () -> renderQuality,
                                        v -> renderQuality = v,
                                        QUALITIES));
        buttonList.add(new OptionButton(1,
                                        btnX,
                                        50,
                                        btnWidth,
                                        "ShadowQuality",
                                        () -> shadowQuality,
                                        v -> shadowQuality = v,
                                        QUALITIES));
        buttonList.add(new OptionButton(2,
                                        btnX,
                                        70,
                                        btnWidth,
                                        "HandDepth",
                                        () -> handDepth,
                                        v -> handDepth = v,
                                        HAND_DEPTHS));
        var folderWidth = Math.min(150, listWidth / 2 - 10);
        buttonList.add(new GuiButton(BUTTON_ID_BROWSE,
                                     listWidth / 4 - folderWidth / 2,
                                     height - 25,
                                     folderWidth,
                                     20,
                                     I18n.format("gui.swansong.shaders.browse")));
        buttonList.add(new GuiButton(BUTTON_ID_EXIT,
                                     listWidth / 4 * 3 - folderWidth / 2,
                                     height - 25,
                                     folderWidth,
                                     20,
                                     I18n.format("gui.swansong.shaders.exit")));
        optionsButton = new GuiButton(BUTTON_ID_OPTIONS,
                                      btnX,
                                      height - 25,
                                      btnWidth,
                                      20,
                                      I18n.format("gui.swansong.shaders.options"));
        optionsButton.enabled = SwanSongForge.ENGINE.configScreen() != null;
        buttonList.add(optionsButton);
    }

    @Override
    protected void actionPerformed(GuiButton button) {
        if (!button.enabled) {
            return;
        }
        if (button instanceof OptionButton option) {
            option.cycle();
            return;
        }
        switch (button.id) {
            case BUTTON_ID_BROWSE -> openShaderPacksDir();
            case BUTTON_ID_EXIT -> mc.displayGuiScreen(parent);
            case BUTTON_ID_OPTIONS -> {
                var configScreen = SwanSongForge.ENGINE.configScreen();
                if (configScreen != null) {
                    mc.displayGuiScreen(new ShaderOptionsScreen(this, configScreen));
                }
            }
            default -> packs.actionPerformed(button);
        }
    }

    @Override
    public void handleMouseInput() throws IOException {
        super.handleMouseInput();
        packs.handleMouseInput();
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        drawDefaultBackground();
        packs.drawScreen(mouseX, mouseY, partialTicks);
        drawCenteredString(fontRenderer, I18n.format("gui.swansong.shaders.title"), width / 2, 15, 0xFFFFFF);
        var env = EnvInfo.get();
        var info = "OpenGL: " + env.glVersionStr + ", " + env.glVendorStr + ", " + env.glRendererStr;
        if (fontRenderer.getStringWidth(info) < width - 5) {
            drawCenteredString(fontRenderer, info, width / 2, height - 40, 0x808080);
        } else {
            drawString(fontRenderer, info, 5, height - 40, 0x808080);
        }
        super.drawScreen(mouseX, mouseY, partialTicks);
    }

    @Override
    public void updateScreen() {
        optionsButton.enabled = SwanSongForge.ENGINE.configScreen() != null;
        if (--updateTimer <= 0) {
            packs.update();
            updateTimer += 20;
        }
    }

    private static void openShaderPacksDir() {
        var dir = SwanSongForge.ENGINE.shaderPacks()
                                      .getShaderPacksDir()
                                      .toAbsolutePath()
                                      .toString();
        var os = System.getProperty("os.name")
                       .toLowerCase(Locale.ROOT);
        var command = os.contains("mac") ? new String[]{"open", dir}
                                         : os.contains("win") ? new String[]{"explorer", dir}
                                                              : new String[]{"xdg-open", dir};
        try {
            new ProcessBuilder(command).start();
        } catch (IOException e) {
            Share.log.error("Failed to open shaderpacks directory", e);
        }
    }

    private static final class OptionButton extends GuiButton {
        private final String key;
        private final DoubleSupplier getter;
        private final DoubleConsumer setter;
        private final double[] values;

        OptionButton(int id,
                     int x,
                     int y,
                     int width,
                     String key,
                     DoubleSupplier getter,
                     DoubleConsumer setter,
                     double[] values) {
            super(id, x, y, width, 20, "");
            this.key = key;
            this.getter = getter;
            this.setter = setter;
            this.values = values;
            updateMessage();
        }

        void cycle() {
            var next = values[0];
            for (int i = 0; i < values.length; i++) {
                if (values[i] == getter.getAsDouble()) {
                    next = values[(i + 1) % values.length];
                }
            }
            setter.accept(next);
            SwanSongForge.ENGINE.shaderPacks()
                                .saveShaderSettings();
            updateMessage();
        }

        private void updateMessage() {
            displayString = I18n.format("config.swansong.shaders." + key) + ": " + (float) getter.getAsDouble() + "x";
        }
    }

    private final class PackList extends GuiSlot {
        private List<String> names;
        private int selectedIndex;

        PackList(int width) {
            super(ShadersScreen.this.mc, width, ShadersScreen.this.height, 30, ShadersScreen.this.height - 50, 18);
            update();
            var selectedY = selectedIndex * slotHeight;
            var middle = (bottom - top) / 2;
            if (selectedY > middle) {
                scrollBy(selectedY - middle);
            }
            registerScrollButtons(7, 8);
        }

        void update() {
            var manager = SwanSongForge.ENGINE.shaderPacks();
            manager.refreshShaderPackNames();
            names = manager.getShaderPackNames();
            selectedIndex = 0;
            var current = manager.getCurrentShaderPackName();
            for (int i = 0; i < names.size(); i++) {
                if (Objects.equals(names.get(i), current)) {
                    selectedIndex = i;
                    break;
                }
            }
        }

        @Override
        public int getListWidth() {
            return width - 20;
        }

        @Override
        protected int getSize() {
            return names.size();
        }

        @Override
        protected void elementClicked(int index, boolean doubleClick, int mouseX, int mouseY) {
            if (index != selectedIndex) {
                selectedIndex = index;
                SwanSongForge.ENGINE.shaderPacks().setShaderPackByName(names.get(index));
            }
        }

        @Override
        protected boolean isSelected(int index) {
            return index == selectedIndex;
        }

        @Override
        protected int getScrollBarX() {
            return width - 6;
        }

        @Override
        protected int getContentHeight() {
            return getSize() * 18;
        }

        @Override
        protected void drawBackground() {
        }

        @Override
        protected void drawSlot(int index, int x, int y, int height, int mouseX, int mouseY, float partialTicks) {
            var label = names.get(index);
            int color;
            if (label.equals(ShaderPackManager.DISABLED_SHADER_PACK_NAME)) {
                label = I18n.format("options.off");
                color = 0xE04040;
            } else if (SwanSongForge.ENGINE.shaderPacks().isReferencePack(label)) {
                label = I18n.format("gui.swansong.shaders.default");
                color = 0xA0A0A0;
            } else {
                color = 0xE0E0E0;
            }
            drawCenteredString(fontRenderer, label, width / 2, y + 1, color);
        }
    }
}
