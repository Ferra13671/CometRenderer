package com.ferra13671.cometrenderer.minecraft.mixins;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.renderpearl.backend.opengl.DirectStateAccess;
import org.lwjgl.opengl.ARBDirectStateAccess;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;
import org.lwjgl.opengl.GL30;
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
        int safeLevel = resolveSafeLevel(texture, level);

        if (attachment == GL30.GL_DEPTH_ATTACHMENT && texture != 0 && isCombinedDepthStencil(texture, safeLevel))
            attachment = GL30.GL_DEPTH_STENCIL_ATTACHMENT;


        original.call(fbo, attachment, texture, safeLevel);
    }

    @Unique
    private static boolean isCombinedDepthStencil(int texture, int level) {
        int format = ARBDirectStateAccess.glGetTextureLevelParameteri(texture, level, GL11.GL_TEXTURE_INTERNAL_FORMAT);
        return format == GL30.GL_DEPTH24_STENCIL8 || format == GL30.GL_DEPTH32F_STENCIL8;
    }

    @Unique
    private static int resolveSafeLevel(int texture, int level) {
        if (texture == 0)
            return 0;

        int maxLevel = ARBDirectStateAccess.glGetTextureParameteri(texture, GL12.GL_TEXTURE_MAX_LEVEL);
        return Math.max(0, Math.min(level, maxLevel));
    }
}
