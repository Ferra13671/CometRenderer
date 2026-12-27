package com.ferra13671.cometrenderer.device;

import com.ferra13671.cometrenderer.Config;
import com.ferra13671.cometrenderer.device.directstate.ARBDirectStateManager;
import com.ferra13671.cometrenderer.device.directstate.DefaultDirectStateManager;
import com.ferra13671.cometrenderer.device.directstate.DirectStateManager;
import com.ferra13671.cometrenderer.device.state.PipelineStateManager;
import com.ferra13671.cometrenderer.device.state.PipelineStateManagerImpl;
import com.ferra13671.cometrenderer.device.tracking.NoOpResourceTracker;
import com.ferra13671.cometrenderer.device.tracking.ResourceTracker;
import com.ferra13671.cometrenderer.device.tracking.ResourceTrackerImpl;
import com.ferra13671.cometrenderer.glsl.Program;
import com.ferra13671.cometrenderer.glsl.shader.ShaderType;
import com.ferra13671.cometrenderer.utils.GLCapabilities;
import com.ferra13671.cometrenderer.device.vertexformat.ARBVertexFormatManager;
import com.ferra13671.cometrenderer.device.vertexformat.DefaultVertexFormatManager;
import com.ferra13671.cometrenderer.device.vertexformat.VertexFormatManager;
import lombok.Getter;
import lombok.Setter;
import org.apiguardian.api.API;
import org.lwjgl.opengl.*;

import static org.lwjgl.opengl.GL11.*;
import static org.lwjgl.opengl.GL11.GL_NEAREST;
import static org.lwjgl.opengl.GL11.GL_STENCIL_BUFFER_BIT;

/**
 * Низкоуровневое устройство графического API: владелец ресурсных
 * менеджеров и {@code ResourceTracker}.
 * <p>
 * <b>Назначение.</b> Хранит выбранные при инициализации реализации
 * {@link DirectStateManager}, {@link VertexFormatManager},
 * {@link MeshBufferManager}, {@link PipelineStateManager}, а также
 * {@link ResourceTracker} (для подсчёта живых ресурсов). Предоставляет
 * create/delete-методы для ресурсов, координируя их с трекером и
 * PSM-инвалидацией.
 * <p>
 * <b>Выбор реализаций.</b> В конструкторе:
 * <ul>
 *     <li>{@code DirectStateManager} — {@link ARBDirectStateManager}, если
 *         {@code GLCapabilities.supportsDirectStateAccess()}, иначе
 *         {@link DefaultDirectStateManager};</li>
 *     <li>{@code VertexFormatManager} — {@code ARBVertexFormatManager}, если
 *         {@code GLCapabilities.supportsVertexAttributeBindings()}, иначе
 *         {@code DefaultVertexFormatManager};</li>
 *     <li>{@code MeshBufferManager} — {@code MeshBufferManager.ARB}, если
 *         {@code GLCapabilities.supportsBufferStorage()}, иначе
 *         {@code MeshBufferManager.DEFAULT};</li>
 *     <li>{@code ResourceTracker} — {@code ResourceTrackerImpl}, если
 *         {@code Config.isTrackingResources()}, иначе
 *         {@code NoOpResourceTracker.INSTANCE}.</li>
 * </ul>
 * <p>
 * <b>Delete-координация.</b> Методы {@code delete*()} помимо собственно
 * удаления ресурса выполняют:
 * <ul>
 *     <li>снятие с учёта в {@link ResourceTracker} (для счётчиков
 *         {@code CometRenderer.get*Count()});</li>
 *     <li>инвалидацию кэша в {@link PipelineStateManager} через
 *         {@code on*Deleted(id)} — если ресурс был закэширован, запись
 *         сбрасывается, чтобы драйвер не переиспользовал имя
 *         удалённого объекта как «уже привязанное».</li>
 * </ul>
 * Дополнительно {@link #deleteProgram} сбрасывает {@code currentProgram},
 * если удалённая программа была текущей.
 * <p>
 * <b>Мутабельность.</b> Поля-менеджеры имеют {@code @Setter} (Lombok)
 * для возможности подмены (используется в тестах для принудительной
 * проверки default-путей). Обычно пользователю не нужно их менять.
 * <p>
 * <b>Потокобезопасность.</b> Не потокобезопасен. Все вызовы должны
 * происходить из потока, владеющего контекстом графического API.
 *
 * @see DirectStateManager
 * @see VertexFormatManager
 * @see MeshBufferManager
 * @see PipelineStateManager
 * @see ResourceTracker
 */
@Setter
@API(status = API.Status.INTERNAL, since = "3.0")
public class GLDevice {
    @Getter
    private DirectStateManager directStateManager;
    @Getter
    private VertexFormatManager vertexFormatManager;
    @Getter
    private MeshBufferManager meshBufferManager;

