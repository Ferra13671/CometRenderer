package com.ferra13671.cometrenderer.glsl.compiler;

import com.ferra13671.cometrenderer.CometTags;
import com.ferra13671.cometrenderer.glsl.GLSLLoader;
import com.ferra13671.cometrenderer.utils.tag.Registry;
import lombok.Getter;
import lombok.NonNull;
import org.apiguardian.api.API;

/**
 * Исходный файл шейдера (имя, содержимое, тип, теги), загруженный в память.
 * <p>
 * <b>Назначение.</b> «Сырой» исходник до предобработки и компиляции.
 * Хранит содержимое в памяти и может переиспользоваться — при компиляции
 * нескольких шейдеров (или нескольких экземпляров одного шейдера) загрузка
 * с диска не повторяется.
 * <p>
 * <b>Реестр.</b> Всё состояние хранится в {@link Registry}:
 * <ul>
 *     <li>{@code NAME} — имя файла (immutable);</li>
 *     <li>{@code CONTENT} — {@link GLSLContent} (mutable — расширения
 *         модифицируют содержимое);</li>
 *     <li>{@code TYPE} — тип файла (immutable), по умолчанию
 *         {@link CometCompiler#DEFAULT_GLSL_FILE_ENTRY}.</li>
 * </ul>
 * Дополнительные теги могут быть добавлены расширениями или пользователем.
 * <p>
 * <b>Копирование.</b> Конструктор {@link #GLSLFileEntry(GLSLFileEntry)}
 * создаёт глубокую копию: новый {@link Registry} (копия тегов) и новый
 * {@link GLSLContent} (копия строк). Используется в
 * {@link CometCompiler#compileShader}, чтобы предобработка не портила
 * исходный {@code GLSLFileEntry}.
 * <p>
 * <b>Потокобезопасность.</b> Не потокобезопасен.
 *
 * @see GLSLContent
 * @see CometCompiler
 * @see GLSLLoader
 */
@API(status = API.Status.MAINTAINED, since = "1.8.2")
public class GLSLFileEntry {
    /** Реестр, хранящий всю нужную и дополнительную информацию о контенте. **/
    @Getter
    private final Registry registry;

    /**
     * Создаёт запись с заданными именем, содержимым и типом.
     * <p>
     * {@code NAME} и {@code TYPE} помечаются как immutable; {@code CONTENT} —
     * mutable (расширения могут его менять). Если тег уже присутствует в
     * реестре — используется существующее значение ({@code computeIfAbsent}).
     *
     * @param name имя файла.
     * @param content содержимое.
     * @param type тип файла (обычно {@link CometCompiler#DEFAULT_GLSL_FILE_ENTRY}).
     * @param registry реестр для хранения.
     */
    public GLSLFileEntry(@NonNull String name, GLSLContent content, @NonNull String type, @NonNull Registry registry) {
        this.registry = registry;

        registry.computeIfAbsent(CometTags.NAME, name, true);
        registry.computeIfAbsent(CometTags.CONTENT, content, false);
        registry.computeIfAbsent(CometTags.TYPE, type, true);
    }

    /**
     * Создаёт глубокую копию записи: копирует реестр тегов и содержимое
     * ({@link GLSLContent}).
     * <p>
     * Используется для того, чтобы предобработка не модифицировала исходный
     * {@code GLSLFileEntry} (который может переиспользоваться).
     *
     * @param instance оригинал.
     */
    public GLSLFileEntry(GLSLFileEntry instance) {
        this.registry = new Registry(instance.getRegistry());

        registry.set(CometTags.CONTENT, new GLSLContent(instance.getContent()));
    }

    /**
     * Возвращает имя файла.
     *
     * @return имя файла.
     */
    public String getName() {
        return this.registry.get(CometTags.NAME).orElseThrow();
    }

    /**
     * Возвращает содержимое файла.
     *
     * @return содержимое.
     */
    public GLSLContent getContent() {
        return this.registry.get(CometTags.CONTENT).orElseThrow();
    }

    /**
     * Возвращает тип файла.
     *
     * @return тип файла.
     */
    public String getType() {
        return this.registry.get(CometTags.TYPE).orElseThrow();
    }

    /**
     * Загружает содержимое через указанный загрузчик.
     * <p>
     * Создаёт {@code GLSLFileEntry} с именем {@code name}, типом
     * {@link CometCompiler#DEFAULT_GLSL_FILE_ENTRY} и пустым реестром.
     *
     * @param name имя файла.
     * @param loader загрузчик.
     * @param path путь/источник в терминах загрузчика.
     * @param <T> тип пути.
     * @return загруженная запись.
     */
    public static <T> GLSLFileEntry load(String name, GLSLLoader<T> loader, T path) {
        return new GLSLFileEntry(name, GLSLContent.fromString(loader.getContent(path)), CometCompiler.DEFAULT_GLSL_FILE_ENTRY, new Registry());
    }
}