package com.ferra13671.cometrenderer.minecraft.mixins;

import com.ferra13671.cometrenderer.CometRenderer;
import com.ferra13671.cometrenderer.buffer.framebuffer.Framebuffer;
import com.ferra13671.cometrenderer.minecraft.CRM;
import com.ferra13671.cometrenderer.minecraft.VAOState;
import com.ferra13671.cometrenderer.minecraft.event.RenderHudCallback;
import com.ferra13671.cometrenderer.minecraft.event.RenderWorldCallback;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
public class GameRendererMixin {

    @Shadow
    @Final
    Minecraft minecraft;

    @Inject(method = "render", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/systems/RenderSystem;clear(IZ)V", ordinal = 1, shift = At.Shift.AFTER))
    public void modifyRenderBeforeGui(DeltaTracker deltaTracker, boolean bl, CallbackInfo ci) {
        VAOState.save();

        if (minecraft.player == null)
            return;

        CometRenderer.disableDepthTest();
        CometRenderer.setDefaultBlend();

        Framebuffer mainFramebuffer = CRM.getMainFramebuffer();
        mainFramebuffer.bind(true);

        RenderHudCallback.EVENT.invoker().onRenderHud();

        CometRenderer.disableBlend();

        mainFramebuffer.clearDepth();
        VAOState.load();
    }

    @Inject(method = "renderLevel", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/LevelRenderer;renderLevel(Lnet/minecraft/client/DeltaTracker;ZLnet/minecraft/client/Camera;Lnet/minecraft/client/renderer/GameRenderer;Lnet/minecraft/client/renderer/LightTexture;Lorg/joml/Matrix4f;Lorg/joml/Matrix4f;)V", shift = At.Shift.AFTER))
    public void modifyRenderLevelAfterRenderLevel(DeltaTracker deltaTracker, CallbackInfo ci, @Local(ordinal = 1) Matrix4f rotationMatrix) {
        if (minecraft.player == null)
            return;

        CometRenderer.setDefaultBlend();
        CRM.getMainFramebuffer().bind(true);
        RenderSystem.getModelViewStack().pushMatrix().mul(rotationMatrix);
        RenderSystem.applyModelViewMatrix();

        RenderWorldCallback.EVENT.invoker().onRenderWorld();

        CometRenderer.disableDepthTest();
        CometRenderer.getDevice().getPipelineStateManager().setDepthMask(true);
        RenderSystem.getModelViewStack().popMatrix();
    }
}
