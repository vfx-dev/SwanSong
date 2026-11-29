package com.ventooth.swansong.forge1122.mixin;

import com.ventooth.swansong.forge1122.gui.ShadersScreen;

import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiVideoSettings;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GuiVideoSettings.class)
public abstract class GuiVideoSettingsMixin extends GuiScreen {
    @Unique
    private static final int SHADERS_BUTTON_ID = 190;

    @Inject(method = "initGui", at = @At("TAIL"))
    private void swansong$addShadersButton(CallbackInfo ci) {
        buttonList.add(new GuiButton(SHADERS_BUTTON_ID, width / 2 - 190, height - 27, 70, 20, "Shaders..."));
    }

    @Inject(method = "actionPerformed", at = @At("HEAD"))
    private void swansong$openShaders(GuiButton button, CallbackInfo ci) {
        if (button.enabled && button.id == SHADERS_BUTTON_ID) {
            mc.gameSettings.saveOptions();
            mc.displayGuiScreen(new ShadersScreen(this));
        }
    }
}
