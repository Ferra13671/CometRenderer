package com.ferra13671.cometrenderer.buffer.allocator;

import org.apiguardian.api.API;

import java.nio.ByteBuffer;

/**
 * Аллокатор памяти для сборки данных на стороне CPU.
 * <p>
 * <b>Назначение.</b> Предоставляет область памяти, в которую можно
 * записывать данные (например, вершины меша) до их загрузки в GPU-буфер.
 * Обычно используется
 * {@link com.ferra13671.cometrenderer.vertex.mesh.MeshBuilder} при сборке
 * мешей; аллокаторы по умолчанию поставляет {@link AllocatorPool}.
 * <p>
 * <b>Модель использования.</b> Пользователь выделяет участки через
 * {@link #allocate(int)}, записывает в них данные (по возвращённому
 * адресу или через {@link #getBuffer()}), затем либо передаёт результат
 * в GPU-буфер, либо сбрасывает аллокатор через {@link #clear()} для
 * повторного использования.
 * <p>
 * <b>Жизненный цикл.</b> После {@link #close()} аллокатор нельзя
 * использовать: операции бросают {@link IllegalStateException}.
 * Реализации должны быть идемпотентны по {@code close()}. Что именно
 * происходит при {@code close()} — освобождение памяти или её возврат в
 * пул — деталь реализации, снаружи не различимая.
 * <p>
 * <b>Потокобезопасность.</b> Контракт не требует потокобезопасности:
 * используйте один экземпляр в одном потоке.
 *
 * @see com.ferra13671.cometrenderer.vertex.mesh.MeshBuilder
 * @see AllocatorPool
 */
@API(status = API.Status.MAINTAINED, since = "2.1")
public interface IAllocator {

    /**
     * Выделяет участок памяти заданного размера.
     * <p>
     * Возвращает нативный адрес начала участка; по этому адресу можно
     * писать через {@code MemoryUtil.memPut*} либо через
     * {@link #getBuffer()}. Выделенные участки не пересекаются и идут в
     * порядке выделения.
     * <p>
     * Если выделить запрошенный размер невозможно — бросается
     * {@link com.ferra13671.cometrenderer.exceptions.impl.AllocatorOverflowException}.
     *
     * @param size размер участка в байтах.
     * @return нативный адрес начала участка.
     *
     * @throws com.ferra13671.cometrenderer.exceptions.CometException если
     *         выделить участок невозможно.
     * @throws IllegalStateException если аллокатор закрыт.
     */
    long allocate(int size);

    /**
     * Проверяет, пуст ли аллокатор (не выделено ни одного участка).
     *
     * @return {@code true}, если аллокатор пуст.
     *
     * @throws IllegalStateException если аллокатор закрыт.
     */
    boolean isEmpty();

    /**
     * Сбрасывает аллокатор в пустое состояние.
     * <p>
     * После вызова {@code clear()} аллокатор эквивалентен только что
     * созданному: {@link #isEmpty()} возвращает {@code true}, а следующие
     * {@link #allocate(int)} начинают выделение заново, переиспользуя уже
     * имеющуюся память.
     *
     * @throws IllegalStateException если аллокатор закрыт.
     */
    void clear();

    /**
     * Возвращает {@link ByteBuffer}-view поверх выделенных данных.
     * <p>
     * После вызова буфер настроен для чтения всех выделенных данных:
     * {@code position() == 0}, {@code limit()} равен суммарному размеру
     * выделенных участков. Это позволяет передать результат напрямую в
     * {@code GpuBuffer} / {@code bufferData}.
     * <p>
     * <b>Внимание:</b> возвращаемый буфер — view, а не копия. Мутация его
     * {@code position} не сказывается на аллокаторе (при следующем
     * {@code getBuffer()} позиция сбрасывается в 0), но дальнейшие
     * {@code allocate} или {@code clear} могут сделать ранее полученный
     * view невалидным или перекрыть его данные. Обычно {@code getBuffer()}
     * вызывается один раз — после завершения сборки.
     *
     * @return view над выделенными данными.
     *
     * @throws IllegalStateException если аллокатор закрыт.
     */
    ByteBuffer getBuffer();

    /**
     * Освобождает ресурсы аллокатора.
     * <p>
     * После {@code close()} аллокатор нельзя использовать: операции
     * бросают {@link IllegalStateException}. Реализации должны быть
     * идемпотентны: повторный вызов не даёт эффекта.
     */
    void close();
}