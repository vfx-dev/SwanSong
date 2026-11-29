package com.ventooth.swansong.forge1122.gui;

import com.ventooth.swansong.Share;
import com.ventooth.swansong.forge1122.SwanSongForge;
import com.ventooth.swansong.shader.config.ConfigEntry;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiYesNo;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.resources.I18n;

import java.util.function.Supplier;

public final class ShaderOptionsScreen extends GuiScreen {
    private static final int RESET_BUTTON = 1000;
    private static final int FULL_RESET_BUTTON = 1001;
    private static final int DONE_BUTTON = 1002;
    private static final int APPLY_BUTTON = 1003;
    private static final int CONFIRM_REINIT = 0;
    private static final int CONFIRM_ESCAPE = 1;

    private final Supplier<? extends GuiScreen> parent;
    private final ConfigEntry.RootScreen rootScreen;
    private final ConfigEntry.Screen configScreen;
    private GuiButton applyButton;

    public ShaderOptionsScreen(GuiScreen parent, ConfigEntry.RootScreen configScreen) {
        this(() -> parent, configScreen, configScreen);
    }

    private ShaderOptionsScreen(Supplier<? extends GuiScreen> parent,
                                ConfigEntry.RootScreen root,
                                ConfigEntry.Screen configScreen) {
        this.parent = parent;
        this.rootScreen = root;
        this.configScreen = configScreen;
    }

    @Override
    public void initGui() {
        var entries = configScreen.entries();
        var columns = Math.max(configScreen.columnsHint(), (int) Math.ceil(entries.size() / 9D));
        var colWidth = Math.min(width / columns, 200);
        var baseX = (width - colWidth * columns) / 2;
        for (int i = 0; i < entries.size(); i++) {
            var entry = entries.get(i);
            if (entry == null) {
                continue;
            }
            var x = (i % columns) * colWidth + 5 + baseX;
            var y = 30 + (i / columns) * 20;
            var w = colWidth - 10;
            var id = 100 + i;
            GuiButton button;
            if (entry instanceof ConfigEntry.Screen screen) {
                button = new EntryButton(id, x, y, w, screen, screen.optionName());
            } else if (entry instanceof ConfigEntry.Fixed fixed) {
                button = new EntryButton(id, x, y, w, fixed, fixed.optionName() + ": " + fixed.valueName());
            } else if (entry instanceof ConfigEntry.Switchable || entry instanceof ConfigEntry.Toggleable) {
                button = new EntryButton(id, x, y, w, entry, label(entry));
            } else if (entry instanceof ConfigEntry.Draggable draggable) {
                button = new SliderButton(id, x, y, w, draggable);
            } else {
                Share.log.error("Unknown config entry class: {}",
                                entry.getClass()
                                     .getName());
                continue;
            }
            buttonList.add(button);
        }
        var bottom = height / 6 + 168 + 11;
        var subWidth = 75;
        if (configScreen == rootScreen) {
            buttonList.add(new GuiButton(RESET_BUTTON,
                                         width / 2 - 170,
                                         bottom,
                                         subWidth,
                                         20,
                                         I18n.format("controls.reset")));
            buttonList.add(new GuiButton(FULL_RESET_BUTTON,
                                         width / 2 - 85,
                                         bottom,
                                         subWidth,
                                         20,
                                         I18n.format("gui.swansong.shaders.resetAll")));
        } else {
            buttonList.add(new GuiButton(RESET_BUTTON,
                                         width / 2 - 170,
                                         bottom,
                                         160,
                                         20,
                                         I18n.format("controls.reset")));
        }
        applyButton = new GuiButton(APPLY_BUTTON,
                                    width / 2 + 10,
                                    bottom,
                                    subWidth,
                                    20,
                                    I18n.format("gui.swansong.shaders.apply"));
        applyButton.enabled = rootScreen.isModified();
        buttonList.add(applyButton);
        buttonList.add(new GuiButton(DONE_BUTTON, width / 2 + 95, bottom, subWidth, 20, I18n.format("gui.done")));
    }

    private static String label(ConfigEntry entry) {
        var mutable = (ConfigEntry.Mutable) entry;
        var value = entry instanceof ConfigEntry.Toggleable toggleable ? toggleable.getValue() ? "ON" : "OFF"
                                                                       : entry.valueName();
        return entry.optionName() + ": " + color(mutable) + value;
    }

    private static String color(ConfigEntry.Mutable entry) {
        return entry.isDefault() ? entry.isModified() ? "§e" : "" : entry.isModified() ? "§a" : "§b";
    }

    private ShaderOptionsScreen copy(ConfigEntry.Screen screen) {
        return new ShaderOptionsScreen(parent, rootScreen, screen);
    }

    private void save() {
        rootScreen.save();
        SwanSongForge.ENGINE.shaderPacks().saveShaderSettings();
    }

