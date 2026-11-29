package com.ventooth.swansong.forge1122.mixin;

import com.ventooth.swansong.forge1122.Render;
import com.ventooth.swansong.forge1122.SwanSongForge;

import net.minecraft.client.renderer.entity.RenderLivingBase;
import net.minecraft.entity.EntityLivingBase;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(RenderLivingBase.class)
public abstract class RenderLivingBaseMixin {
    @Shadow
    protected abstract int getColorMultiplier(EntityLivingBase entity, float lightBrightness, float partialTicks);

    @Inject(method = "setBrightness", at = @At("HEAD"), cancellable = true)
    private void swansong$entityColor(EntityLivingBase entity,
                                      float partialTicks,
                                      boolean combineTextures,
                                      CallbackInfoReturnable<Boolean> cir) {
        if (!Render.isManaged()) {
            return;
        }
        var color = getColorMultiplier(entity, entity.getBrightness(), partialTicks);
        var tinted = (color >> 24 & 0xFF) > 0;
        var hurt = entity.hurtTime > 0 || entity.deathTime > 0;
        var state = SwanSongForge.ENGINE.state();
        if (hurt && (tinted || combineTextures)) {
            state.updateEntityColor(1F, 0F, 0F, 0.3F);
        } else if (tinted) {
            state.updateEntityColor((color >> 16 & 0xFF) / 255F,
                                    (color >> 8 & 0xFF) / 255F,
                                    (color & 0xFF) / 255F,
                                    1F - (color >> 24 & 0xFF) / 255F);
        } else {
            state.resetEntityColor();
            cir.setReturnValue(false);
            return;
        }
        cir.setReturnValue(true);
    }

    @Inject(method = "unsetBrightness", at = @At("HEAD"), cancellable = true)
    private void swansong$resetEntityColor(CallbackInfo ci) {
        if (Render.isManaged()) {
            Render.resetEntityColor();
            ci.cancel();
        }
    }
}
