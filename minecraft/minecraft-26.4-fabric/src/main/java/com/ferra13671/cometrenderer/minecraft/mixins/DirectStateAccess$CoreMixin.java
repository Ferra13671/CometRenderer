package com.ferra13671.cometrenderer.minecraft.mixins;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.renderpearl.backend.opengl.DirectStateAccess;
import org.lwjgl.opengl.ARBDirectStateAccess;
import org.lwjgl.opengl.GL12;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(DirectStateAccess.Core.class)
public class DirectStateAccess$CoreMixin {

    @WrapOperation(
            method = "bindFrameBufferTextures",
            at = @At(value = "INVOKE", target = "Lorg/lwjgl/opengl/ARBDirectStateAccess;glNamedFramebufferTexture(IIII)V")
    )
    private void wrapBindFrameBufferTextures(int fbo, int attachment, int texture, int level, Operation<Void> original) {
        original.call(fbo, attachment, texture, resolveSafeLevel(texture, level));
    }

    @Unique
    private static int resolveSafeLevel(int texture, int level) {
        if (texture == 0)
            return 0;

        int maxLevel = ARBDirectStateAccess.glGetTextureParameteri(texture, GL12.GL_TEXTURE_MAX_LEVEL);
        return Math.max(0, Math.min(level, maxLevel));
    }
}
