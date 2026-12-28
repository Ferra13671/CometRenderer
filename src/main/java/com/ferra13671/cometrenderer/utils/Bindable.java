package com.ferra13671.cometrenderer.utils;

import org.apiguardian.api.API;

/**
 * Объект, который может быть привязан (сделан активным) в графическом API.
 * <p>
 * Типичные реализации: {@link com.ferra13671.cometrenderer.glsl.Program}
 * (сделать программу текущей), {@link com.ferra13671.cometrenderer.buffer.GpuBuffer}
 * (привязать буфер к его target).
 * <p>
 * Конкретная семантика {@link #bind()} зависит от реализации; обычно
 * идемпотентна (повторная привязка уже активного объекта — no-op).
 */
@API(status = API.Status.MAINTAINED)
public interface Bindable {

    /**
     * Делает объект активным (привязывает к графическому API).
     */
    void bind();
}