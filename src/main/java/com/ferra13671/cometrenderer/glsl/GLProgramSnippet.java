package com.ferra13671.cometrenderer.glsl;

import com.ferra13671.cometrenderer.CometTags;
import com.ferra13671.cometrenderer.utils.tag.Registry;
import com.ferra13671.cometrenderer.utils.tag.Tag;
import org.apiguardian.api.API;

/**
 * Фрагмент программы — заранее собранный набор данных (шейдеры, униформы,
 * теги), который можно применить к любой программе.
 * <p>
 * <b>Назначение.</b> Позволяет описать общую часть нескольких программ
 * один раз и подключать её в билдер программы через
 * {@link GLProgram#builder(GLProgramSnippet...)}. Пример — глобальный
 * шейдерный цвет: {@link com.ferra13671.cometrenderer.CometRenderer#getColorSnippet()}
 * — сниппет, добавляющий униформу {@code shaderColor}.
 * <p>
 * <b>Что копируется.</b> При применении к билдеру переносятся:
 * <ul>
 *     <li>имя программы ({@code NAME}), если задано в сниппете;</li>
 *     <li>прикреплённые шейдеры ({@code COMPILED_SHADERS}) — через
 *         {@link GLProgramBuilder#shader(com.ferra13671.cometrenderer.glsl.shader.GLShader)};</li>
 *     <li>объявления униформ ({@code UNIFORMS}) — через
 *         {@link GLProgramBuilder#uniform(String, com.ferra13671.cometrenderer.glsl.uniform.UniformType)};</li>
 *     <li>вложенные сниппеты ({@code SNIPPETS}) — рекурсивно;</li>
 *     <li>прочие теги — через {@link GLProgramBuilder#tag}.</li>
 * </ul>
 * <p>
 * <b>Создание.</b> Сниппет получают из билдера программы — через
 * {@link GLProgramBuilder#buildSnippet()}:
 * <pre>{@code
 * GLProgramSnippet snippet = GLProgram.builder()
 *         .uniform("shaderColor", UniformType.VEC4)
 *         .buildSnippet();
 * }</pre>
 * Тот же билдер, что и для программы, но вместо {@link GLProgramBuilder#build()}
 * вызывается {@link GLProgramBuilder#buildSnippet()}.
 * <p>
 * <b>Одноразовость.</b> Сниппет можно применять к любому числу программ
 * (переиспользование безопасно, если содержимое реестра не мутируется после
 * создания). {@code Registry} внутри сниппета — копия с теми же тегами, что были в билдере,
 * так что создание сниппета «замораживает» состояние билдера на этот момент, но сам билдер можно использовать дальше.
 *
 * @param registry реестр данных, собранных в билдере программы.
 *
 * @see GLProgram
 * @see GLProgramBuilder#buildSnippet()
 * @see com.ferra13671.cometrenderer.CometRenderer#getColorSnippet()
 */
@API(status = API.Status.EXPERIMENTAL, since = "1.1")
public record GLProgramSnippet(Registry registry) {

    /**
     * Применяет фрагмент к сборщику программы.
     * <p>
     * Вызывается из {@link GLProgramBuilder} при подключении сниппета
     * ({@code GLProgram.builder(snippet)}). Пользователю напрямую не нужен.
     *
     * @param builder сборщик программы.
     */
    @API(status = API.Status.INTERNAL)
    public void applyTo(GLProgramBuilder builder) {
        this.registry.forEachTags(tag ->
                processTag(tag, builder)
        );
    }

    private <T> void processTag(Tag<T> tag, GLProgramBuilder builder) {
        T tagValue = this.registry.get(tag).orElseThrow();

        if (tag == CometTags.SNIPPETS)
            for (GLProgramSnippet snippet : CometTags.SNIPPETS.cast(tagValue))
                snippet.applyTo(builder);
        else
        if (tag == CometTags.NAME)
            builder.name(CometTags.NAME.cast(tagValue));
        else
        if (tag == CometTags.COMPILED_SHADERS)
            CometTags.COMPILED_SHADERS.cast(tagValue).forEach((type, shader) -> builder.shader(shader));
        else
        if (tag == CometTags.UNIFORMS)
            CometTags.UNIFORMS.cast(tagValue).forEach(builder::uniform);
        else
            builder.tag(tag, tagValue);
    }
}