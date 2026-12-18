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
 * Returns an observable that emits events reaching Logback's root logger, regardless of the receiver's name.
 * Each subscription attaches its own appender and removes it on disposal.
 *
 * Background reading
 * - [Observables and subscriptions](https://reactivex.io/documentation/observable.html)
 *   and [creating an observable](https://reactivex.io/documentation/operators/create.html)
 * - [The observer contract](https://reactivex.io/documentation/contract.html)
 *   and [serial delivery](https://reactivex.io/documentation/operators/serialize.html)
 * - [Tying a resource to a subscription](https://reactivex.io/documentation/operators/using.html)
 *   illustrates the lifetime we implement here with [ObservableEmitter](https://reactivex.io/RxJava/3.x/javadoc/io/reactivex/rxjava3/core/ObservableEmitter.html).
 * - [Logback appender additivity](https://logback.qos.ch/manual/architecture.html#additivity)
 *   and [appender lifecycle](https://logback.qos.ch/manual/appenders.html)
 * - [Thread-local diagnostic context](https://logback.qos.ch/manual/mdc.html)
 *   and [queuing events for another thread](https://logback.qos.ch/manual/appenders-async-sift.html)
 * - [Cancellation in onSubscribe](https://reactivex.io/RxJava/3.x/javadoc/io/reactivex/rxjava3/core/Observer.html#onSubscribe%28io.reactivex.rxjava3.disposables.Disposable%29)
 */
val Logger.rx: Observable<ILoggingEvent>
    get() = Observable.create { emitter ->
        // RxJava allows cancellation in onSubscribe. Skip setup if the observer already cancelled.
        // https://reactivex.io/RxJava/3.x/javadoc/io/reactivex/rxjava3/core/Observer.html#onSubscribe(io.reactivex.rxjava3.disposables.Disposable)
        // https://reactivex.io/RxJava/3.x/javadoc/io/reactivex/rxjava3/core/ObservableEmitter.html#isDisposed()
        // In RxJava 3.1.12, onSubscribe runs before this block.
        // https://github.com/ReactiveX/RxJava/blob/v3.1.12/src/main/java/io/reactivex/rxjava3/internal/operators/observable/ObservableCreate.java#L34-L45
        if (emitter.isDisposed) {
            return@create
        }

        // SLF4J's getLogger returns org.slf4j.Logger. Logback's LoggerContext.getLogger
        // returns the Logback Logger needed for addAppender and detachAppender.
        // https://www.slf4j.org/api/org/slf4j/ILoggerFactory.html#getLogger(java.lang.String)
        // https://logback.qos.ch/apidocs/ch.qos.logback.classic/ch/qos/logback/classic/LoggerContext.html#getLogger(java.lang.String)
        // Logback's HelloWorld2 example casts the active SLF4J factory to LoggerContext.
        // https://logback.qos.ch/manual/introduction.html#:~:text=public%20class%20HelloWorld2
        val context = LoggerFactory.getILoggerFactory() as LoggerContext

        // Logback's manual uses ROOT_LOGGER_NAME to retrieve the root logger.
        // https://logback.qos.ch/manual/architecture.html#:~:text=The%20root%20logger%20resides
        val root = context.getLogger(Logger.ROOT_LOGGER_NAME)

        // RxJava instructs callers to use the emitter returned by serialize() to ensure
        // sequential notifications. All append calls for this subscription share it.
        // https://reactivex.io/RxJava/3.x/javadoc/io/reactivex/rxjava3/core/ObservableEmitter.html
        val observer = emitter.serialize()

        // Logback provides UnsynchronizedAppenderBase for appenders that don't need
        // AppenderBase's synchronized doAppend(). Here RxJava serializes delivery.
        // https://logback.qos.ch/manual/appenders.html#:~:text=Since%20such%20synchronization
        val appender = object : UnsynchronizedAppenderBase<ILoggingEvent>() {
            override fun append(event: ILoggingEvent) {
                // Logback recommends calling prepareForDeferredProcessing() before serializing
                // an event and when using asynchronous or deferred logging.
                // https://logback.qos.ch/apidocs/ch.qos.logback.classic/ch/qos/logback/classic/spi/LoggingEvent.html#prepareForDeferredProcessing()
                // https://logback.qos.ch/manual/appenders-async-sift.html#:~:text=includeCallerData
                event.prepareForDeferredProcessing()
                observer.onNext(event)
            }
        }

        // Logback collects internal status messages in the context's StatusManager.
        // https://logback.qos.ch/manual/configuration.html#:~:text=Logback%20collects%20its%20internal%20status
        appender.context = context
        // Wiretap assigns a distinct appender name to each subscription.
        appender.name = "wiretap-${UUID.randomUUID()}"

        // Logback starts appenders after setting their properties. Until start() runs,
        // doAppend() warns and returns without processing the event.
        // https://logback.qos.ch/manual/appenders.html#:~:text=In%20the%20following%20statement
        appender.start()

        // Logback forwards events to ancestor appenders by default. A logger with
        // additivity disabled stops forwarding events to its ancestors.
        // https://logback.qos.ch/manual/architecture.html#additivity
        // https://logback.qos.ch/apidocs/ch.qos.logback.classic/ch/qos/logback/classic/Logger.html#addAppender(ch.qos.logback.core.Appender)
        root.addAppender(appender)

        // RxJava invokes the registered Cancellable on disposal or stream termination.
        // https://reactivex.io/RxJava/3.x/javadoc/io/reactivex/rxjava3/core/ObservableEmitter.html
        //
        // Wiretap registers cleanup after attachment. If already disposed, RxJava
        // 3.1.12 immediately cancels the newly registered resource.
        // https://github.com/ReactiveX/RxJava/blob/v3.1.12/src/main/java/io/reactivex/rxjava3/internal/operators/observable/ObservableCreate.java#L105-L113
        // https://github.com/ReactiveX/RxJava/blob/v3.1.12/src/main/java/io/reactivex/rxjava3/internal/disposables/DisposableHelper.java#L48-L64
        emitter.setCancellable {
            // detachAppender removes only the supplied appender.
            // https://logback.qos.ch/apidocs/ch.qos.logback.core/ch/qos/logback/core/spi/AppenderAttachable.html#detachAppender(ch.qos.logback.core.Appender)
            root.detachAppender(appender)
            // stop() ends the appender's Logback lifecycle.
            // https://logback.qos.ch/manual/appenders.html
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
