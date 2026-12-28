package com.ferra13671.cometrenderer.buffer;

import com.ferra13671.cometrenderer.CometRenderer;
import com.ferra13671.cometrenderer.utils.Bindable;
import lombok.Getter;
import org.apiguardian.api.API;

import java.nio.ByteBuffer;

/**
 * Буффер, хранящийся на GPU и используемый в различных направлениях.
 * <p>
 * <b>Назначение.</b> Обёртка над GPU-буфером: хранит его идентификатор,
 * {@link BufferTarget} (роль в конвейере) и {@link BufferUsage} (подсказка
 * API о частоте использования). Создаётся либо с готовыми данными
 * ({@link #GpuBuffer(ByteBuffer, BufferUsage, BufferTarget, boolean)}), либо
 * пустым с заданной ёмкостью
 * ({@link #GpuBuffer(int, BufferUsage, BufferTarget)}).
 * <p>
 * <b>Владение ресурсом.</b> {@code GpuBuffer} владеет идентификатором
 * буфера в графическом API. {@link #close()} освобождает его через
 * {@code GLDevice.deleteBuffer} (что также инвалидирует кэш
 * {@code PipelineStateManager}, если буфер был закэширован как привязанный).
 * <p>
 * <b>Жизненный цикл.</b> После {@link #close()} буфер нельзя использовать:
 * {@link #getId()} и {@link #bind()} бросают {@link IllegalStateException}.
 * {@code close()} идемпотентен.
 * <p>
 * <b>Потокобезопасность.</b> Не потокобезопасен. Все операции — из потока
 * графического API.
 *
 * @see BufferTarget
 * @see BufferUsage
 * @see com.ferra13671.cometrenderer.device.GLDevice
 */
@API(status = API.Status.MAINTAINED, since = "1.7.1")
public class GpuBuffer implements Bindable, AutoCloseable {
    /** Айди буффера в графическом API. **/
    private final int id;
    /** Тип использования буффера. **/
    @Getter
    private final BufferUsage usage;
    /** Тип цели использования буффера. **/
    @Getter
    private final BufferTarget target;
    /** Закрыт буффер или нет. **/
    private boolean closed = false;

    /**
     * Создаёт буфер с готовыми данными.
     * <p>
     * Если {@code meshBuffer == true}, данные загружаются через
     * {@code MeshBufferManager} — на DSA/bufferStorage-пути это создаёт
     * <b>immutable</b>-хранилище ({@code glBufferStorage}), что подходит
     * для мешей и индексных буферов (данные один раз — потом только
     * чтение). Если {@code false} — через {@code DirectStateManager.bufferData}
     * (mutable-хранилище, {@code glBufferData}).
     * <p>
     * <b>Внимание:</b> для immutable-буфера повторная загрузка данных
     * (например, через {@code bufferData}) приведёт к ошибке
     * {@code GL_INVALID_OPERATION}. Если планируется обновлять содержимое —
     * используйте {@code meshBuffer == false}.
     *
     * @param data информация, которая будет добавлена в GPU буффер.
     * @param usage тип использования буффера.
     * @param target тип цели использования буффера.
     * @param meshBuffer использовать ли путь mesh-буфера
     *                   (immutable storage на bufferStorage-пути).
     */
    public GpuBuffer(ByteBuffer data, BufferUsage usage, BufferTarget target, boolean meshBuffer) {
        this(usage, target);

        if (meshBuffer)
            CometRenderer.getDevice().getMeshBufferManager().allocateMeshBuffer(this, data);
        else
            CometRenderer.getDevice().getDirectStateManager().bufferData(this, data);
    }

    /**
     * Создаёт пустой буфер заданной ёмкости.
     * <p>
     * Данные не загружаются — выделяется только хранилище указанного размера
     * (содержимое не определено). Полезно для буферов, которые будут
     * заполняться позже (например, через {@code bufferSubData} или
     * {@code glBufferStorage} с флагами).
     *
     * @param capacity размер буффера в байтах.
     * @param usage тип использования буффера.
     * @param target тип цели использования буффера.
     */
    public GpuBuffer(int capacity, BufferUsage usage, BufferTarget target) {
        this(usage, target);

        CometRenderer.getDevice().getDirectStateManager().bufferData(this, capacity);
    }

    private GpuBuffer(BufferUsage usage, BufferTarget target) {
        this.id = CometRenderer.getDevice().createBuffer();
        this.usage = usage;
        this.target = target;
    }

    /**
     * Возвращает идентификатор буфера в графическом API.
     *
     * @return идентификатор буфера.
     *
     * @throws IllegalStateException если буфер закрыт.
     */
    public int getId() {
        assertClosed();

        return this.id;
    }

    /**
     * Привязывает буфер к его {@link #getTarget() цели}.
     * <p>
     * Привязка идёт через {@code PipelineStateManager} (с кэшированием).
     * Для {@link BufferTarget#ELEMENT_ARRAY_BUFFER} привязка всегда
     * выполняется явно (EAB привязан к VAO, кэшировать между VAO нельзя).
     *
     * @throws IllegalStateException если буфер закрыт.
     */
    @Override
    public void bind() {
        assertClosed();

        CometRenderer.getDevice().getPipelineStateManager().bindBuffer(this.target, this.id);
    }

    private void assertClosed() {
        if (this.closed)
            throw new IllegalStateException("GpuBuffer is closed.");
    }

    /**
     * Освобождает ресурсы буфера.
     * <p>
     * Идемпотентен: повторные вызовы не дают эффекта. После закрытия
     * {@link #getId()} и {@link #bind()} бросают {@link IllegalStateException}.
     */
    @Override
    public void close() {
        if (!this.closed)
            CometRenderer.getDevice().deleteBuffer(getId());
        this.closed = true;
    }
}