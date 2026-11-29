package com.ventooth.swansong.forge1122.mixin;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.ventooth.swansong.forge1122.SwanSongForge;

import net.minecraft.block.Block;
import net.minecraft.client.renderer.ItemRenderer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.BlockRenderLayer;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemRenderer.class)
public abstract class ItemRendererMixin {
    @Shadow
    private ItemStack itemStackMainHand;

    @WrapWithCondition(method = "renderItemSide", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/GlStateManager;depthMask(Z)V"), require = 2)
    private boolean swansong$skipDepthMask(boolean mask) {
        return !SwanSongForge.ENGINE.isInitializedImpl();
    }

    @Inject(method = "updateEquippedItem", at = @At("RETURN"))
    private void swansong$heldItemTranslucent(CallbackInfo ci) {
        if (SwanSongForge.ENGINE.isInitializedImpl()) {
            var translucent = !itemStackMainHand.isEmpty() &&
                              Block.getBlockFromItem(itemStackMainHand.getItem())
                                   .getRenderLayer() == BlockRenderLayer.TRANSLUCENT;
            SwanSongForge.ENGINE.state()
                                .setHeldItemTranslucent(translucent);
        }
    }
}
