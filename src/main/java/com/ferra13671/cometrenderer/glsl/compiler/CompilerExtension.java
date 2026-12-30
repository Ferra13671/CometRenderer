package com.ferra13671.cometrenderer.glsl.compiler;

import com.ferra13671.cometrenderer.utils.tag.Registry;
import lombok.AllArgsConstructor;
import lombok.Getter;
import org.apiguardian.api.API;

import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Расширение компилятора — хук, вмешивающийся в предобработку шейдеров и
 * сборку билдера.
 * <p>
 * <b>Назначение.</b> Позволяет подключать к библиотеке дополнительную
 * логику на этапе компиляции без модификации исходного кода шейдеров руками
 * пользователя. Типичные сценарии:
 * <ul>
 *     <li>инъекция кода/макросов в шейдер (например, подключение общих
 *         сниппетов, дефайнов);</li>
 *     <li>регистрация regex-расширений для точечной модификации исходника
 *         ({@link RegexCompilerExtension});</li>
 *     <li>добавление униформ/тегов в билдер шейдера или программы
 *         ({@link #onCreateGLSLBuilder}).</li>
 * </ul>
 * <p>
 * <b>Жизненный цикл.</b> Экземпляр регистрируется глобально через
 * {@link CometCompiler#addExtensions}. Применяется ко всем шейдерам/программам,
 * собираемым после регистрации. Расширения с одинаковым именем перезаписывают
 * друг друга (см. {@code Warnings.onDoubleCompilerExtensionAddition}).
 * <p>
 * <b>Порядок вызова.</b>
 * <ol>
 *     <li>{@link #onCreateGLSLBuilder} — при создании
 *         {@code GLShaderBuilder} (и, аналогично, {@code GLProgramBuilder});
 *         здесь расширение может добавить в {@code builderRegistry} теги,
 *         которые потом будут доступны на следующих этапах;</li>
 *     <li>{@link #processCompile} — при обработке содержимого конкретного
 *         шейдера (после удаления комментариев и regex-расширений);
 *         здесь расширение может модифицировать исходник (через
 *         {@code GLSLContent} в {@code shaderRegistry}) и добавить
 *         униформы/теги в {@code programRegistry}.</li>
 * </ol>
 * <p>
 * <b>Потокобезопасность.</b> Не потокобезопасен. Не вызывайте методы
 * расширения из нескольких потоков одновременно.
 *
 * @see CometCompiler#addExtensions(CompilerExtension...)
 * @see RegexCompilerExtension
 */
@AllArgsConstructor
@API(status = API.Status.EXPERIMENTAL, since = "1.9")
public class CompilerExtension {
    /** Имя расширения — уникальный ключ регистрации в {@link CometCompiler}. */
    @Getter
    private final String name;
    private final Set<RegexCompilerExtension> regexExtensions = new HashSet<>();

    /**
     * Вызывается при обработке содержимого шейдера.
     * <p>
     * Может модифицировать исходник через {@code GLSLContent} в
     * {@code shaderRegistry} (тег {@code CONTENT}) и/или добавить
     * униформы/теги в {@code programRegistry}. К моменту вызова:
     * <ul>
     *     <li>комментарии уже удалены ({@code CometCompiler.removeComments});</li>
     *     <li>regex-расширения уже применены
     *         ({@link RegexCompilerProcessor#processContent});</li>
     *     <li>расширения вызываются в порядке регистрации.</li>
     * </ul>
     * Базовая реализация — no-op.
     *
     * @param shaderRegistry реестр шейдера (содержит {@code CONTENT}, может
     *                       быть модифицирован).
     * @param programRegistry реестр билдера (в который можно добавить
     *                        {@code UNIFORMS} и другие теги).
     */
    public void processCompile(Registry shaderRegistry, Registry programRegistry) {}

    /**
     * Вызывается при создании {@code GLShaderBuilder} (и
     * {@code GLProgramBuilder}) — до того, как пользователь начал что-то
     * добавлять в билдер.
     * <p>
     * Позволяет заранее подготовить {@code builderRegistry}: добавить
     * теги, расширить список {@code TAGS_TO_COPY} (чтобы кастомные теги
     * переезжали в реестр шейдера), объявить общие униформы.
     * <p>
     * Базовая реализация — no-op.
     *
     * @param builderRegistry реестр создаваемого билдера.
     */
    public void onCreateGLSLBuilder(Registry builderRegistry) {}

    /**
     * Регистрирует regex-расширения, применяемые в
     * {@link RegexCompilerProcessor#processContent}.
     * <p>
     * Защищённый метод — предназначен для вызова из конструктора наследника.
     *
     * @param extensions regex-расширения.
     */
    protected void registerRegexExtensions(RegexCompilerExtension... extensions) {
        this.regexExtensions.addAll(List.of(extensions));
    }

    /**
     * Возвращает зарегистрированные regex-расширения этого расширения
     * (в порядке добавления).
     *
     * @return неизменяемое множество regex-расширений.
     */
    public Set<RegexCompilerExtension> getRegexExtensions() {
        return Collections.unmodifiableSet(this.regexExtensions);
    }
}