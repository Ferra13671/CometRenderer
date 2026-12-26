package com.ferra13671.cometrenderer.minecraft;

import com.ferra13671.cometrenderer.utils.GLCapabilities;
import com.mojang.renderpearl.api.vertex.VertexFormat;
import com.mojang.renderpearl.api.vertex.VertexFormatElement;
import com.mojang.renderpearl.backend.opengl.GlBuffer;
import com.mojang.renderpearl.backend.opengl.GlConst;
import com.mojang.renderpearl.backend.opengl.GlStateManager;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import org.jspecify.annotations.Nullable;
import org.lwjgl.opengl.ARBVertexAttribBinding;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL33C;

public abstract class VertexArrayCache {

	public static VertexArrayCache create() {
		if (GLCapabilities.supportsVertexAttributeBindings()) {
			return new VertexArrayCache.Separate();
		} else {
			return new VertexArrayCache.Emulated();
		}
	}

	public abstract void bindVertexArray(VertexFormat format, @Nullable GlBuffer vertexBuffer);

	@Environment(EnvType.CLIENT)
	private static class Emulated extends VertexArrayCache {
		private final Map<VertexFormat, VertexArrayCache.VertexArray> cache = new HashMap<>();

		@Override
		public void bindVertexArray(final VertexFormat format, @Nullable final GlBuffer vertexBuffer) {
			VertexArrayCache.VertexArray vertexArray = this.cache.get(format);
			if (vertexArray == null) {
				int id = GL33C.glGenVertexArrays();
				GlStateManager._glBindVertexArray(id);
				if (vertexBuffer != null) {
					GlStateManager._glBindBuffer(GL15.GL_ARRAY_BUFFER, vertexBuffer.handle());
					setupCombinedAttributes(format, true);
				}

				VertexArrayCache.VertexArray vao = new VertexArrayCache.VertexArray(id, format, vertexBuffer);
				this.cache.put(format, vao);
			} else {
				GlStateManager._glBindVertexArray(vertexArray.id);
				if (vertexBuffer != null && vertexArray.lastVertexBuffer != vertexBuffer) {
					GlStateManager._glBindBuffer(GL15.GL_ARRAY_BUFFER, vertexBuffer.handle());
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
		private final Map<VertexFormat, VertexArrayCache.VertexArray> cache = new HashMap<>();
		private final boolean needsMesaWorkaround;

		public Separate() {
			if ("Mesa".equals(GL33C.glGetString(GL33C.GL_VENDOR))) {
				String version = GL33C.glGetString(GL33C.GL_VERSION);
				this.needsMesaWorkaround = version != null && (version.contains("25.0.0") || version.contains("25.0.1") || version.contains("25.0.2"));
			} else {
				this.needsMesaWorkaround = false;
			}
		}

		@Override
		public void bindVertexArray(final VertexFormat format, @Nullable final GlBuffer vertexBuffer) {
			VertexArrayCache.VertexArray vertexArray = this.cache.get(format);
			if (vertexArray != null) {
				GlStateManager._glBindVertexArray(vertexArray.id);
				if (vertexBuffer != null && vertexArray.lastVertexBuffer != vertexBuffer) {
					if (this.needsMesaWorkaround && vertexArray.lastVertexBuffer != null && vertexArray.lastVertexBuffer.handle() == vertexBuffer.handle()) {
						ARBVertexAttribBinding.glBindVertexBuffer(0, 0, 0L, 0);
					}

					ARBVertexAttribBinding.glBindVertexBuffer(0, vertexBuffer.handle(), 0L, format.getVertexSize());
					vertexArray.lastVertexBuffer = vertexBuffer;
				}
			} else {
				int id = GL33C.glGenVertexArrays();
				GlStateManager._glBindVertexArray(id);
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

				VertexArrayCache.VertexArray vao = new VertexArrayCache.VertexArray(id, format, vertexBuffer);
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
