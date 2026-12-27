package testing.test;

import com.ferra13671.cometrenderer.CometRenderer;
import com.ferra13671.cometrenderer.buffer.BufferTarget;
import com.ferra13671.cometrenderer.buffer.BufferUsage;
import com.ferra13671.cometrenderer.buffer.GpuBuffer;
import com.ferra13671.cometrenderer.buffer.allocator.AllocatorPool;
import com.ferra13671.cometrenderer.buffer.allocator.IAllocator;
import com.ferra13671.cometrenderer.buffer.framebuffer.FramebufferImpl;
import com.ferra13671.cometrenderer.glsl.GLProgram;
import com.ferra13671.cometrenderer.vertex.DrawMode;
import com.ferra13671.cometrenderer.vertex.attribute.VertexAttributeType;
import com.ferra13671.cometrenderer.vertex.format.VertexFormat;
import com.ferra13671.cometrenderer.vertex.format.VertexFormatType;
import com.ferra13671.cometrenderer.vertex.format.instanced.InstancedVertexFormat;
import com.ferra13671.cometrenderer.vertex.mesh.IMesh;
import com.ferra13671.cometrenderer.vertex.mesh.InstancedMesh;
import com.ferra13671.cometrenderer.vertex.mesh.Mesh;
import com.ferra13671.cometrenderer.vertex.mesh.MeshBuilder;
import org.lwjgl.system.MemoryUtil;
import testing.TestGroup;

import java.awt.*;
import java.nio.ByteBuffer;

import static testing.EngineTestSupport.*;
import static testing.TestRunner.*;
import static testing.TestRunner.assertEquals;
import static testing.TestRunner.assertFalse;
import static testing.TestRunner.assertTrue;

public class BufferAndMeshTestGroup extends TestGroup {

