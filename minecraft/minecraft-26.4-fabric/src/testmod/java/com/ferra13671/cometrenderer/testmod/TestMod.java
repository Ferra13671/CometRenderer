package com.ferra13671.cometrenderer.testmod;

import com.ferra13671.cometrenderer.CometRenderer;
import com.ferra13671.cometrenderer.minecraft.CRMInstance;
import com.ferra13671.cometrenderer.minecraft.MinecraftEXT;
import com.ferra13671.cometrenderer.minecraft.RenderColor;
import com.ferra13671.cometrenderer.minecraft.event.AfterInitializeCallback;
import com.ferra13671.cometrenderer.minecraft.event.RenderHudCallback;
import com.ferra13671.cometrenderer.minecraft.event.RenderWorldCallback;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import net.fabricmc.loader.api.entrypoint.PreLaunchEntrypoint;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;

import java.awt.*;

public class TestMod implements PreLaunchEntrypoint, Mc {
    private static final ByteBufferBuilder BUFFER_BUILDER = new ByteBufferBuilder(256);

    private CRMInstance instance;

    @Override
    public void onPreLaunch() {
        AfterInitializeCallback.EVENT.register(() -> {
            instance = new CRMInstance(() -> 1);
            UIRenderTest.init();
        });

        RenderHudCallback.EVENT.register(() -> {
            instance.setupUIMatrix();
            UIRenderTest.draw(
                    MinecraftEXT.getTextureSampler(Minecraft.getInstance().getTextureManager().getTexture(
                        Identifier.fromNamespaceAndPath("minecraft", "textures/block/cobblestone.png")
                    )),
                    createMinecraftTestBuffer(com.ferra13671.cometrenderer.minecraft.CRM.getMainFramebuffer().getWidth() / 2f, com.ferra13671.cometrenderer.minecraft.CRM.getMainFramebuffer().getHeight() - 100, 100, 100)
            );
            instance.restoreUIMatrix();
        });
        RenderWorldCallback.EVENT.register(this::renderBoxes);
    }

    public MeshData createMinecraftTestBuffer(float x1, float y1, float width, float height) {
        BufferBuilder bufferBuilder = new BufferBuilder(BUFFER_BUILDER, PrimitiveTopology.QUADS, DefaultVertexFormat.POSITION);
        bufferBuilder.addVertex(x1, y1, 0);
        bufferBuilder.addVertex(x1, y1 + height, 0);
        bufferBuilder.addVertex(x1 + width, y1 + height, 0);
        bufferBuilder.addVertex(x1 + width, y1, 0);
        return bufferBuilder.buildOrThrow();
    }

    public void renderBoxes() {
        Vec3 vec1 = mc.player.calculateViewVector(mc.player.getXRot(), mc.player.getYRot() + 30).multiply(3, 3, 3);
        Vec3 vec2 = mc.player.calculateViewVector(mc.player.getXRot(), mc.player.getYRot() - 30).multiply(3, 3, 3);

        //Box with depth (White)
        CometRenderer.getDevice().getPipelineStateManager().setDepthTest(true);
        CometRenderer.getDevice().getPipelineStateManager().setDepthMask(false);
        BoxRenderTest.draw(vec1.toVector3f(), RenderColor.WHITE);

        //Box without depth (Cyan)
        CometRenderer.getDevice().getPipelineStateManager().setDepthTest(false);
        BoxRenderTest.draw(vec2.toVector3f(), RenderColor.of(Color.CYAN));
    }
}
