package com.ferra13671.cometrenderer;

import com.ferra13671.cometrenderer.utils.GLVersion;
import com.ferra13671.cometrenderer.utils.MathUtils;
import lombok.Builder;
import lombok.Getter;
import org.apiguardian.api.API;

import java.awt.*;

/**
 * Конфигурация CometRenderer.
 * <p>
 * Содержит настройки, которые применяются при {@link CometRenderer#init(Config)}:
 * минимальная требуемая версия графического API, размеры аллокаторов нативной
 * памяти, параметры учёта ресурсов и значения по умолчанию для фреймбуферов.
 * <p>
 * <b>Создание.</b> Собирается через {@link #builder()} и передаётся в
 * {@link CometRenderer#init(Config)}. Значения, выходящие за допустимые
 * границы, нормализуются (clamp) или отклоняются в соответствующих методах
 * builder'а (см. {@link ConfigBuilder}).
 * <p>
 * <b>Время жизни.</b> После {@code init} конфиг считается неизменяемым:
 * изменение {@link Config} после {@code init} не влияет на уже инициализированный
 * рендерер, а повторный {@code init} невозможен (бросается
 * {@link IllegalStateException}). Сеттеров у {@link Config} нет — после сборки
 * экземпляр неизменяем.
 * <p>
 * <b>По умолчанию.</b> {@link #DEFAULT} — конфиг, собранный без явных настроек;
 * подходит для большинства случаев.
 *
 * @see CometRenderer#init(Config)
 * @see CometRenderer#getConfig()
 * @see ConfigBuilder
 */
@API(status = API.Status.MAINTAINED, since = "1.9")
@Getter
@Builder
public class Config {
    /**
     * Конфигурация по умолчанию — эквивалент {@code Config.builder().build()}.
     * <p>
     * Значения полей: минимальная версия {@link GLVersion#GL33}, размер
     * аллокатора меша по умолчанию {@code 786432} байт, размер пула
     * аллокаторов {@code 32}, учёт ресурсов включён, исходники шейдеров не
     * логируются, clear-значения — прозрачный белый ({@code (255, 255, 255, 0)}),
     * глубина {@code 1.0}, stencil {@code 0}.
     */
    public static final Config DEFAULT = Config.builder().build();

    /**
     * Минимальная требуемая версия графического API.
     * <p>
     * Проверяется при {@link CometRenderer#init(Config)}; если контекст не
     * поддерживает эту версию — {@code init} бросает исключение
     * ({@link com.ferra13671.cometrenderer.exceptions.impl.UnsupportedOpenGLVersionException}).
     * <p>
     * Допустимые значения — {@link GLVersion#GL33} и выше; попытка установить
     * более низкую версию отклоняется в
     * {@link ConfigBuilder#minimumOpenGLVersion(GLVersion)}.
     * <p>
     * По умолчанию — {@link GLVersion#GL33}.
     */
    @Builder.Default
    private GLVersion minimumOpenGLVersion = GLVersion.GL33;

    /**
     * Размер аллокатора нативной памяти по умолчанию (в байтах).
     * <p>
     * Используется, когда меш создаётся через {@code CometRenderer.createMesh(...)}
     * или {@code Mesh.builder(...)} без явного размера: библиотека берёт
     * аллокатор из {@link com.ferra13671.cometrenderer.buffer.allocator.AllocatorPool}
     * и запрашивает этот размер.
     * <p>
     * Значение нормализуется (clamp) в {@code [0, Integer.MAX_VALUE]} в
     * {@link ConfigBuilder#defaultMeshAllocatorSize(int)}.
     * <p>
     * По умолчанию — {@code 786432} (768 КБ). Если планируется регулярное
     * создание мешей большего размера, имеет смысл указать своё значение или
     * передавать размер явно через
     * {@code Mesh.builder(int, DrawMode, VertexFormat)}.
     */
    @Builder.Default
    private int defaultMeshAllocatorSize = 786432;

    /**
     * Количество аллокаторов в пуле
     * {@link com.ferra13671.cometrenderer.buffer.allocator.AllocatorPool}.
     * <p>
     * Пул создаётся один раз при {@link CometRenderer#init(Config)} и содержит
     * до указанного количества свободных аллокаторов размера
     * {@link #defaultMeshAllocatorSize}. Освобождённый (через {@code close})
     * аллокатор возвращается в пул и переиспользуется.
     * <p>
     * Значение нормализуется (clamp) в {@code [1, 256]} в
     * {@link ConfigBuilder#allocatorPoolSize(int)}.
     * <p>
     * По умолчанию — {@code 32}.
     */
    @API(status = API.Status.MAINTAINED, since = "3.1")
    @Builder.Default
    private int allocatorPoolSize = 32;

    /**
     * Вести ли учёт живых ресурсов графического API ({@code ResourceTracker}).
     * <p>
     * Если {@code true} — {@link CometRenderer#getProgramsCount()} и аналогичные
     * счётчики возвращают фактическое количество живых ресурсов (полезно для
     * отладки и поиска утечек). Если {@code false} — счётчики всегда возвращают
     * {@code 0} (используется {@code NoOpResourceTracker}).
     * <p>
     * Учёт добавляет небольшой overhead (добавление/удаление в HashSet при
     * create/delete); для продакшена, где счётчики не нужны, можно отключить.
     * <p>
     * По умолчанию — {@code true}.
     */
    @API(status = API.Status.MAINTAINED, since = "3.1")
    @Builder.Default
    private boolean trackingResources = true;