    public BufferAndMeshTestGroup() {
        super("Buffers / VertexFormat / Mesh / Instanced");

        add("VertexFormat attributes/offsets/toBuilder/removeAttribute", () -> {
            VertexFormat fmt = VertexFormat.builder(VertexFormatType.PerVertex)
                    .attribute("Color", VertexAttributeType.VECTOR_4_FLOAT, 1)
                    .attribute("Tex", VertexAttributeType.VECTOR_2_FLOAT, 1)
                    .build();
            try {
                assertTrue(fmt.hasAttribute("Position"), "has Position");
                assertTrue(fmt.hasAttribute("Color"), "has Color");
                assertTrue(fmt.hasAttribute("Tex"), "has Tex");
                assertFalse(fmt.hasAttribute("Missing"), "no Missing");
                assertThrows(Throwable.class, () -> fmt.getAttribute("Missing"), "getAttribute missing");

                int posOff = fmt.getAttribute("Position").getOffset();
                int colOff = fmt.getAttribute("Color").getOffset();
                int texOff = fmt.getAttribute("Tex").getOffset();
                assertEquals(0, posOff, "position offset");
                assertEquals(12, colOff, "color offset");
                assertEquals(28, texOff, "tex offset");
                assertEquals(36, fmt.getVertexSize(), "vertex size");

                VertexFormat withoutColor = fmt.toBuilder().removeAttribute("Color").build();
                try {
                    assertFalse(withoutColor.hasAttribute("Color"), "Color removed");
                    assertTrue(withoutColor.hasAttribute("Tex"), "Tex remains");
                    assertEquals(20, withoutColor.getVertexSize(), "size after removal");
                } finally {
                    closeVertexFormat(withoutColor);
                }
            } finally {
                closeVertexFormat(fmt);
            }
        });

        add("GpuBuffer bind/close lifecycle", () -> {
            GpuBuffer buf = new GpuBuffer(64, BufferUsage.STATIC_DRAW, BufferTarget.ARRAY_BUFFER);
            try {
                buf.bind();
                assertNoGlError("bind buffer");
            } finally {
                closeBuffer(buf);
            }
            assertThrows(IllegalStateException.class, buf::bind, "bind after close");
            buf.close(); // idempotent
        });

        add("GpuBuffer meshBuffer path (ARB/default manager)", () -> {
            ByteBuffer data = MemoryUtil.memAlloc(16);
            try {
                data.putFloat(0f).putFloat(0f).putFloat(0f).putFloat(1f);
                data.flip();
                GpuBuffer buf = new GpuBuffer(data, BufferUsage.STATIC_DRAW, BufferTarget.ARRAY_BUFFER, true);
                closeBuffer(buf);
                assertNoGlError("mesh buffer path");
            } finally {
                MemoryUtil.memFree(data);
            }
        });

        add("MeshBuilder empty buildNullable/build", () -> {
            MeshBuilder mb = Mesh.builder(DrawMode.TRIANGLES, VertexFormat.POSITION);
            assertNull(mb.buildNullable(), "empty buildNullable -> null");
            assertThrows(IllegalStateException.class, mb::buildNullable, "already built");

            assertThrows(IllegalStateException.class,
                    () -> Mesh.builder(DrawMode.TRIANGLES, VertexFormat.POSITION).build(),
                    "empty build throws");
        });

        add("MeshBuilder incomplete vertex structure throws (manual allocator)", () -> {
            IAllocator alloc = CometRenderer.getAllocatorPool().acquire(1024);
            try {
                MeshBuilder mb = Mesh.builder(alloc, DrawMode.TRIANGLES, VertexFormat.POSITION_COLOR, false);
                mb.vertex(0f, 0f, 0f); // Color missing
                assertThrows(Throwable.class, mb::buildNullable, "incomplete vertex structure");
            } finally {
                alloc.close();
            }
        });

        add("MeshBuilder unknown attribute throws (manual allocator)", () -> {
            IAllocator alloc = CometRenderer.getAllocatorPool().acquire(1024);
            try {
                MeshBuilder mb = Mesh.builder(alloc, DrawMode.TRIANGLES, VertexFormat.POSITION_COLOR, false);
                assertThrows(Throwable.class,
                        () -> mb.attribute("NoSuchAttr", VertexAttributeType.FLOAT, 1f),
                        "unknown attribute");
            } finally {
                alloc.close();
            }
        });

        add("MeshBuilder already-built guard", () -> {
            IAllocator alloc = CometRenderer.getAllocatorPool().acquire(1024);
            Mesh mesh = null;
            try {
                MeshBuilder mb = Mesh.builder(alloc, DrawMode.TRIANGLES, VertexFormat.POSITION, false);
                mb.vertex(0f, 0f, 0f);
                mesh = mb.buildNullable();
                assertNotNull(mesh, "mesh built");
                assertThrows(IllegalStateException.class, mb::buildNullable, "second buildNullable");
            } finally {
                closeMesh(mesh);
                alloc.close();
            }
        });

        add("Mesh QUADS creates index count", () -> {
            IMesh mesh = CometRenderer.createMesh(DrawMode.QUADS, VertexFormat.POSITION, b -> b
                    .vertex(-1f, -1f, 0f)
                    .vertex(1f, -1f, 0f)
                    .vertex(1f, 1f, 0f)
                    .vertex(-1f, 1f, 0f));
            try {
                assertNotNull(mesh, "mesh");
                assertEquals(4, mesh.getVertexCount(), "vertex count");
                assertTrue(mesh.getIndexCount() > 0, "index count");
                assertNotNull(mesh.getDrawMode().indexBufferGenerator(), "QUADS index generator");
            } finally {
                closeMesh(mesh);
            }
        });

        add("InstancedVertexFormat rejects wrong format types", () -> {
            assertThrows(Throwable.class,
                    () -> new InstancedVertexFormat(VertexFormat.POSITION, VertexFormat.POSITION),
                    "perInstance must be PerInstance");
            assertThrows(Throwable.class,
                    () -> new InstancedVertexFormat(
                            VertexFormat.builder(VertexFormatType.PerInstance).build(),
                            VertexFormat.POSITION),
                    "perVertex must be PerVertex");
        });

        add("InstancedMesh validation", () -> {
            VertexFormat perInstFmt = VertexFormat.builder(VertexFormatType.PerInstance)
                    .attribute("Dummy", VertexAttributeType.VECTOR_3_FLOAT, 1)
                    .build();
            InstancedVertexFormat instFmt = new InstancedVertexFormat(VertexFormat.POSITION, perInstFmt);

            IMesh pv = CometRenderer.createMesh(DrawMode.TRIANGLES, VertexFormat.POSITION, b -> b
                    .vertex(-0.5f, -0.5f, 0f)
                    .vertex(0.5f, -0.5f, 0f)
                    .vertex(0f, 0.5f, 0f));
            IMesh pi = CometRenderer.createMesh(DrawMode.QUADS, perInstFmt, b -> {
                b.beginInstance().attribute("Dummy", VertexAttributeType.FLOAT, 0f, 0f, 0f);
                b.beginInstance().attribute("Dummy", VertexAttributeType.FLOAT, 0f, 0f, 0f);
            });
            InstancedVertexFormat mismatchFormat = new InstancedVertexFormat(VertexFormat.POSITION_COLOR, perInstFmt);

            try {
                // wrong per-vertex mesh type
                assertThrows(Throwable.class, () -> new InstancedMesh(pi, pi, instFmt, 1),
                        "perVertexMesh must be PerVertex");

                // instanceCount > available (available = 2)
                assertThrows(Throwable.class, () -> new InstancedMesh(pv, pi, instFmt, 3),
                        "instanceCount too large");
                assertThrows(Throwable.class, () -> new InstancedMesh(pv, pi, instFmt, -1),
                        "instanceCount negative");

                // vertexFormat mismatch
                assertThrows(Throwable.class, () -> new InstancedMesh(pv, pi, mismatchFormat, 1),
                        "vertexFormat mismatch");

                // nulls
                assertThrows(NullPointerException.class, () -> new InstancedMesh(null, pi, instFmt, 1),
                        "null perVertexMesh");
                assertThrows(NullPointerException.class, () -> new InstancedMesh(pv, null, instFmt, 1),
                        "null perInstanceMesh");
                assertThrows(NullPointerException.class, () -> new InstancedMesh(pv, pi, null, 1),
                        "null vertexFormat");

                // valid with close flags false
                InstancedMesh valid = new InstancedMesh(pv, pi, instFmt, 1, false, false);
                valid.close(); // no meshes closed
                valid.close(); // idempotent
            } finally {
                closeInstancedFormat(mismatchFormat);
                closeMesh(pi);
                closeMesh(pv);
                closeInstancedFormat(instFmt);
                closeVertexFormat(perInstFmt);
            }
        });


        add("GpuBuffer getId after close throws", () -> {
            GpuBuffer buf = new GpuBuffer(64, BufferUsage.STATIC_DRAW, BufferTarget.ARRAY_BUFFER);
            int idBefore = buf.getId();
            assertTrue(idBefore > 0, "id before close");
            buf.close();
            assertThrows(IllegalStateException.class, buf::getId, "getId after close");
            buf.close(); // идемпотентно
        });


        add("IndexBufferGenerator close then reuse (QUADS)", () -> {
            resetRendererState();
            GLProgram program = createSolidColorProgram("quads_reuse_prog", 1f, 0f, 0f, 1f);
            FramebufferImpl fb = createTestFramebuffer("quads_reuse_fb", 16, 16, Color.BLACK, false, false);
            IMesh mesh = CometRenderer.createMesh(DrawMode.QUADS, VertexFormat.POSITION, b -> b
                    .vertex(-1f, -1f, 0f).vertex(1f, -1f, 0f)
                    .vertex(1f, 1f, 0f).vertex(-1f, 1f, 0f));
            try {
                prepareRenderTarget(fb);
                CometRenderer.setCurrentProgram(program);
                CometRenderer.draw(mesh, false);       // первая отрисовка — создаёт буфер индексов

                DrawMode.QUADS.close();                // сбрасывает indexBuffer и size

                fb.clearColor();
                CometRenderer.draw(mesh, false);       // должна пересоздать, без NPE

                assertNoGlError("IndexBufferGenerator close+reuse");
                int[] px = readPixelRGBA(fb, 8, 8);
                assertTrue(px[0] > 200 && px[1] < 50,
                        "red after reuse, got " + java.util.Arrays.toString(px));
            } finally {
                closeMesh(mesh);
                closeProgram(program);
                closeFramebuffer(fb);
            }
        });

        add("AllocatorPool returns most recently released allocator", () -> {
            resetRendererState();
            AllocatorPool pool = CometRenderer.getAllocatorPool();
            IAllocator a = pool.acquire(64);
            a.close();
            IAllocator b = pool.acquire(64);
            try {
                assertSame(a, b, "LIFO: most recently released allocator is reused");
            } finally {
                b.close();
            }
        });

        addLeakCheck();
    }
}
