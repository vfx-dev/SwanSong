package com.ventooth.swansong.forge1122;

import net.minecraft.client.Minecraft;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.InputEvent;

import org.lwjgl.input.Keyboard;

@Mod(modid = "swansong",
     useMetadata = true,
     clientSideOnly = true,
     acceptableRemoteVersions = "*")
public final class SwanSongForge {
    public static final ForgeShaderEngine ENGINE = new ForgeShaderEngine();

    private static String VERSION;

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        MinecraftForge.EVENT_BUS.register(this);
        VERSION = event.getModMetadata().version;
    }

    @SubscribeEvent
    public void onDebugText(RenderGameOverlayEvent.Text event) {
        if (!Minecraft.getMinecraft().gameSettings.showDebugInfo) {
            return;
        }
        var lines = event.getRight();
        lines.add("");
        lines.add("§bSwanSong §9" + VERSION);
        if (!ENGINE.isInitializedImpl()) {
            lines.add("§4Shaders disabled");
            return;
        }
        lines.add("§bPack §9" +
                  ENGINE.shaderPacks()
                        .getCurrentShaderPackName());
        lines.add("§bShadows " + (ENGINE.shadowPassExists() ? "§aEnabled" : "§4Disabled"));
        lines.add("§bShader switches: §r" + ENGINE.prevFrameShaderSwitches());
        if (ENGINE.doGraphLog()) {
            lines.add("Graph log:");
            for (var node : ENGINE.graphLog()) {
                lines.add(node.name());
            }
        }
    }

    @SubscribeEvent
    public void onKey(InputEvent.KeyInputEvent event) {
        if (Keyboard.getEventKey() == Keyboard.KEY_R &&
            Keyboard.isKeyDown(Keyboard.KEY_F3) &&
            Keyboard.getEventKeyState() &&
            !Keyboard.isRepeatEvent()) {
            ENGINE.scheduleShaderPackReload();
        }
    }
}
