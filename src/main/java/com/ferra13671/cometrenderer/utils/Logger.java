package com.ferra13671.cometrenderer.utils;

import org.apiguardian.api.API;

/**
 * Логгер библиотеки.
 * <p>
 * Используется {@link com.ferra13671.cometrenderer.Exceptions} и другими
 * подсистемами для вывода информации, предупреждений и ошибок. По умолчанию
 * пишет в {@code System.out} / {@code System.err}; пользователь может
 * заменить логгер через
 * {@link com.ferra13671.cometrenderer.CometRenderer#setLogger(Logger)}.
 * <p>
 * <b>Уровни.</b> Семантика уровней — как обычно: {@link #log} — информационное
 * сообщение, {@link #warn} — предупреждение, {@link #error} — ошибка. Уровни не
 * связаны с исключениями: вызов {@code error} не прерывает выполнение.
 * <p>
 * <b>Потокобезопасность.</b> Реализация должна быть потокобезопасной, если
 * библиотека используется из нескольких потоков.
 *
 * @see com.ferra13671.cometrenderer.CometRenderer#getLogger()
 * @see com.ferra13671.cometrenderer.CometRenderer#setLogger(Logger)
 */
@API(status = API.Status.STABLE, since = "2.0")
public interface Logger {

    /**
     * Информационное сообщение.
     *
     * @param message текст сообщения.
     */
    void log(String message);

    /**
     * Предупреждение.
     *
     * @param message текст сообщения.
     */
    void warn(String message);

    /**
     * Ошибка.
     *
     * @param message текст сообщения.
     */
    void error(String message);
}