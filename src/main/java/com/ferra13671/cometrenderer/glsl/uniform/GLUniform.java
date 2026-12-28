package com.ferra13671.cometrenderer.glsl.uniform;

import com.ferra13671.cometrenderer.glsl.GLProgram;
import com.ferra13671.cometrenderer.glsl.uniform.uniforms.SamplerUniform;
import lombok.*;
import org.apiguardian.api.API;

/**
 * Униформа программы ({@link GLProgram}) — параметр, через который CPU
 * передаёт данные в шейдер.
 * <p>
 * <b>Назначение.</b> Униформа хранит значение, которое при загрузке
 * программы ({@link GLProgram#bind()}) передаётся в активную программу.
 * Конкретный тип значения определяется подклассом: скаляры
 * ({@code FloatUniform}, {@code IntUniform}), векторы, матрицы, массивы,
 * семплер ({@link SamplerUniform}), uniform-буфер
 * ({@link com.ferra13671.cometrenderer.glsl.uniform.uniforms.buffer.BufferUniform}).
 * <p>
 * <b>Жизненный цикл.</b> Униформы принадлежат программе: создаются при
 * сборке программы и живут до её закрытия. После
 * {@link GLProgram#close()} операции на униформе (например,
 * {@code set(...)} у матричных, {@code upload()}) бросают
 * {@link IllegalStateException}.
 * <p>
 * <b>Загрузка в программу.</b> Изменения униформы через {@code set(...)}
 * не отправляются в графический API немедленно — они накапливаются в
 * списке обновлённых униформ программы и загружаются при следующем
 * {@link GLProgram#bind()}. Это позволяет настраивать несколько униформ
 * подряд без промежуточных вызовов API.
 * <p>
 * <b>Направление данных.</b> В шейдере значение униформы доступно только
 * для чтения — изменить его можно лишь со стороны CPU (через {@code set}).
 *
 * @see GLProgram
 * @see UniformType
 * @see com.ferra13671.cometrenderer.glsl.uniform.uniforms.OneTypeGLUniform
 */
@Getter
@RequiredArgsConstructor
@API(status = API.Status.STABLE, since = "1.1")
public abstract class GLUniform {
    /** Имя униформы (совпадает с именем переменной в шейдере). **/
    @NonNull
    protected final String name;
    /** Локация униформы в графическом API. **/
    @API(status = API.Status.INTERNAL)
    protected final int location;
    /** Программа ({@link GLProgram}), к которой привязана униформа. **/
    @API(status = API.Status.INTERNAL)
    @Setter
    protected GLProgram program = null;

    /**
     * Загружает текущее значение униформы в активную программу.
     * <p>
     * Вызывается из {@link GLProgram#bind()} — для обновлённых униформ,
     * семплеров и buffer-униформ. Напрямую пользователем не вызывается.
     */
    @API(status = API.Status.INTERNAL)
    public abstract void upload();

    /**
     * Освобождает нативные ресурсы униформы (если они есть).
     * <p>
     * Вызывается из {@link GLProgram#close()} для каждой униформы программы.
     * Реализации должны быть идемпотентны.
     */
    @API(status = API.Status.INTERNAL, since = "3.1")
    public void closeInternal() {}
}