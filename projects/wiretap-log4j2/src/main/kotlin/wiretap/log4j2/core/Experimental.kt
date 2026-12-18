package wiretap.log4j2.core

import io.reactivex.rxjava3.core.Observable
import io.reactivex.rxjava3.disposables.Disposable
import java.util.UUID
import org.apache.logging.log4j.LogManager
import org.apache.logging.log4j.core.LogEvent
import org.apache.logging.log4j.core.LoggerContext
import org.apache.logging.log4j.core.appender.AbstractAppender
import org.apache.logging.log4j.core.config.Property
import org.slf4j.Logger

/** Returns an observable that emits all events reaching the Log4j 2 root logger across threads. */
val Logger.rx: Observable<LogEvent>
    get() = Observable.create { emitter ->
        if (emitter.isDisposed) return@create
        val context = LogManager.getContext(false) as LoggerContext
        val root = context.configuration.rootLogger
        val observer = emitter.serialize()
        val appender = object : AbstractAppender(
            "wiretap-${UUID.randomUUID()}", null, null, true, Property.EMPTY_ARRAY
        ) {
            override fun append(event: LogEvent) {
                observer.onNext(event.toImmutable())
            }
        }
        appender.start()
        root.addAppender(appender, null, null)
        emitter.setCancellable {
            root.removeAppender(appender.name)
            appender.stop()
        }
    }

/** Disposes a lambda subscription or a DisposableObserver returned by subscribeWith when [block] returns or throws. */
inline fun <R> Disposable.use(block: () -> R): R = try {
    block()
} finally {
    dispose()
}
