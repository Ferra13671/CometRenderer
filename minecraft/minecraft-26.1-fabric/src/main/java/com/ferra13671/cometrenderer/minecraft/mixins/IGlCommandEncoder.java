package com.ferra13671.cometrenderer.minecraft.mixins;

import com.mojang.blaze3d.opengl.GlProgram;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import org.spongepowered.asm.mixin.Mixin;
import com.mojang.blaze3d.opengl.GlCommandEncoder;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(GlCommandEncoder.class)
public interface IGlCommandEncoder {

    @Accessor("lastProgram")
    void crm$$$setLastProgram(GlProgram id);

    @Accessor("lastPipeline")
    void crm$$$setLastPipeline(RenderPipeline renderPipeline);
}
