package com.ferra13671.cometrenderer.minecraft.mixins;

import com.mojang.renderpearl.backend.opengl.GlCommandEncoder;
import com.mojang.renderpearl.backend.opengl.GlRenderPipeline;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(GlCommandEncoder.class)
public interface IGlCommandEncoder {

    @Accessor("lastPipeline")
    void crm$$$setLastPipeline(@Nullable GlRenderPipeline renderPipeline);
}
