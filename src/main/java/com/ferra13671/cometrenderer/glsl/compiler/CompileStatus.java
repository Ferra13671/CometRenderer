package com.ferra13671.cometrenderer.glsl.compiler;

import lombok.AllArgsConstructor;
import org.apiguardian.api.API;
import org.lwjgl.opengl.GL11;

/**
 * Статус компиляции или линковки.
 * <p>
 * Используется для нормализации булева результата {@code glGetShaderi} /
 * {@code glGetProgrami} в перечисление. Неизвестное значение
 * (не {@code GL_TRUE} и не {@code GL_FALSE}) трактуется как
 * {@link #FAILURE} — fail-safe.
 */
@AllArgsConstructor
@API(status = API.Status.INTERNAL)
public enum CompileStatus {
    /** Компиляция/линковка прошла успешно ({@code GL_TRUE}). */
    SUCCESSFUL(GL11.GL_TRUE),
    /** Ошибка компиляции/линковки ({@code GL_FALSE} или неизвестное значение). */
    FAILURE(GL11.GL_FALSE);

    /** Айди статуса в графическом API. **/
    public final int id;

    /**
     * Возвращает статус по айди из графического API.
     * <p>
     * Для неизвестного {@code id} возвращает {@link #FAILURE}:
     * неожиданное значение трактуется как провал, а не как успех.
     *
     * @param id айди статуса ({@code GL_TRUE}/{@code GL_FALSE}).
     * @return {@link #SUCCESSFUL} или {@link #FAILURE}.
     */
    @API(status = API.Status.INTERNAL)
    public static CompileStatus fromStatusId(int id) {
        for (CompileStatus compileStatus : values())
            if (compileStatus.id == id)
                return compileStatus;

        return FAILURE;
    }
}