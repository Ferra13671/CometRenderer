package com.ferra13671.cometrenderer.minecraft.mixins;

import com.ferra13671.cometrenderer.CometRenderer;
import com.ferra13671.cometrenderer.minecraft.CRM;
import com.ferra13671.cometrenderer.minecraft.event.RenderWorldCallback;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.state.GameRenderState;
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
    private Minecraft minecraft;

    @Shadow
    @Final
    private GameRenderState gameRenderState;

    @Inject(method = "renderLevel", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/LevelRenderer;render(Lcom/mojang/blaze3d/resource/GraphicsResourceAllocator;ZLnet/minecraft/client/renderer/state/level/CameraRenderState;Lcom/mojang/renderpearl/api/buffers/GpuBufferSlice;Z)V", shift = At.Shift.AFTER))
    public void modifyRenderLevelAfterRenderLevel(CallbackInfo ci) {
        if (minecraft.player == null)
            return;

        Matrix4f rotationMatrix = this.gameRenderState.levelRenderState.cameraRenderState.viewRotationMatrix;
        CometRenderer.setDefaultBlend();
        // After LevelRenderer.render, vanilla 26.4 leaves face culling disabled (e.g. its fullscreen blit passes),
        // while older versions left it enabled. CRM meshes rely on back-face culling for correct transparency.
        CometRenderer.enableCullFace();
        CRM.getMainFramebuffer().bind(true);
        RenderSystem.getModelViewStack().pushMatrix().mul(rotationMatrix);

        RenderWorldCallback.EVENT.invoker().onRenderWorld();

        RenderSystem.getModelViewStack().popMatrix();
    }
}
