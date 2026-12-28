package com.ferra13671.cometrenderer.utils;

import lombok.AllArgsConstructor;
import org.apiguardian.api.API;

/**
 * Версия графического API.
 * <p>
 * Перечисляет поддерживаемые версии от 1.0 до 4.6. Каждая константа хранит
 * строковое представление версии ({@link #glVersion}), соответствующую версию
 * GLSL ({@link #glslVersion}, {@code null} для версий ниже 2.0) и числовой
 * идентификатор ({@link #id}, INTERNAL).
 * <p>
 * <b>Сравнение.</b> Для сравнения версий используйте {@link #id} (например,
 * {@code version.id >= GLVersion.GL33.id}), либо {@link Enum#ordinal()} —
 * порядок констант соответствует порядку версий. Оба варианта корректны.
 * <p>
 * <b>Использование.</b> Текущая версия определяется при
 * {@link com.ferra13671.cometrenderer.CometRenderer#init} из строки
 * {@code glGetString(GL_VERSION)} через {@link #fromString(String)} и
 * записывается в реестр под тегом
 * {@link com.ferra13671.cometrenderer.CometTags#GL_VERSION}.
 * Минимальная требуемая версия задаётся в
 * {@link com.ferra13671.cometrenderer.Config}.
 *
 * @see com.ferra13671.cometrenderer.Config#getMinimumOpenGLVersion()
 * @see com.ferra13671.cometrenderer.CometTags#GL_VERSION
 * @see GLCapabilities#supportsVersion(GLVersion)
 */
@AllArgsConstructor
@API(status = API.Status.STABLE, since = "1.9")
public enum GLVersion {
    GL10("1.0", null, 10),
    GL11("1.1", null, 11),
    GL12("1.2", null, 12),
    GL13("1.3", null, 13),
    GL14("1.4", null, 14),
    GL15("1.5",null, 15),
    GL20("2.0", "110", 20),
    GL21("2.1", "120", 21),
    GL30("3.0", "130", 30),
    GL31("3.1", "140", 31),
    GL32("3.2", "150", 32),
    GL33("3.3", "330 core", 33),
    GL40("4.0", "400 core", 40),
    GL41("4.1", "410 core", 41),
    GL42("4.2", "420 core", 42),
    GL43("4.3", "430 core", 43),
    GL44("4.4", "440 core", 44),
    GL45("4.5", "450 core", 45),
    GL46("4.6", "460 core", 46);

    /**
     * Строковое представление версии в формате {@code "X.Y"} — префикс строки
     * {@code glGetString(GL_VERSION)} (например, {@code "4.6"} для
     * {@code "4.6.0 NVIDIA 566.03"}). Используется в {@link #fromString(String)}.
     */
    public final String glVersion;
    /**
     * Версия GLSL, соответствующая этой версии графического API (например,
     * {@code "330 core"} для {@link #GL33}). Для версий ниже 2.0 — {@code null}
     * (GLSL ещё не существовал).
     */
    public final String glslVersion;
    /**
     * Числовой идентификатор версии: {@code major * 10 + minor}
     * (например, {@code 46} для {@link #GL46}). Удобен для сравнения
     * ({@code a.id >= b.id}).
     * <p>
     * <b>INTERNAL</b>: может измениться в будущих версиях.
     */
    @API(status = API.Status.INTERNAL)
    public final int id;

    /**
     * Находит версию по строке, начинающейся с {@link #glVersion}.
     * <p>
     * Сравнение — по префиксу ({@code startsWith}): {@code "4.6.0 NVIDIA ..."} →
     * {@link #GL46}; {@code "3.3.0"} → {@link #GL33}. Перебор идёт в порядке
     * объявления констант (от младших к старшим).
     * <p>
     * <b>Внимание:</b> для строки, не начинающейся ни с одной известной версии,
     * возвращается {@code null}.
     *
     * @param version строка версии (обычно из {@code glGetString(GL_VERSION)}).
     * @return найденная версия или {@code null}, если не распознана.
     */
    public static GLVersion fromString(String version) {
        for (GLVersion value : values())
            if (version.startsWith(value.glVersion))
                return value;

        return null;
    }

    /**
     * Находит версию по числовому идентификатору {@link #id}.
     *
     * @param id числовой идентификатор (например, {@code 46} для {@link #GL46}).
     * @return найденная версия или {@code null}, если не найдена.
     */
    public static GLVersion fromId(int id) {
        for (GLVersion value : values())
            if (value.id == id)
                return value;

        return null;
    }
}