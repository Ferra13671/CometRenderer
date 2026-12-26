package com.ferra13671.cometrenderer.minecraft;

import com.ferra13671.cometrenderer.CometRenderer;
import com.ferra13671.cometrenderer.buffer.BufferTarget;
import com.ferra13671.cometrenderer.device.state.PipelineStateManager;
import com.ferra13671.cometrenderer.utils.GLCapabilities;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexFormatElement;
import com.mojang.renderpearl.backend.opengl.GlBuffer;
import com.mojang.renderpearl.backend.opengl.GlConst;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import org.jspecify.annotations.Nullable;
import org.lwjgl.opengl.ARBVertexAttribBinding;
import org.lwjgl.opengl.GL33C;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public abstract class VertexArrayCache {
	protected final PipelineStateManager stateManager;

	protected VertexArrayCache(PipelineStateManager stateManager) {
		this.stateManager = stateManager;
	}

	public static VertexArrayCache create() {
		PipelineStateManager psm = CometRenderer.getDevice().getPipelineStateManager();

		if (GLCapabilities.supportsVertexAttributeBindings()) {
			return new Separate(psm);
		} else {
			return new Emulated(psm);
		}
	}

	public abstract void bindVertexArray(VertexFormat format, @Nullable GlBuffer vertexBuffer);

	@Environment(EnvType.CLIENT)
	private static class Emulated extends VertexArrayCache {
		private final Map<VertexFormat, VertexArray> cache = new HashMap<>();

		public Emulated(PipelineStateManager stateManager) {
			super(stateManager);
		}

		@Override
		public void bindVertexArray(final VertexFormat format, @Nullable final GlBuffer vertexBuffer) {
			VertexArray vertexArray = this.cache.get(format);
			if (vertexArray == null) {
				int id = GL33C.glGenVertexArrays();
				this.stateManager.bindVAO(id);
				if (vertexBuffer != null) {
					this.stateManager.bindBuffer(
							BufferTarget.ARRAY_BUFFER,
							vertexBuffer.handle()
					);
					setupCombinedAttributes(format, true);
				}

				VertexArray vao = new VertexArray(id, format, vertexBuffer);
				this.cache.put(format, vao);
			} else {
				this.stateManager.bindVAO(vertexArray.id);
				if (vertexBuffer != null && vertexArray.lastVertexBuffer != vertexBuffer) {
					this.stateManager.bindBuffer(
							BufferTarget.ARRAY_BUFFER,
							vertexBuffer.handle()
					);
					vertexArray.lastVertexBuffer = vertexBuffer;
					setupCombinedAttributes(format, false);
				}
			}
		}

		private static void setupCombinedAttributes(final VertexFormat format, final boolean enable) {
			int vertexSize = format.getVertexSize();
			List<VertexFormatElement> elements = format.getElements();

			for (int i = 0; i < elements.size(); i++) {
				VertexFormatElement element = elements.get(i);
				if (enable) {
					GL33C.glEnableVertexAttribArray(i);
				}

				int glExternalId = GlConst.toGlExternalId(element.format());
				int glType = GlConst.toGlType(element.format());
				int channelCount = GlConst.glFormatChannelCount(glExternalId);

				if (GlConst.isGlFormatInteger(glExternalId)) {
					GL33C.glVertexAttribIPointer(i, channelCount, glType, vertexSize, element.offset());
				} else {
					GL33C.glVertexAttribPointer(i, channelCount, glType, GlConst.isFormatNormalized(element.format()), vertexSize, element.offset());
				}
			}
		}
	}

	@Environment(EnvType.CLIENT)
	private static class Separate extends VertexArrayCache {
		private final Map<VertexFormat, VertexArray> cache = new HashMap<>();
		private final boolean needsMesaWorkaround;

		public Separate(PipelineStateManager stateManager) {
			super(stateManager);

			if ("Mesa".equals(GL33C.glGetString(GL33C.GL_VENDOR))) {
				String version = GL33C.glGetString(GL33C.GL_VERSION);
				this.needsMesaWorkaround = version != null && (version.contains("25.0.0") || version.contains("25.0.1") || version.contains("25.0.2"));
			} else {
				this.needsMesaWorkaround = false;
			}
		}

		@Override
		public void bindVertexArray(final VertexFormat format, @Nullable final GlBuffer vertexBuffer) {
			VertexArray vertexArray = this.cache.get(format);
			if (vertexArray != null) {
				this.stateManager.bindVAO(vertexArray.id);
				if (vertexBuffer != null && vertexArray.lastVertexBuffer != vertexBuffer) {
					if (this.needsMesaWorkaround && vertexArray.lastVertexBuffer != null && vertexArray.lastVertexBuffer.handle() == vertexBuffer.handle()) {
						ARBVertexAttribBinding.glBindVertexBuffer(0, 0, 0L, 0);
					}

					ARBVertexAttribBinding.glBindVertexBuffer(0, vertexBuffer.handle(), 0L, format.getVertexSize());
					vertexArray.lastVertexBuffer = vertexBuffer;
				}
			} else {
				int id = GL33C.glGenVertexArrays();
				this.stateManager.bindVAO(id);
				if (vertexBuffer != null) {
					List<VertexFormatElement> elements = format.getElements();

					for (int i = 0; i < elements.size(); i++) {
						VertexFormatElement element = elements.get(i);
						GL33C.glEnableVertexAttribArray(i);

						int glExternalId = GlConst.toGlExternalId(element.format());
						int glType = GlConst.toGlType(element.format());
						int channelCount = GlConst.glFormatChannelCount(glExternalId);

						if (GlConst.isGlFormatInteger(glExternalId)) {
							ARBVertexAttribBinding.glVertexAttribIFormat(i, channelCount, glType, element.offset());
						} else {
							ARBVertexAttribBinding.glVertexAttribFormat(i, channelCount, glType, GlConst.isFormatNormalized(element.format()), element.offset());
						}

						ARBVertexAttribBinding.glVertexAttribBinding(i, 0);
					}

					ARBVertexAttribBinding.glBindVertexBuffer(0, vertexBuffer.handle(), 0L, format.getVertexSize());
				}

				VertexArray vao = new VertexArray(id, format, vertexBuffer);
				this.cache.put(format, vao);
			}
		}
	}

	@Environment(EnvType.CLIENT)
	public static class VertexArray {
		final int id;
		final VertexFormat format;
		@Nullable
		GlBuffer lastVertexBuffer;

		private VertexArray(final int id, final VertexFormat format, @Nullable final GlBuffer lastVertexBuffer) {
			this.id = id;
			this.format = format;
			this.lastVertexBuffer = lastVertexBuffer;
		}
	}
}
