package com.ferra13671.cometrenderer.vertex.mesh;

import com.ferra13671.cometrenderer.vertex.attribute.VertexAttributeType;
import org.apiguardian.api.API;
import org.joml.Matrix4f;

/**
 * Объект, собирающий вершины в цельный меш.
 * <p>
 * <b>Назначение.</b> Builder для {@link IMesh}: пользователь добавляет
 * вершины через {@link #vertex(float, float, float)} и атрибуты через
 * {@link #attribute(String, VertexAttributeType, Object...)}, после чего
 * вызывает {@link #build()} (или {@link #buildNullable()}) для получения
 * меша.
 * <p>
 * <b>Порядок и полнота.</b> Порядок атрибутов должен соответствовать
 * {@link com.ferra13671.cometrenderer.vertex.format.VertexFormat}: каждый
 * required-атрибут формата должен быть установлен через {@code attribute(...)}
 * до перехода к следующей вершине ({@code vertex(...)}). Неполная вершина
 * (не все required-атрибуты установлены) — ошибка
 * ({@link com.ferra13671.cometrenderer.exceptions.impl.vertex.VertexStructureException}).
 * <p>
 * <b>После сборки.</b> Builder одноразовый: после {@code build} /
 * {@code buildNullable} повторный вызов бросает {@link IllegalStateException}.
 * Аллокатор, из которого собирался меш, при этом закрывается (если
 * {@code closeAllocatorAfterBuild}) или очищается.
 * <p>
 * <b>Инстансинг.</b> Для форматов типа
 * {@link com.ferra13671.cometrenderer.vertex.format.VertexFormatType#PerInstance}
 * используйте {@link #beginInstance()} вместо {@code vertex(...)} — это
 * начинает новый инстанс (вершину per-instance данных).
 * <p>
 * <b>Потокобезопасность.</b> Экземпляр билдера не потокобезопасен: не
 * вызывайте его методы одновременно из разных потоков. При этом разные
 * экземпляры можно использовать в разных потоках для параллельной сборки
 * разных мешей (каждый поток — свой билдер): запись вершин и атрибутов в
 * нативную память не требует контекста графического API. Единственное
 * ограничение — методы {@link #build()} и {@link #buildNullable()} должны
 * вызываться в потоке графического API, так как создают
 * {@link com.ferra13671.cometrenderer.buffer.GpuBuffer} (требует активного
 * контекста).
 *
 * @see IMesh
 * @see Mesh
 * @see com.ferra13671.cometrenderer.vertex.format.VertexFormat
 */
@API(status = API.Status.MAINTAINED, since = "1.7")
public interface IMeshBuilder {

    /**
     * Собирает меш.
     * <p>
     * Эквивалентно {@link #buildNullable()} с проверкой: если меш пуст
     * (нет вершин или пустой аллокатор), бросает {@link IllegalStateException}.
     *
     * @return собранный меш (не {@code null}).
     *
     * @throws IllegalStateException если в билдере нет вершин или builder уже был
     *         собран.
     */
    IMesh build();

    /**
     * Собирает меш, возвращая {@code null} для пустого билдера.
     * <p>
     * В отличие от {@link #build()}, не бросает исключение, если в билдер не
     * было добавлено ни одной вершины (или аллокатор пуст) — в этом случае
     * возвращается {@code null}.
     *
     * @return собранный меш, либо {@code null}, если в билдере нет вершин.
     *
     * @throws IllegalStateException если builder уже был собран (повторный вызов).
     */
    IMesh buildNullable();

    /**
     * Начинает новый инстанс в сборщике меша.
     * <p>
     * Доступен только для форматов с {@link com.ferra13671.cometrenderer.vertex.format.VertexFormatType#PerInstance}
     *
     * @return сборщик меша.
     */
    @API(status = API.Status.EXPERIMENTAL, since = "3.1")
    IMeshBuilder beginInstance();

    /**
     * Начинает новую вершину в сборщике меша.
     * <p>
     * Доступен только для форматов с {@link com.ferra13671.cometrenderer.vertex.format.VertexFormatType#PerVertex}
     *
     * @param x координата вершины по X.
     * @param y координата вершины по Y.
     * @param z координата вершины по Z.
     * @return сборщик меша.
     */
    IMeshBuilder vertex(float x, float y, float z);

    /**
     * Начинает новую вершину в сборщике меша.
     * <p>
     * Доступен только для форматов с {@link com.ferra13671.cometrenderer.vertex.format.VertexFormatType#PerVertex}
     *
     * @param matrix4f матрица, обрабатывающая координаты вершины.
     * @param x координата вершины по X.
     * @param y координата вершины по Y.
     * @param z координата вершины по Z.
     * @return сборщик меша.
     */
    IMeshBuilder vertex(Matrix4f matrix4f, float x, float y, float z);

    /**
     * Добавляет атрибут к последней созданной вершине в сборщике.
     * <p>
     * Если атрибут с таким именем отсутствует в формате вершины — бросается
     * {@link com.ferra13671.cometrenderer.exceptions.impl.vertex.NoSuchVertexAttributeException}
     * (через {@code VertexFormat.getAttribute(name)}). Если вершина ещё не
     * начата (не вызывался {@code vertex}) — {@link IllegalStateException}.
     * <p>
     * Повторный вызов для того же атрибута в текущей вершине — no-op
     * (бит маски атрибута уже снят).
     *
     * @param name имя атрибута.
     * @param attributeType тип атрибута.
     * @param values значения атрибута.
     * @return сборщик меша.
     * @param <S> тип значений, передаваемых в атрибут.
     */
    <S> IMeshBuilder attribute(String name, VertexAttributeType<S> attributeType, S... values);
}