package com.ferra13671.cometrenderer.scissor;

import com.ferra13671.cometrenderer.CometRenderer;
import org.apiguardian.api.API;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.NoSuchElementException;
import java.util.Objects;

/**
 * Стек областей ножниц (scissor-теста).
 * <p>
 * <b>Назначение.</b> Ограничивает область отрисовки прямоугольником
 * (scissor-область): пиксели за её пределами не растеризуются. Удобно для
 * UI-элементов, отсечения по окну, вложенных областей.
 * <p>
 * <b>Синхронизация с графическим API.</b> При любом изменении стека
 * ({@link #push(ScissorRect)}, {@link #pop()}, {@link #clear()}) состояние
 * синхронизируется немедленно:
 * <ul>
 *     <li>если стек не пуст — scissor-тест включается, применяется верхняя
 *         область;</li>
 *     <li>если стек пуст — scissor-тест отключается.</li>
 * </ul>
 * <b>Важно:</b> стек не применяется автоматически при каждом вызове
 * {@code draw} — состояние выставляется в момент изменения стека. Если
 * пользователь напрямую менял scissor-состояние графического API,
 * синхронизация лежит на нём.
 * <p>
 * <b>Вложенность.</b> Если при {@code push} стек уже не пуст, в стек кладётся
 * пересечение новой области с текущей верхней. Если пересечения нет — кладётся
 * пустая область {@code (0, 0, 0, 0)} (всё отсечено до {@code pop}). Это даёт
 * автоматическое вложение: например, вырезать прямоугольник, внутри него —
 * ещё один, и после {@code pop} вернуться к внешнему.
 * <p>
 * <b>Скоупы.</b> Для временного изменения удобен {@link #scoped(ScissorRect)} —
 * эквивалент {@code push} с автоматическим {@code pop} при закрытии
 * {@link ScissorScope}.
 * <p>
 * <b>Потокобезопасность.</b> Не потокобезопасен.
 *
 * @see ScissorRect
 * @see ScissorScope
 * @see CometRenderer#getScissorStack()
 */
@API(status = API.Status.STABLE, since = "1.1")
public class ScissorStack {
    private final Deque<ScissorRect> stack = new ArrayDeque<>();

    /**
     * Добавляет область ножниц в стек.
     * <p>
     * Если стек не пуст, в стек кладётся пересечение {@code rect} с текущей
     * верхней областью (см. {@link ScissorRect#intersection(ScissorRect)});
     * если пересечения нет — пустая область {@code (0, 0, 0, 0)}.
     * После добавления scissor-тест включается, применяется новая верхняя
     * область.
     *
     * @param rect новая область; не должна быть {@code null}.
     * @return фактически добавленная область — либо {@code rect}, либо его
     *         пересечение с предыдущей верхней, либо {@code (0, 0, 0, 0)}.
     *
     * @throws NullPointerException если {@code rect == null}.
     */
    public ScissorRect push(ScissorRect rect) {
        Objects.requireNonNull(rect, "rect");

        ScissorRect scissorRect = rect;
        if (!this.stack.isEmpty())
            scissorRect = Objects.requireNonNullElse(rect.intersection(peek()), new ScissorRect(0, 0, 0, 0));

        this.stack.push(scissorRect);
        syncState();

        return scissorRect;
    }

    /**
     * Удаляет верхнюю область из стека.
     * <p>
     * После удаления применяется новая верхняя область (если стек не пуст)
     * или scissor-тест отключается (если стек стал пуст).
     *
     * @return удалённая область.
     *
     * @throws NoSuchElementException если стек пуст.
     */
    public ScissorRect pop() {
        ScissorRect r = this.stack.pop();
        syncState();

        return r;
    }

    /**
     * Возвращает верхнюю область стека без удаления.
     *
     * @return верхняя область или {@code null}, если стек пуст.
     */
    @API(status = API.Status.MAINTAINED, since = "3.1")
    public ScissorRect peek() {
        return this.stack.peek();
    }

    /**
     * Проверяет, пуст ли стек.
     *
     * @return {@code true}, если стек пуст.
     */
    @API(status = API.Status.MAINTAINED, since = "3.1")
    public boolean isEmpty() {
        return this.stack.isEmpty();
    }

    /**
     * Возвращает количество областей в стеке.
     *
     * @return размер стека.
     */
    @API(status = API.Status.MAINTAINED, since = "3.1")
    public int size() {
        return this.stack.size();
    }

    /**
     * Очищает стек и отключает scissor-тест.
     */
    @API(status = API.Status.MAINTAINED, since = "3.1")
    public void clear() {
        this.stack.clear();
        syncState();
    }

    /**
     * Создаёт скоуп с добавленной областью ножниц.
     * <p>
     * Эквивалентно {@link #push(ScissorRect)} с автоматическим
     * {@link #pop()} при закрытии {@link ScissorScope}:
     * <pre>{@code
     * try (ScissorScope ignored = ss.scoped(new ScissorRect(0, 0, 100, 100))) {
     *     draw();
     * }
     * }</pre>
     *
     * @param rect область ножниц; не должна быть {@code null}.
     * @return скоуп; закрытие восстанавливает предыдущую область (или
     *         отключает scissor-тест).
     *
     * @throws NullPointerException если {@code rect == null}.
     * @see #push(ScissorRect)
     */
    @API(status = API.Status.MAINTAINED, since = "3.1")
    public ScissorScope scoped(ScissorRect rect) {
        push(rect);
        return this::pop;
    }

    private void syncState() {
        if (!this.stack.isEmpty()) {
            CometRenderer.getDevice().getPipelineStateManager().setScissor(true);
            this.stack.peek().bind();
        } else
            CometRenderer.getDevice().getPipelineStateManager().setScissor(false);
    }
}