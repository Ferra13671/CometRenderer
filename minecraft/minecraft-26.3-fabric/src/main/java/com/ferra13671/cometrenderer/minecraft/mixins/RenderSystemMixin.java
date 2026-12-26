package com.ferra13671.cometrenderer.minecraft.mixins;

import com.ferra13671.cometrenderer.minecraft.CRMController;
import com.ferra13671.cometrenderer.minecraft.event.AfterInitializeCallback;
import com.ferra13671.cometrenderer.minecraft.event.BeforeInitializeCallback;
import com.mojang.blaze3d.platform.MessageBox;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.device.DeviceInfo;
import com.mojang.renderpearl.api.device.GpuDevice;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(RenderSystem.class)
public class RenderSystemMixin {

    @Inject(method = "initRenderer", at = @At("TAIL"))
    private static void modifyInitRender(CallbackInfo ci) {
        GpuDevice device = RenderSystem.getDevice();
        DeviceInfo deviceInfo = device.getDeviceInfo();
        if (!"OpenGL".equals(deviceInfo.backendName())) {
            String message = String.format(
                    """
                    CometRenderer does not support the %s graphics backend yet.
                    
                    Launch the game with OpenGL using --graphicsBackend opengl, or set
                    Options -> Video Settings -> Graphics API to OpenGL, then restart the game.
                    """,
                    deviceInfo.backendName()
            );

            MessageBox.error(message);
            throw new IllegalStateException(message.replace("\n", " "));
        }

        BeforeInitializeCallback.EVENT.invoker().onBeforeInitialize();
        CRMController.initMod();
        AfterInitializeCallback.EVENT.invoker().onAfterInitialize();
    }
}
