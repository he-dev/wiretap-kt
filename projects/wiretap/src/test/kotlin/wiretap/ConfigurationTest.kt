package wiretap

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertSame
import wiretap.util.Activity
import wiretap.util.Configuration
import wiretap.util.logging.ActivityStatusLevel

class ConfigurationTest {
    @Test
    fun configuresDiagnosticLogger() {
        val previous = Configuration.default
        val adapter = CapturingActivityLogger()

        try {
            val configured = Configuration.logDiagnosticsWith(adapter)

            assertSame(Configuration.default, configured)
            assertSame(adapter, Configuration.default.diagnosticLogger)
        } finally {
            Configuration.default = previous
        }
    }

    @Test
    fun resolvesDefaultForUnannotatedActivity() {
        val resolved = Configuration.resolve(DefaultActivity())

        assertSame(Configuration.default, resolved)
    }

    @Test
    fun setsDefaultConfiguration() {
        val previous = Configuration.default
        val replacement = Configuration()

        try {
            Configuration.default = replacement

            assertSame(replacement, Configuration.resolve(ReplacementDefaultActivity()))
        } finally {
            Configuration.default = previous
        }
    }

    @Test
    fun addsAndResolvesNamedConfiguration() {
        val configuration = Configuration()

        Configuration.register("compact") { configuration }
        val resolved = Configuration.resolve(CompactActivity())

        assertSame(configuration, Configuration["compact"])
        assertSame(configuration, resolved)
    }

    @Test
    fun resolvesNamedConfigurationAddedAfterCachedFallback() {
        val configuration = Configuration()

        assertSame(Configuration.default, Configuration.resolve(LateActivity()))

        Configuration.register("late") { configuration }

        assertSame(configuration, Configuration.resolve(LateActivity()))
    }

    @Test
    fun rejectsDuplicateNamedConfiguration() {
        Configuration.register("duplicate") { Configuration() }

        assertFailsWith<IllegalStateException> {
            Configuration.register("duplicate") { Configuration() }
        }
    }

    @Test
    fun fallsBackWhenNamedConfigurationIsMissing() {
        val diagnostics = mutableListOf<CapturedLog>()
        val previous = Configuration.default
        val adapter = CapturingActivityLogger(diagnostics)
        lateinit var fallback: Configuration

        val resolved = try {
            fallback = Configuration.logDiagnosticsWith(adapter)
            Configuration.resolve(MisconfiguredActivity())
        } finally {
            Configuration.default = previous
        }

        assertSame(fallback, resolved)
        assertEquals(ActivityStatusLevel.Warning, diagnostics.single().level)
        assertEquals(emptyMap(), diagnostics.single().details)
        assertEquals(
            "Configuration variant 'missing' requested by ${MisconfiguredActivity::class.java.name} " +
                "was not found; using the default one.",
            diagnostics.single().message,
        )
    }

    private class DefaultActivity : Activity.Snap()

    private class ReplacementDefaultActivity : Activity.Snap()

    @Configuration.Use("compact")
    private class CompactActivity : Activity.Snap()

    @Configuration.Use("late")
    private class LateActivity : Activity.Snap()

    @Configuration.Use("missing")
    private class MisconfiguredActivity : Activity.Snap()
}
