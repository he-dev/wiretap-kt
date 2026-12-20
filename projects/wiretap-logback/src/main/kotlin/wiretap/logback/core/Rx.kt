package wiretap.logback.core

import ch.qos.logback.classic.LoggerContext
import ch.qos.logback.classic.spi.ILoggingEvent
import ch.qos.logback.core.UnsynchronizedAppenderBase
import io.reactivex.rxjava3.core.Observable
import io.reactivex.rxjava3.disposables.Disposable
import java.util.UUID
import org.slf4j.Logger
import org.slf4j.LoggerFactory

/**
 * Returns an observable of the application's logging events.
 *
 * Regardless of which logger this property is accessed on, each subscription
 * attaches its own appender to the root logger, where logging events from
 * all loggers converge [by default](https://logback.qos.ch/manual/architecture.html#additivity).
 *
 * Disposing the subscription removes the appender.
 */
val Logger.rx: Observable<ILoggingEvent>
    get() = Observable.create { emitter ->
        // An observer may dispose its subscription in onSubscribe, before RxJava
        // invokes this block. In that case we can spare ourselves the setup.
        // https://github.com/ReactiveX/RxJava/blob/v3.1.12/src/main/java/io/reactivex/rxjava3/internal/operators/observable/ObservableCreate.java#L34-L45
        if (emitter.isDisposed) {
            return@create
        }

        // Logback itself obtains the active LoggerContext this way in its HelloWorld2 example.
        // https://logback.qos.ch/manual/introduction.html#:~:text=public%20class%20HelloWorld2
        val context = LoggerFactory.getILoggerFactory() as LoggerContext
        val root = context.getLogger(Logger.ROOT_LOGGER_NAME)

        // Multiple threads may log concurrently. Serializing notifications
        // guarantees that the observer finishes processing one event before
        // receiving the next, so it need not synchronize access to its own state.
        // https://reactivex.io/documentation/contract.html
        val observer = emitter.serialize()

        // RxJava already serializes delivery, so we can dispense with
        // AppenderBase's synchronized doAppend().
        // https://logback.qos.ch/manual/appenders.html#:~:text=Since%20such%20synchronization
        val appender = object : UnsynchronizedAppenderBase<ILoggingEvent>() {
            override fun append(event: ILoggingEvent) {
                // A serialized emitter may queue an event for delivery by another
                // logging thread. We must capture lazily initialized properties,
                // particularly the thread name and MDC, while still on the
                // originating thread.
                // https://github.com/ReactiveX/RxJava/blob/v3.1.12/src/main/java/io/reactivex/rxjava3/internal/operators/observable/ObservableCreate.java#L132-L240
                // https://logback.qos.ch/xref/ch/qos/logback/classic/spi/LoggingEvent.html#:~:text=void%20prepareForDeferredProcessing
                event.prepareForDeferredProcessing()
                observer.onNext(event)
            }
        }

        appender.context = context
        appender.name = "wiretap-${UUID.randomUUID()}"

        // Start the appender before exposing it to logging threads.
        // Until then, doAppend() warns and discards incoming events.
        // https://logback.qos.ch/manual/appenders.html#:~:text=In%20the%20following%20statement
        appender.start()
        root.addAppender(appender)

        // Registering cleanup before attachment would allow concurrent disposal
        // to detach an appender that we are about to attach, leaving it attached
        // indefinitely. If disposal has already occurred, RxJava immediately
        // invokes the newly registered cancellation action.
        // https://github.com/ReactiveX/RxJava/blob/v3.1.12/src/main/java/io/reactivex/rxjava3/internal/operators/observable/ObservableCreate.java#L105-L113
        // https://github.com/ReactiveX/RxJava/blob/v3.1.12/src/main/java/io/reactivex/rxjava3/internal/disposables/DisposableHelper.java#L48-L64
        emitter.setCancellable {
            root.detachAppender(appender)
            appender.stop()
        }
    }

/**
 * Disposes this subscription when [block] returns or throws.
 */
inline fun <R> Disposable.use(block: () -> R): R = try {
    block()
} finally {
    dispose()
}
