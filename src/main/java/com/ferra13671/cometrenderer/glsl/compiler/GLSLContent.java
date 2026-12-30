package com.ferra13671.cometrenderer.glsl.compiler;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;
import org.apiguardian.api.API;

import java.util.Arrays;

/**
 * Содержимое GLSL-файла, представленное в виде массива строк.
 * <p>
 * <b>Назначение.</b> Промежуточное представление исходника шейдера в
 * предобработке ({@link CometCompiler#processContent}): строки удобно
 * модифицировать построчно (например, расширениями), а затем склеивать
 * обратно в единый исходник через {@link #concatLines()}.
 * <p>
 * <b>Изменяемость.</b> Класс мутабельный: {@link #set(String)} заменяет
 * содержимое, {@link #getLines()}/{@link #setLines(String[])} дают доступ к
 * массиву строк напрямую. При копировании ({@link #GLSLContent(GLSLContent)})
 * массив копируется — мутация копии не влияет на оригинал.
 * <p>
 * <b>EXPERIMENTAL.</b> API может меняться (в частности, внутреннее
 * представление — построчно vs как единый буфер).
 *
 * @see GLSLFileEntry
 * @see CometCompiler
 */
@AllArgsConstructor
@API(status = API.Status.EXPERIMENTAL, since = "2.5")
public class GLSLContent {
    /** Строки исходника. */
    @Getter
    @Setter
    private String[] lines;

    /**
     * Создаёт копию содержимого.
     * <p>
     * Массив строк копируется — изменения в копии не влияют на оригинал.
     *
     * @param content исходное содержимое.
     */
    public GLSLContent(GLSLContent content) {
        this(Arrays.copyOf(content.lines, content.lines.length));
    }

    /**
     * Склеивает строки в единый исходник через {@code \n}.
     *
     * @return исходник шейдера.
     */
    public String concatLines() {
        return String.join("\n", lines);
    }

    /**
     * Заменяет содержимое, разбивая переданную строку по {@code \n}.
     *
     * @param content новый исходник.
     */
    public void set(String content) {
        setLines(content.split("\n"));
    }

    /**
     * Создаёт содержимое из строки, разбивая её по {@code \n}.
     *
     * @param string исходник шейдера.
     * @return новый объект содержимого.
     */
    public static GLSLContent fromString(String string) {
        return new GLSLContent(
                string.split("\n")
        );
    }
}