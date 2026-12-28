package com.ferra13671.cometrenderer.glsl;

import com.ferra13671.cometrenderer.Exceptions;
import org.apiguardian.api.API;
import org.jetbrains.annotations.NotNull;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.stream.Collectors;

/**
 * Загрузчик исходного кода GLSL.
 * <p>
 * Абстракция над источником текста шейдера: строка ({@link #STRING}),
 * ресурс в classpath ({@link #IN_JAR}), URI/URL ({@link #URI}), поток
 * ({@link #INPUT_STREAM}). Используется в
 * {@link com.ferra13671.cometrenderer.glsl.shader.GLShaderBuilder#info}
 * для указания откуда брать исходник.
 * <p>
 * <b>Обработка ошибок.</b> {@link #load(Object)} может бросить любое
 * исключение (IOException, NPE при отсутствии ресурса и т.п.);
 * {@link #getContent(Object)} ловит его и оборачивает в
 * {@link com.ferra13671.cometrenderer.exceptions.impl.LoadGLSLContentException}.
 * <p>
 * <b>Расширение.</b> Наследники могут реализовать свою стратегию загрузки
 * (например, чтение из нестандартного хранилища).
 *
 * @param <T> тип «пути» — параметр, передаваемый в {@link #load(Object)}.
 *
 * @see com.ferra13671.cometrenderer.glsl.shader.GLShaderBuilder#info(String, GLSLLoader, Object, com.ferra13671.cometrenderer.glsl.shader.ShaderType)
 * @see com.ferra13671.cometrenderer.glsl.compiler.GLSLFileEntry
 */
@API(status = API.Status.MAINTAINED, since = "1.1")
public abstract class GLSLLoader<T> {
    /**
     * Загрузчик из {@link InputStream}: читает поток до конца и закрывает его.
     * Полезен для нестандартных источников (файлы, сетевые ресурсы и т.п.).
     */
    public static final GLSLLoader<InputStream> INPUT_STREAM = new GLSLLoader<>() {
        @Override
        public @NotNull String load(InputStream path) throws Exception {
            String content = new BufferedReader(new InputStreamReader(path, StandardCharsets.UTF_8)).lines().collect(Collectors.joining("\n"));
            path.close();
            return content;
        }
    };
    /**
     * Загрузчик ресурса из classpath (через {@code ClassLoader.getResourceAsStream}).
     * <p>
     * {@code path} — имя ресурса, как его ожидает {@code ClassLoader}
     * (например, {@code "shaders/basic.glsl"}).
     */
    public static final GLSLLoader<String> IN_JAR = new GLSLLoader<>() {
        //TODO resource not found exception (inputStream == null)
        @Override
        public @NotNull String load(String path) throws Exception {
            InputStream inputStream = getClass().getClassLoader().getResourceAsStream(path);

            return INPUT_STREAM.load(inputStream);
        }
    };
    /**
     * Загрузчик по URI/URL — открывает поток по указанному адресу и читает его.
     */
    public static final GLSLLoader<URI> URI = new GLSLLoader<>() {
        @Override
        public @NotNull String load(URI path) throws Exception {
            InputStream inputStream = path.toURL().openStream();

            return INPUT_STREAM.load(inputStream);
        }
    };
    /**
     * Прямая строка: {@code path} и есть содержимое шейдера.
     * <p>
     * Удобно для шейдеров, заданных inline (в коде, текстовых блоках и т.п.).
     */
    public static final GLSLLoader<String> STRING = new GLSLLoader<>() {
        @Override
        public @NotNull String load(String path) {
            return path;
        }
    };

    /**
     * Загружает содержимое, оборачивая любые исключения в
     * {@link com.ferra13671.cometrenderer.exceptions.impl.LoadGLSLContentException}.
     *
     * @param path путь/источник в терминах конкретного загрузчика.
     * @return содержимое шейдера.
     *
     * @throws com.ferra13671.cometrenderer.exceptions.CometException если
     *         загрузка не удалась.
     */
    @API(status = API.Status.MAINTAINED, since = "1.9")
    public @NotNull String getContent(T path) {
        String content;
        try {
            content = load(path);
        } catch (Exception e) {
            throw Exceptions.loadGLSLContentFailed(e);
        }
        return content;
    }

    /**
     * Загружает содержимое шейдера.
     *
     * @param path путь/источник в терминах конкретного загрузчика.
     * @return содержимое шейдера.
     * @throws Exception при ошибке загрузки (пробрасывается в
     *         {@link #getContent(Object)}, где оборачивается).
     */
    @API(status = API.Status.MAINTAINED, since = "1.9")
    public abstract @NotNull String load(T path) throws Exception;
}