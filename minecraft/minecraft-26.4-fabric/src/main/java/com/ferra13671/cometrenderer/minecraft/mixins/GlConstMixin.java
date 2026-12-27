package com.ferra13671.cometrenderer.minecraft.mixins;

import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.backend.opengl.GlConst;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(GlConst.class)
public class GlConstMixin {

    @ModifyVariable(method = {"toGlInternalId", "toGlExternalId", "toGlType"}, at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private static GpuFormat redirectDepthToDepthStencil(GpuFormat format) {
        return switch (format) {
            case D32_FLOAT -> GpuFormat.D32_FLOAT_S8_UINT;
            case D16_UNORM -> GpuFormat.D24_UNORM_S8_UINT;
            default -> format;
        };
    }
}
