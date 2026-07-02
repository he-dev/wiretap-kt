package wiretap.util

import wiretap.util.buzz.ComposeMessage
import wiretap.util.buzz.addActivityDuration
import wiretap.util.buzz.addActivity
import wiretap.util.buzz.composeMessage
import wiretap.util.logging.ActivityLogger
import java.util.concurrent.ConcurrentHashMap

data class Configuration(
    val diagnosticLogger: ActivityLogger = ActivityLogger.Noop,
    val root: DottedName = DottedName().wiretap,
    val composeMessage: ComposeMessage = composeMessage {
        remarks {
            addActivity()
            addActivityDuration()
        }
        arrange {
            add(root.activity.name)
            add(root.activity.durationMs)
            addRemaining()
        }
        join {
            joinToString("; ") { it }
        }
    },
) {

    @Target(AnnotationTarget.CLASS)
    @Retention(AnnotationRetention.RUNTIME)
    annotation class Use(
        val variant: String,
    )

    private sealed interface Key {
        data object Default : Key
        data class Named(val value: String) : Key
    }

    companion object {
        private val configurations = ConcurrentHashMap<Key, Configuration>().apply {
            this[Key.Default] = Configuration()
        }
        private val resolved = ConcurrentHashMap<Class<out Activity>, Configuration>()

        var default: Configuration
            get() = configurations.getValue(Key.Default)
            set(value) {
                configurations[Key.Default] = value
                resolved.clear()
            }

        operator fun get(name: String): Configuration? =
            configurations[Key.Named(name)]

        fun logDiagnosticsWith(logger: ActivityLogger): Configuration {
            default = default.copy(diagnosticLogger = logger)
            return default
        }

        fun register(
            name: String,
            configuration: () -> Configuration,
        ) {
            check(configurations.putIfAbsent(Key.Named(name), configuration()) == null) {
                "Configuration '$name' already exists."
            }
            resolved.clear()
        }

        fun resolve(activity: Activity): Configuration =
            resolved.computeIfAbsent(activity.javaClass) { activityType ->
                val name = activityType.getAnnotation(Use::class.java)?.variant
                    ?: return@computeIfAbsent default

                configurations[Key.Named(name)] ?: default.also {
                    default.diagnosticLogger.warnAboutMissingConfigurationVariant(name, activityType)
                }
            }

        }
}
