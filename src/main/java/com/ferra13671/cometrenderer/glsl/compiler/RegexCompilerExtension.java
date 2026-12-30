package com.ferra13671.cometrenderer.glsl.compiler;

import com.ferra13671.cometrenderer.utils.tag.Registry;
import lombok.AllArgsConstructor;
import lombok.Getter;
import org.apiguardian.api.API;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Regex-расширение компилятора — точечная модификация исходника шейдера по
 * шаблону.
 * <p>
 * <b>Назначение.</b> В отличие от {@link CompilerExtension#processCompile}
 * (который получает всё содержимое шейдера), regex-расширение срабатывает на
 * каждое вхождение своего {@link #getPattern() шаблона} и может заменить
 * найденный фрагмент на что-то другое. Удобно для:
 * <ul>
 *     <li>замены ключевых слов/конструкций (например, {@code #include} → код);</li>
 *     <li>автоматической инъекции {@code layout(location = ...)};</li>
 *     <li>оптимизации выражений.</li>
 * </ul>
 * <p>
 * <b>Обработка.</b> {@link RegexCompilerProcessor} циклически применяет
 * расширения (в порядке регистрации), пока не останется ни одного совпадения:
 * <ol>
 *     <li>находит совпадение {@code pattern};</li>
 *     <li>вызывает {@link #processMatch};</li>
 *     <li>если метод вернул {@code true} — содержимое изменено, цикл
 *         перезапускается (могут появиться новые совпадения);</li>
 *     <li>если вернул {@code false} — это совпадение добавляется в список
 *         исключений и больше не обрабатывается (защита от бесконечного цикла).</li>
 * </ol>
 * <b>Важно:</b> {@code processMatch} должен возвращать {@code true} только
 * если он <b>фактически</b> изменил содержимое; иначе бесконечный цикл.
 * <p>
 * <b>EXPERIMENTAL.</b> API может меняться.
 *
 * @see CompilerExtension
 * @see RegexCompilerProcessor
 */
@API(status = API.Status.EXPERIMENTAL, since = "2.8")
@AllArgsConstructor
public abstract class RegexCompilerExtension {
    /** Шаблон, по которому ищутся совпадения в исходнике. */
    @Getter
    private final Pattern pattern;

    /**
     * Обрабатывает одно совпадение шаблона.
     * <p>
     * Если метод модифицирует {@code content} (через {@link GLSLContent#set}),
     * он должен вернуть {@code true} — тогда процессор перезапустит проход
     * (см. контракт класса). Возврат {@code false} означает «совпадение
     * обработано, но содержимое не изменилось» — оно запоминается как
     * исключение.
     *
     * @param matcher matcher совпадения (состояние: {@code find()} уже
     *                вызван, доступны {@code group(...)}, {@code start()},
     *                {@code end()}).
     * @param content содержимое шейдера (мутируется через {@code set}).
     * @param glslFileRegistry реестр шейдера (можно читать/писать теги).
     * @param builderRegistry реестр билдера (можно читать/писать теги).
     * @return {@code true}, если содержимое было изменено (нужен перезапуск
     *         прохода); {@code false} — если нет (добавить совпадение в
     *         исключения).
     */
    public abstract boolean processMatch(Matcher matcher, GLSLContent content, Registry glslFileRegistry, Registry builderRegistry);
}