    @Override
    protected void actionPerformed(GuiButton button) {
        if (!button.enabled) {
            return;
        }
        if (button instanceof EntryButton entry) {
            switch (entry.entry) {
                case ConfigEntry.Screen screen ->
                        mc.displayGuiScreen(new ShaderOptionsScreen(() -> copy(configScreen), rootScreen, screen));
                case ConfigEntry.Switchable switchable -> switchable.nextValue();
                case ConfigEntry.Toggleable toggleable -> toggleable.toggle();
                default -> {
                }
            }
            for (var other : buttonList) {
                if (other instanceof EntryButton shown && shown.entry instanceof ConfigEntry.Mutable) {
                    shown.displayString = label(shown.entry);
                    if (shown instanceof SliderButton slider) {
                        slider.sliderPos = slider.draggable.getValue();
                    }
                }
            }
            applyButton.enabled = rootScreen.isModified();
            return;
        }
        switch (button.id) {
            case FULL_RESET_BUTTON -> mc.displayGuiScreen(new GuiYesNo(this,
                                                                       I18n.format("gui.swansong.shaders.resetAll.query"),
                                                                       "",
                                                                       CONFIRM_REINIT));
            case RESET_BUTTON -> {
                configScreen.reset();
                mc.displayGuiScreen(copy(configScreen));
            }
            case APPLY_BUTTON -> {
                if (rootScreen.isModified()) {
                    save();
                    mc.displayGuiScreen(copy(configScreen));
                }
            }
            case DONE_BUTTON -> {
                if (configScreen == rootScreen && rootScreen.isModified()) {
                    save();
                }
                mc.displayGuiScreen(parent.get());
            }
            default -> {
            }
        }
    }

    @Override
    public void confirmClicked(boolean result, int id) {
        if (id == CONFIRM_REINIT) {
            if (result) {
                rootScreen.fullReset();
                save();
            }
            mc.displayGuiScreen(copy(configScreen));
        } else if (id == CONFIRM_ESCAPE) {
            if (result) {
                save();
            } else {
                rootScreen.cancel();
            }
            mc.displayGuiScreen(parent.get());
        }
    }

    @Override
    protected void keyTyped(char typedChar, int keyCode) {
        if (keyCode == 1) {
            if (configScreen == rootScreen && rootScreen.isModified()) {
                mc.displayGuiScreen(new GuiYesNo(this,
                                                 I18n.format("gui.swansong.shaders.exit.query"),
                                                 "",
                                                 CONFIRM_ESCAPE));
            } else {
                mc.displayGuiScreen(parent.get());
            }
        }
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        drawDefaultBackground();
        drawCenteredString(fontRenderer, configScreen.screenTitle(), width / 2, 15, 0xFFFFFF);
        super.drawScreen(mouseX, mouseY, partialTicks);
        for (var button : buttonList) {
            if (button instanceof EntryButton entry && button.isMouseOver()) {
                drawHoveringText(entry.entry.description(), mouseX, mouseY);
            }
        }
    }

    private static class EntryButton extends GuiButton {
        final ConfigEntry entry;

        EntryButton(int id, int x, int y, int width, ConfigEntry entry, String message) {
            super(id, x, y, width, 20, message);
            this.entry = entry;
        }
    }

    private static final class SliderButton extends EntryButton {
        private final ConfigEntry.Draggable draggable;
        private float sliderPos;
        private boolean dragging;

        SliderButton(int id, int x, int y, int width, ConfigEntry.Draggable draggable) {
            super(id, x, y, width, draggable, label(draggable));
            this.draggable = draggable;
            this.sliderPos = draggable.getValue();
        }

        @Override
        public boolean mousePressed(Minecraft mc, int mouseX, int mouseY) {
            if (super.mousePressed(mc, mouseX, mouseY)) {
                dragging = true;
                updatePos(mouseX);
                return true;
            }
            return false;
        }

        @Override
        public void mouseReleased(int mouseX, int mouseY) {
            dragging = false;
        }

        @Override
        protected int getHoverState(boolean mouseOver) {
            return 0;
        }

        @Override
        protected void mouseDragged(Minecraft mc, int mouseX, int mouseY) {
            if (visible) {
                if (dragging) {
                    updatePos(mouseX);
                }
                mc.getTextureManager().bindTexture(BUTTON_TEXTURES);
                GlStateManager.color(1F, 1F, 1F, 1F);
                var offset = x + (int) (sliderPos * (width - 8F));
                drawTexturedModalRect(offset, y, 0, 66, 4, 20);
                drawTexturedModalRect(offset + 4, y, 196, 66, 4, 20);
            }
        }

        private void updatePos(int mouseX) {
            sliderPos = draggable.setValue((mouseX - (x + 4F)) / (width - 8F));
            displayString = label(draggable);
        }
    }
}