    /**
     * Логировать ли исходный код шейдеров при успешной компиляции.
     * <p>
     * Если {@code true}, при успешной компиляции шейдера
     * ({@code CometCompiler.compileShader}) в
     * {@link CometRenderer#getLogger() логгер} отправляется сообщение с именем
     * шейдера и его исходным кодом (после препроцессинга: удаление комментариев,
     * обработка расширений). Полезно для отладки, но может быть очень шумным.
     * <p>
     * По умолчанию — {@code false}.
     */
    @API(status = API.Status.MAINTAINED, since = "3.1")
    @Builder.Default
    private boolean logShaderSources = false;

    /**
     * Цвет очистки по умолчанию (используется в {@code FramebufferInfo} как дефолт).
     * <p>
     * Не изменяет глобальное clear-значение графического API; применяется
     * только как дефолтное значение для
     * {@link com.ferra13671.cometrenderer.buffer.framebuffer.FramebufferInfo#clearColor}.
     * Если пользователь не задал цвет явно в {@code FramebufferInfo.builder()},
     * будет использовано это значение.
     * <p>
     * По умолчанию — {@code new Color(255, 255, 255, 0)} (прозрачный белый).
     *
     * @see com.ferra13671.cometrenderer.buffer.framebuffer.FramebufferInfo
     */
    @API(status = API.Status.MAINTAINED, since = "3.1")
    @Builder.Default
    private Color defaultClearColor = new Color(255, 255, 255, 0);

    /**
     * Значение глубины очистки по умолчанию (используется в {@code FramebufferInfo}
     * как дефолт).
     * <p>
     * Аналогично {@link #defaultClearColor}: не изменяет глобальное clear-значение
     * графического API, применяется как дефолт для
     * {@link com.ferra13671.cometrenderer.buffer.framebuffer.FramebufferInfo#clearDepth}.
     * <p>
     * По умолчанию — {@code 1.0}.
     *
     * @see com.ferra13671.cometrenderer.buffer.framebuffer.FramebufferInfo
     */
    @API(status = API.Status.MAINTAINED, since = "3.1")
    @Builder.Default
    private double defaultClearDepth = 1;

    /**
     * Значение stencil очистки по умолчанию (используется в {@code FramebufferInfo}
     * как дефолт).
     * <p>
     * Аналогично {@link #defaultClearColor}: не изменяет глобальное clear-значение
     * графического API, применяется как дефолт для
     * {@link com.ferra13671.cometrenderer.buffer.framebuffer.FramebufferInfo#clearStencil}.
     * <p>
     * По умолчанию — {@code 0}.
     *
     * @see com.ferra13671.cometrenderer.buffer.framebuffer.FramebufferInfo
     */
    @API(status = API.Status.MAINTAINED, since = "3.1")
    @Builder.Default
    private int defaultClearStencil = 0;

    /**
     * Сборщик {@link Config} с валидацией значений.
     * <p>
     * Большинство методов — стандартные сеттеры Lombok Builder. Методы для
     * полей с ограничениями переопределены:
     * <ul>
     *     <li>{@link #minimumOpenGLVersion(GLVersion)} — отклоняет версии ниже
     *         {@link GLVersion#GL33};</li>
     *     <li>{@link #defaultMeshAllocatorSize(int)} — нормализует в
     *         {@code [0, Integer.MAX_VALUE]};</li>
     *     <li>{@link #allocatorPoolSize(int)} — нормализует в {@code [1, 256]}.</li>
     * </ul>
     *
     * @see Config
     */
    public static class ConfigBuilder {
        /**
         * Устанавливает минимальную требуемую версию графического API.
         *
         * @param version версия; не должна быть ниже {@link GLVersion#GL33}.
         * @return этот builder.
         *
         * @throws RuntimeException если {@code version} ниже {@link GLVersion#GL33}.
         */
        public ConfigBuilder minimumOpenGLVersion(GLVersion version) {
            if (version.id < GLVersion.GL33.id) {
                throw Exceptions.setUnsupportedOpenGLVersion(version, GLVersion.GL33);
            } else {
                this.minimumOpenGLVersion$value = version;
                this.minimumOpenGLVersion$set = true;
            }
            return this;
        }

        /**
         * Устанавливает размер аллокатора нативной памяти по умолчанию.
         * <p>
         * Значение нормализуется (clamp) в {@code [0, Integer.MAX_VALUE]}.
         *
         * @param defaultMeshAllocatorSize размер в байтах.
         * @return этот builder.
         */
        public ConfigBuilder defaultMeshAllocatorSize(int defaultMeshAllocatorSize) {
            this.defaultMeshAllocatorSize$value = MathUtils.clamp(defaultMeshAllocatorSize, 0, Integer.MAX_VALUE);
            this.defaultMeshAllocatorSize$set = true;
            return this;
        }

        /**
         * Устанавливает количество аллокаторов в пуле.
         * <p>
         * Значение нормализуется (clamp) в {@code [1, 256]}.
         *
         * @param allocatorPoolSize количество аллокаторов.
         * @return этот builder.
         */
        public ConfigBuilder allocatorPoolSize(int allocatorPoolSize) {
            this.allocatorPoolSize$value = MathUtils.clamp(allocatorPoolSize, 1, 256);
            this.allocatorPoolSize$set = true;
            return this;
        }
    }
}