    private final ResourceTracker resourceTracker;

    @Getter
    private PipelineStateManager pipelineStateManager = new PipelineStateManagerImpl();

    @Getter
    private Program currentProgram;

    public GLDevice(Config config) {
        this.directStateManager = GLCapabilities.supportsDirectStateAccess() ?
                new ARBDirectStateManager()
                :
                new DefaultDirectStateManager();

        this.vertexFormatManager = GLCapabilities.supportsVertexAttributeBindings() ?
                new ARBVertexFormatManager()
                :
                new DefaultVertexFormatManager();

        this.meshBufferManager = GLCapabilities.supportsBufferStorage() ?
                MeshBufferManager.ARB
                :
                MeshBufferManager.DEFAULT;
        this.resourceTracker = config.isTrackingResources() ?
                new ResourceTrackerImpl()
                :
                NoOpResourceTracker.INSTANCE;
    }

    public int createProgram() {
        int id = GL20.glCreateProgram();
        this.resourceTracker.registerProgram(id);

        return id;
    }

    public void deleteProgram(int id) {
        if (this.currentProgram != null && (this.currentProgram.isClosed() || this.currentProgram.getId() == id))
            this.currentProgram = null;

        GL20.glDeleteProgram(id);
        this.resourceTracker.unregisterProgram(id);
        this.pipelineStateManager.onProgramDeleted(id);
    }

    public int createShader(ShaderType shaderType) {
        int id = GL20.glCreateShader(shaderType.glId);
        this.resourceTracker.registerShader(id);

        return id;
    }

    public void deleteShader(int id) {
        GL20.glDeleteShader(id);
        this.resourceTracker.unregisterShader(id);
    }

    public int createTexture() {
        int id = getDirectStateManager().createTexture();
        this.resourceTracker.registerTexture(id);

        return id;
    }

    public void deleteTexture(int id) {
        GL11.glDeleteTextures(id);
        this.resourceTracker.unregisterTexture(id);
        this.pipelineStateManager.onTextureDeleted(id);
    }

    public int createFramebuffer() {
        int id = getDirectStateManager().createFramebuffer();
        this.resourceTracker.registerFramebuffer(id);

        return id;
    }

    public void deleteFramebuffer(int id) {
        GL30.glDeleteFramebuffers(id);
        this.resourceTracker.unregisterFramebuffer(id);
        this.pipelineStateManager.onFramebufferDeleted(id);
    }

    public int createSampler() {
        int id = getDirectStateManager().createSampler();
        this.resourceTracker.registerSampler(id);

        return id;
    }

    public void deleteSampler(int id) {
        GL33.glDeleteSamplers(id);
        this.resourceTracker.unregisterSampler(id);
        this.pipelineStateManager.onSamplerDeleted(id);
    }

    public int createVertexArray() {
        int id = getDirectStateManager().createVertexArray();
        this.resourceTracker.registerVertexArray(id);

        return id;
    }

    public void deleteVertexArray(int id) {
        GL30.glDeleteVertexArrays(id);
        this.resourceTracker.unregisterVertexArray(id);
        this.pipelineStateManager.onVertexArrayDeleted(id);
    }

    public int createBuffer() {
        return getDirectStateManager().createBuffer();
    }

    public void deleteBuffer(int id) {
        GL15.glDeleteBuffers(id);
        this.pipelineStateManager.onBufferDeleted(id);
    }

    public int getProgramsCount() {
        return this.resourceTracker.getPrograms().size();
    }

    public int getShadersCount() {
        return this.resourceTracker.getShaders().size();
    }

    public int getTexturesCount() {
        return this.resourceTracker.getTextures().size();
    }

    public int getFramebuffersCount() {
        return this.resourceTracker.getFramebuffers().size();
    }

    public int getSamplersCount() {
        return this.resourceTracker.getSamplers().size();
    }

    public int getVertexArraysCount() {
        return this.resourceTracker.getVertexArrays().size();
    }

    public void blitFramebuffer(
            int srcFramebufferId, int srcWidth, int srcHeight,
            int dstFramebufferId, int dstWidth, int dstHeight,
            boolean copyDepth, boolean copyStencil
    ) {
        int mask = GL_COLOR_BUFFER_BIT;
        int filter = GL_LINEAR;

        if (copyDepth) {
            mask = mask | GL_DEPTH_BUFFER_BIT;
            filter = GL_NEAREST;
        }
        if (copyStencil) {
            mask = mask | GL_STENCIL_BUFFER_BIT;
            filter = GL_NEAREST;
        }

        getDirectStateManager().blitFramebuffer(
                srcFramebufferId, dstFramebufferId,
                0, 0, srcWidth, srcHeight,
                0, 0, dstWidth, dstHeight,
                mask, filter
        );
    }
}
