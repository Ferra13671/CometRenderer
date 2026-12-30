package com.ferra13671.cometrenderer.glsl.compiler;

import com.ferra13671.cometrenderer.CometTags;
import com.ferra13671.cometrenderer.utils.tag.Registry;
import lombok.experimental.UtilityClass;
import org.apiguardian.api.API;

import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.regex.Matcher;

/**
 * Применяет все зарегистрированные {@link RegexCompilerExtension} к
 * содержимому шейдера.
 * <p>
 * <b>Алгоритм.</b> Собирает все regex-расширения из всех
 * {@link CompilerExtension} (в порядке регистрации; {@link LinkedHashSet}),
 * затем в цикле:
 * <ul>
 *     <li>для каждого расширения ищет совпадения {@link RegexCompilerExtension#getPattern()};</li>
 *     <li>вызывает {@link RegexCompilerExtension#processMatch};</li>
 *     <li>если тот вернул {@code true} — цикл перезапускается (содержимое
 *         изменилось, могли появиться новые совпадения);</li>
 *     <li>если {@code false} — конкретный фрагмент добавляется в
 *         {@code exclusions} и больше не обрабатывается.</li>
 * </ul>
 * Цикл завершается, когда ни одно расширение не изменило содержимое.
 * <p>
 * <b>Exclusions.</b> Список исключений (по строке совпадения) — защита от
 * бесконечного цикла: если расширение говорит «не изменил» на этом
 * фрагменте, при следующем проходе тот же фрагмент не будет обрабатываться
 * повторно. Исключения <b>не сбрасываются</b> между итерациями цикла — это
 * важно для termination.
 * <p>
 * <b>Удаление комментариев.</b> В конце (после всех расширений) вызывается
 * {@link CometCompiler#removeComments} — чтобы удалить комментарии, которые
 * могли быть добавлены расширениями или остались после их обработки.
 * <p>
 * <b>EXPERIMENTAL.</b> API и алгоритм могут меняться.
 *
 * @see RegexCompilerExtension
 * @see CompilerExtension
 * @see CometCompiler#processContent(Registry, Registry)
 */
//TODO testing
@API(status = API.Status.EXPERIMENTAL, since = "2.8")
@UtilityClass
public class RegexCompilerProcessor {

    /**
     * Применяет все зарегистрированные regex-расширения к содержимому шейдера,
     * затем удаляет комментарии.
     *
     * @param glslFileRegistry реестр шейдера (содержит {@code CONTENT}).
     * @param builderRegistry реестр билдера (передаётся в
     *                        {@link RegexCompilerExtension#processMatch}).
     */
    public void processContent(Registry glslFileRegistry, Registry builderRegistry) {
        GLSLContent content = glslFileRegistry.get(CometTags.CONTENT).orElseThrow();

        Set<RegexCompilerExtension> extensions = new LinkedHashSet<>();
        for (CompilerExtension e : CometCompiler.getExtensions())
            extensions.addAll(e.getRegexExtensions());

        if (!extensions.isEmpty())
            processExtensions(extensions, content, glslFileRegistry, builderRegistry);

        CometCompiler.removeComments(glslFileRegistry);
    }

    private void processExtensions(Set<RegexCompilerExtension> extensions, GLSLContent content, Registry glslFileRegistry, Registry builderRegistry) {
        Set<String> exclusions = new HashSet<>();

        boolean needProcessing = true;
        while (needProcessing) {
            needProcessing = false;

            for (RegexCompilerExtension extension : extensions) {
                Matcher matcher = extension.getPattern().matcher(content.concatLines());

                while (matcher.find()) {
                    String fullMatch = matcher.group();

                    if (exclusions.contains(fullMatch)) {
                        continue;
                    }

                    boolean processed = extension.processMatch(matcher, content, glslFileRegistry, builderRegistry);

                    if (!processed) {
                        exclusions.add(fullMatch);
                    } else {
                        needProcessing = true;
                        break;
                    }
                }

                if (needProcessing)
                    break;
            }
        }
    }
}