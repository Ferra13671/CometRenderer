package com.ferra13671.cometrenderer.minecraft.mixins;

import com.ferra13671.cometrenderer.CometRenderer;
import com.ferra13671.cometrenderer.buffer.framebuffer.Framebuffer;
import com.ferra13671.cometrenderer.minecraft.CRM;
import com.ferra13671.cometrenderer.minecraft.CRMMarkRenderState;
import com.ferra13671.cometrenderer.minecraft.VAOState;
import com.ferra13671.cometrenderer.minecraft.event.RenderHudCallback;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.GuiRenderer;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.StagedVertexBuffer;
import net.minecraft.client.renderer.state.gui.GuiElementRenderState;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;
import java.util.function.Supplier;

@Mixin(GuiRenderer.class)
public abstract class MixinGuiRenderer {

    @Shadow
    private @Nullable RenderPipeline previousPipeline;

    @Shadow
    private @Nullable TextureSetup previousTextureSetup;

    @Shadow
    private @Nullable ScreenRectangle previousScissorArea;

    @Shadow
    private StagedVertexBuffer.Draw previousDraw;

    @Shadow
    protected abstract void executeDrawRange(Supplier<String> label, RenderTarget mainRenderTarget, GpuBufferSlice dynamicTransforms, int startIndex, int endIndex);

    @Shadow
    @Final
    private List<GuiRenderer.Draw> draws;
    @Unique
    private int crm$hudEndDrawIndex;

    @Inject(method = "prepare", at = @At("HEAD"))
    private void crm$resetMarkIndex(CallbackInfo ci) {
        this.crm$hudEndDrawIndex = -1;
    }

    @Inject(method = "addElementToMesh", at = @At("HEAD"), cancellable = true)
    public void modifyAddElementToMesh(GuiElementRenderState elementState, CallbackInfo ci) {
        if (elementState instanceof CRMMarkRenderState) {
            this.previousScissorArea = null;
            this.previousPipeline = null;
            this.previousTextureSetup = null;
            this.previousDraw = null;

            this.crm$hudEndDrawIndex = this.draws.size();
            ci.cancel();
        }
    }

    @Inject(method = "executeDrawRange", at = @At("HEAD"), cancellable = true)
    public void modifyExecuteDrawRange(Supplier<String> label, RenderTarget mainRenderTarget, GpuBufferSlice dynamicTransforms, int startIndex, int endIndex, CallbackInfo ci) {
        int mark = this.crm$hudEndDrawIndex;

        if (mark >= startIndex && mark <= endIndex) {
            this.crm$hudEndDrawIndex = -1;

            if (mark > startIndex)
                this.executeDrawRange(label, mainRenderTarget, dynamicTransforms, startIndex, mark);

            crm$renderCRMUI();

            if (mark < endIndex)
                this.executeDrawRange(label, mainRenderTarget, dynamicTransforms, mark, endIndex);

            ci.cancel();
        }
    }

    @Unique
    private void crm$renderCRMUI() {
        if (Minecraft.getInstance().player == null)
            return;

        VAOState.save();
        CometRenderer.disableDepthTest();
        CometRenderer.setDefaultBlend();

        Framebuffer mainFramebuffer = CRM.getMainFramebuffer();

        mainFramebuffer.bind(true);
        mainFramebuffer.clearDepth();

        RenderHudCallback.EVENT.invoker().onRenderHud();

        mainFramebuffer.clearDepth();
        VAOState.load();
    }
}
