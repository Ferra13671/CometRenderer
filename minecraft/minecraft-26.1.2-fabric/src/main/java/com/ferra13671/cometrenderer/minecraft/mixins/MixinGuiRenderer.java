package com.ferra13671.cometrenderer.minecraft.mixins;

import com.ferra13671.cometrenderer.CometRenderer;
import com.ferra13671.cometrenderer.buffer.framebuffer.Framebuffer;
import com.ferra13671.cometrenderer.minecraft.CRM;
import com.ferra13671.cometrenderer.minecraft.CRMMarkRenderState;
import com.ferra13671.cometrenderer.minecraft.VAOState;
import com.ferra13671.cometrenderer.minecraft.event.RenderHudCallback;
import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.GuiRenderer;
import net.minecraft.client.gui.render.TextureSetup;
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
    protected abstract void recordMesh(BufferBuilder bufferBuilder, RenderPipeline renderPipeline, TextureSetup textureSetup, @Nullable ScreenRectangle screenRectangle);

    @Shadow
    private @Nullable BufferBuilder bufferBuilder;

    @Shadow
    private @Nullable RenderPipeline previousPipeline;

    @Shadow
    private @Nullable TextureSetup previousTextureSetup;

    @Shadow
    private @Nullable ScreenRectangle previousScissorArea;

    @Shadow
    @Final
    private List<GuiRenderer.MeshToDraw> meshesToDraw;


    @Shadow
    protected abstract void executeDrawRange(Supplier<String> supplier, RenderTarget renderTarget, GpuBufferSlice gpuBufferSlice, GpuBufferSlice gpuBufferSlice2, GpuBuffer gpuBuffer, VertexFormat.IndexType indexType, int i, int j);

    @Unique
    private int crm$hudEndDrawIndex;

    @Inject(method = "prepare", at = @At("HEAD"))
    private void crm$resetMarkIndex(CallbackInfo ci) {
        this.crm$hudEndDrawIndex = -1;
    }

    @Inject(method = "addElementToMesh", at = @At("HEAD"), cancellable = true)
    public void modifyAddElementToMesh(GuiElementRenderState elementState, CallbackInfo ci) {
        if (elementState instanceof CRMMarkRenderState) {
            if (this.bufferBuilder != null) {
                this.recordMesh(this.bufferBuilder, this.previousPipeline, this.previousTextureSetup, this.previousScissorArea);
                this.bufferBuilder = null;
                this.previousPipeline = null;
                this.previousTextureSetup = null;
                this.previousScissorArea = null;
            }

            this.crm$hudEndDrawIndex = this.meshesToDraw.size();
            ci.cancel();
        }
    }

    @Inject(method = "executeDrawRange", at = @At("HEAD"), cancellable = true)
    public void modifyExecuteDrawRange(Supplier<String> label, RenderTarget mainRenderTarget, GpuBufferSlice fogBuffer, GpuBufferSlice dynamicTransforms, GpuBuffer indexBuffer, VertexFormat.IndexType indexType, int startIndex, int endIndex, CallbackInfo ci) {
        int mark = this.crm$hudEndDrawIndex;

        if (mark >= startIndex && mark <= endIndex) {
            this.crm$hudEndDrawIndex = -1;

            if (mark > startIndex)
                this.executeDrawRange(label, mainRenderTarget, fogBuffer, dynamicTransforms, indexBuffer, indexType, startIndex, mark);

            crm$renderCRMUI();

            this.executeDrawRange(label, mainRenderTarget, fogBuffer, dynamicTransforms, indexBuffer, indexType, mark, endIndex);

            ci.cancel();
        }
    }

    @Unique
    private void crm$renderCRMUI() {
        if (Minecraft.getInstance().player == null) {
            return;
        }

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
