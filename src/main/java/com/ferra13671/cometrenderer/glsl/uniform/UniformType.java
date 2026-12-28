package com.ferra13671.cometrenderer.glsl.uniform;

import com.ferra13671.cometrenderer.glsl.GLProgram;
import com.ferra13671.cometrenderer.glsl.uniform.uniforms.*;
import com.ferra13671.cometrenderer.glsl.uniform.uniforms.buffer.BufferUniform;
import com.ferra13671.cometrenderer.glsl.uniform.uniforms.SamplerUniform;
import org.apiguardian.api.API;

import java.util.function.BiFunction;

/**
 * Тип униформы программы ({@link GLProgram}).
 * <p>
 * Связывает имя типа (константы {@link #INT}, {@link #VEC4},
 * {@link #MATRIX4}, …) с классом реализации и функцией-создателем
 * экземпляра. Используется:
 * <ul>
 *     <li>в билдере программы — {@code GLProgramBuilder.uniform(name, type)}:
 *         сообщает, что программа объявляет униформу данного типа;</li>
 *     <li>в геттерах программы — {@code program.getUniform(name, type)} /
 *         {@code getUniformNullable} / {@code consumeIfUniformPresent}:
 *         параметр {@code type} задаёт ожидаемый тип и класс возвращаемого
 *         значения.</li>
 * </ul>
 * <p>
 * <b>Типизация.</b> {@code type} параметризован типом униформы
 * ({@code UniformType<VEC4>} → {@code Vec4GLUniform}): благодаря этому
 * {@code getUniform("uColor", VEC4)} возвращает {@code Vec4GLUniform}, и
 * {@code .set(Vector4fc)} доступен без приведения типа.
 * <p>
 * <b>Расширение.</b> Набор типов не фиксирован: если у пользователя есть
 * своя реализация {@link GLUniform}, он может создать свою константу
 * {@code UniformType<MyUniform>} через публичный конструктор (record'ный).
 *
 * @param clazz класс униформы (для проверки соответствия и приведения).
 * @param uniformCreator функция-создатель: принимает имя и локацию,
 *                       возвращает новый экземпляр униформы.
 * @param <T> тип униформы.
 *
 * @see GLUniform
 * @see GLProgram#getUniform(String, UniformType)
 */
@API(status = API.Status.STABLE, since = "1.1")
public record UniformType<T extends GLUniform>(Class<T> clazz, BiFunction<String, Integer, GLUniform> uniformCreator) {
    /** Скаляр {@code int}. */
    public static final UniformType<IntUniform> INT = new UniformType<>(IntUniform.class, IntUniform::new);
    /** Скаляр {@code float}. */
    public static final UniformType<FloatUniform> FLOAT = new UniformType<>(FloatUniform.class, FloatUniform::new);
    /** Массив {@code int[]}. */
    public static final UniformType<IntArrayUniform> INT_ARRAY = new UniformType<>(IntArrayUniform.class, IntArrayUniform::new);
    /** Массив {@code float[]}. */
    public static final UniformType<FloatArrayUniform> FLOAT_ARRAY = new UniformType<>(FloatArrayUniform.class, FloatArrayUniform::new);
    /** Вектор {@code vec2} (2 float). */
    public static final UniformType<Vec2GLUniform> VEC2 = new UniformType<>(Vec2GLUniform.class, Vec2GLUniform::new);
    /** Вектор {@code vec3} (3 float). */
    public static final UniformType<Vec3GLUniform> VEC3 = new UniformType<>(Vec3GLUniform.class, Vec3GLUniform::new);
    /** Вектор {@code vec4} (4 float). */
    public static final UniformType<Vec4GLUniform> VEC4 = new UniformType<>(Vec4GLUniform.class, Vec4GLUniform::new);
    /** Вектор {@code ivec2} (2 int). */
    public static final UniformType<IntVec2GLUniform> IVEC2 = new UniformType<>(IntVec2GLUniform.class, IntVec2GLUniform::new);
    /** Вектор {@code ivec3} (3 int). */
    public static final UniformType<IntVec3GLUniform> IVEC3 = new UniformType<>(IntVec3GLUniform.class, IntVec3GLUniform::new);
    /** Вектор {@code ivec4} (4 int). */
    public static final UniformType<IntVec4GLUniform> IVEC4 = new UniformType<>(IntVec4GLUniform.class, IntVec4GLUniform::new);
    /** Матрица 3×3 ({@code mat3}, float). */
    @API(status = API.Status.MAINTAINED, since = "3.1")
    public static final UniformType<Matrix3FGLUniform> MATRIX3 = new UniformType<>(Matrix3FGLUniform.class, Matrix3FGLUniform::new);
    /** Матрица 4×4 ({@code mat4}, float). */
    public static final UniformType<Matrix4FGLUniform> MATRIX4 = new UniformType<>(Matrix4FGLUniform.class, Matrix4FGLUniform::new);
    /** Uniform-буфер ({@code uniform block}). */
    public static final UniformType<BufferUniform> BUFFER = new UniformType<>(BufferUniform.class, BufferUniform::new);
    /** Семплер ({@code sampler2D}). */
    public static final UniformType<SamplerUniform> SAMPLER = new UniformType<>(SamplerUniform.class, SamplerUniform::new);
}