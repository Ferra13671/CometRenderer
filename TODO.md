# Todo

## Mandatory in 3.2
- [ ] [main] Bug-fixes and edge-cases from 3.1 review
- [ ] [main] Instanced API -> MAINTAINED + javadoc
- [ ] [main] GLProgramSnippet -> MAINTAINED
- [ ] [main] StencilInfo -> MAINTAINED
- [ ] [main] GLProgram: getUniformNullable type-check + updatedUniforms dedup
- [ ] [main] MeshBuilder.attribute primitive overloads + attribute cache

## Optional in 3.2
- [ ] [main] Reuse meshes in example (`World.draw*`) — precondition for clean JFR profiling
- [ ] [main] `drawInstanced` — cache `instanceCount()` in a local
- [ ] [main] `SamplerUniform.setTexture(int)` / `setSampler(int)` — reuse bindables
- [ ] [main] Dynamic buffer update API (`GpuBuffer.setData` / `setSubData`) — precondition for orphaning / PBO / streaming;
- [ ] [main] [gl] Direct GPU copy — `glCopyImageSubData` (`ARB_copy_image`) replaces CPU roundtrip in `GLTexture.drawImage` / `TextureAtlas`; `glCopyBufferSubData` for buffer-to-buffer
- [ ] [main] [gl] Invalidate unused attachments (`glInvalidateFramebuffer` / `ARB_invalidate_subdata`) — depth/stencil after shadow pass, MSAA resolve

## Future

### Performance / profiling
- [ ] [main] JFR profiling round 2 (after 3.2 mandatory fixes)
    - [ ] `GLProgram.bind()` — dirty-flag or dedup for `samplers`/`bufferUniforms` (deferred: currently re-set every bind intentionally to avoid cross-program state desync — revisit carefully)
    - [ ] Remaining hotspots surfaced by JFR on a clean example
- [ ] [main] GpuBuffer pool
- [ ] [main] Uniform loading optimization
    - [ ] Per-uniform update frequency hints (PER_DRAW / PER_FRAME / RARE)
    - [ ] [gl] Batch PER_DRAW + PER_FRAME uniforms into a UBO

### OpenGL backend
- [ ] [main] [gl] `EXT_direct_state_access` (fallback for hardware without ARB DSA)
- [ ] [main] [gl] Persistent mapped buffers
- [ ] [main] [gl] Buffer orphaning fallback (when `ARB_buffer_storage` unavailable: `glBufferData(target, size, nullptr, STREAM_DRAW)` / `glInvalidateBufferData` / `glMapBufferRange(... INVALIDATE_BUFFER_BIT)`) — needs dynamic buffer API first
- [ ] [main] [gl] `ARB_bindless_texture`
- [ ] [main] [gl] `ARB_clip_control` — depth range [-1, 1] -> [0, 1] (modern convention; also improves 16-bit depth precision)
- [ ] [main] [gl] PBO (Pixel Buffer Objects) for async pixel transfer — future streaming / readback
- [ ] [main] [gl] `glClearBufferSubData` (`ARB_clear_buffer_object`) — for indirect buffers / atomic counters (when used)
- [ ] [main] [gl] `GL_CLIENT_STORAGE_BIT` for streaming buffers (when dynamic buffer API appears)
- [ ] [main] [gl] `GL_NV_fill_rectangle` — NVIDIA only, needs quad fallback (fast 2D axis-aligned rects)
- [ ] [main] [gl] Texture compression (`GL_EXT_texture_compression_s3tc` / `GL_ARB_texture_compression_bptc` / `GL_KHR_texture_compression_astc_ldr`)

### Shaders / compiler
- [ ] [main] Compiler API -> MAINTAINED
- [ ] [main] Parallel shader compilation
    - [ ] [gl] `KHR_parallel_shader_compile` / `ARB_parallel_shader_compile`
    - [ ] [gl] Multiple shared contexts
- [ ] [main] SPIR-V support for shader compilation
- [ ] [main] UBO data upload abstraction (`Std140BufferBuilder` -> MAINTAINED, or tighter integration)
- [ ] [better-compiler] Integrate into core and improve
    - [ ] Integrate into core
    - [ ] GLSL code optimization
        - [ ] `std430` instead of `std140` (GLSL 4.30)
        - [ ] `a * b + c` -> `fma(a, b, c)` (GLSL 4.0)
        - [ ] `1.0 / sqrt(x)` -> `inversesqrt(x)`
        - [ ] Matrix-chain reassociation (`mat * mat * mat * vec` -> `mat * (mat * (mat * vec))`) — **do not apply to `invariant` / `precise` vars**
        - [ ] Unroll loops with known trip count
        - [ ] Expand `pow(x, n)` for small non-negative integer n
        - [ ] 16-bit precision for primitives marked with `#halfprecision`
            - [ ] Via `precision highp float;` and `mediump float/vec*` (OpenGL ES / Vulkan only)
            - [ ] Via `GL_EXT_shader_explicit_arithmetic_types_float16`
        - [ ] Pack `in/out` (`vec2 + float + float` -> `vec4`, etc.)
        - [ ] Auto-assign `layout(location = X)`
        - [ ] Compare via squared distance (`distance(p1, p2) > maxDist` -> `dot(d, d) > maxDist * maxDist`; `length(v) > maxDist` -> `dot(v, v) > maxDist * maxDist`) — **only when `maxDist > 0` is known; not for `invariant` / `precise`**
        - [ ] `x / 2.` -> `x * 0.5` (and other powers of two)
        - [ ] **[EXPERIMENTAL]** Synthetic CPU uniforms (e.g. replace `u_Proj * u_View * u_Model` in vertex shader with a precomputed `uniform mat4 _sys_MVP` — CPU computes before draw)

### Architecture / RHI
- [ ] [main] Increase abstraction of public API over graphics API
- [ ] [main] Change public API from global state to PSO
- [ ] [main] Vulkan RHI backend
    - [ ] `IRenderDevice` / `RenderContext` / `CommandBuffer`
    - [ ] `PipelineStateManager` -> per-cmdbuf state recorder (no glGet-equivalents)
    - [ ] `Program` -> VkPipeline + Layout + DescriptorSet
    - [ ] `Framebuffer` -> RenderPass + Framebuffer
    - [ ] Lifetimes: frames in flight / fences
    - [ ] PipelineCache + permutations; descriptor pool
- [ ] [main] Multiple context support
- [ ] [glfw] Multiple windows

### Config / diagnostics
- [ ] [main] Config: additional knobs (`checkFramebufferStatus`, `preferredGlslVersion`, `parallelShaderCompilation`, `strictShaderUniforms`, `useKhrDebug`)

### Build / infrastructure
- [ ] [main] Composite build for minecraft modules
- [ ] [main] Publication to Maven Central

### Modules
- [ ] [better-compiler] See "Shaders / compiler" (integrate, optimizations)
- [ ] [post-effects] Delete or big refactoring
- [ ] [crm] MSDF fonts with a Java generator

## Optional / long-tail
- [ ] [main] Texture 2D array support
- [ ] [main] Multiple color attachments in Framebuffer
- [ ] SDL plugin