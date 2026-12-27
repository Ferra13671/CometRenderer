package com.ferra13671.cometrenderer.minecraft.mixins;

import com.mojang.renderpearl.api.GpuFormat;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(GpuFormat.class)
public class GpuFormatMixin {

    @Unique
    private boolean crm$$$hasStencil;

    @Inject(method = "<clinit>", at = @At("RETURN"))
    private static void initStencilFlags(CallbackInfo ci) {
        ((GpuFormatMixin) (Object) GpuFormat.D32_FLOAT).crm$$$hasStencil = true;
        ((GpuFormatMixin) (Object) GpuFormat.D16_UNORM).crm$$$hasStencil = true;
    }

    @Inject(method = "hasStencilAspect", at = @At("RETURN"), cancellable = true)
    private void enableStencilAspect(CallbackInfoReturnable<Boolean> cir) {
        if (this.crm$$$hasStencil)
            cir.setReturnValue(true);
    }
}
