package com.ferra13671.cometrenderer.minecraft.mixins;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.renderpearl.backend.opengl.DirectStateAccess;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;
import org.lwjgl.opengl.GL30;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(DirectStateAccess.Emulated.class)
public class DirectStateAccessEmulatedMixin {

    @WrapOperation(
            method = "bindFrameBufferTextures",
            at = @At(value = "INVOKE", target = "Lcom/mojang/renderpearl/backend/opengl/GlStateManager;_glFramebufferTexture2D(IIIII)V")
    )
    private void wrapBindFrameBufferTextures(int target, int attachment, int textarget, int texture, int level, Operation<Void> original) {
        int safeLevel = resolveSafeLevel(texture, level);

        if (attachment == GL30.GL_DEPTH_ATTACHMENT && texture != 0 && isCombinedDepthStencil(texture, safeLevel))
            attachment = GL30.GL_DEPTH_STENCIL_ATTACHMENT;


        original.call(target, attachment, textarget, texture, safeLevel);
    }

    @Unique
    private static boolean isCombinedDepthStencil(int texture, int level) {
        int prev = GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, texture);
        int format = GL11.glGetTexLevelParameteri(GL11.GL_TEXTURE_2D, level, GL11.GL_TEXTURE_INTERNAL_FORMAT);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, prev);
        return format == GL30.GL_DEPTH24_STENCIL8 || format == GL30.GL_DEPTH32F_STENCIL8;
    }

    @Unique
    private static int resolveSafeLevel(int texture, int level) {
        if (texture == 0)
            return 0;

        int prev = GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, texture);
        int maxLevel = GL11.glGetTexParameteri(GL11.GL_TEXTURE_2D, GL12.GL_TEXTURE_MAX_LEVEL);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, prev);
        return Math.max(0, Math.min(level, maxLevel));
    }
}
