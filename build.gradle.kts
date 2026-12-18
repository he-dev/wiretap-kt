// https://plugins.gradle.org/plugin/com.vanniktech.maven.publish
import com.vanniktech.maven.publish.MavenPublishBaseExtension

plugins {
    // https://plugins.gradle.org/plugin/org.jetbrains.kotlin.jvm
    id("org.jetbrains.kotlin.jvm") version "2.2.21" apply false
    // https://plugins.gradle.org/plugin/org.jetbrains.dokka
    id("org.jetbrains.dokka") version "2.3.1" apply false
    // https://plugins.gradle.org/plugin/com.vanniktech.maven.publish
    id("com.vanniktech.maven.publish") version "0.37.0" apply false
}

allprojects {
    // TODO: Confirm this namespace is verified in the Central Portal.
    group = "io.github.he-dev"
    // TODO: Review the development version. Supply -PreleaseVersion=0.1.0 for a release.
    version = providers.gradleProperty("releaseVersion").getOrElse("0.1.0-SNAPSHOT")
}

// TODO: Confirm the project URL and Git repository used in all four POMs.
val repository = "github.com/he-dev/wiretap-kt"
// TODO: Confirm the GitHub account to credit.
val developerId = "he-dev"
// TODO: Choose the name to display in the published POMs.
val developerName = "he-dev"

// Configures this project's documentation, signing and POM metadata for publication to Maven Central.
// Each library opts in explicitly because the demo applications also use Kotlin/JVM.
fun Project.configureMavenPublishing(displayName: String, summary: String) {
    // The root script can run before the module applies Kotlin/JVM. Wait for it so the
    // publishing plugin can detect the Kotlin library and configure its publication.
    pluginManager.withPlugin("org.jetbrains.kotlin.jvm") {
        // Dokka generates HTML API documentation from Kotlin declarations and KDoc comments.
        // https://kotlinlang.org/docs/dokka-gradle.html#generate-documentation
        pluginManager.apply("org.jetbrains.dokka")

        // Vanniktech creates the Maven publication, attaches the sources and packages Dokka's
        // HTML as the Javadoc JAR. It also provides the tasks for uploading to Maven Central.
        // https://vanniktech.github.io/gradle-maven-publish-plugin/central/#configuring-what-to-publish
        pluginManager.apply("com.vanniktech.maven.publish")

        // Applying "com.vanniktech.maven.publish" adds the "mavenPublishing" extension to this project.
        // Because we apply the plugin programmatically, the mavenPublishing { ... } syntax from
        // the plugin's examples is unavailable here. Instead, extensions.configure<MavenPublishBaseExtension>
        // finds the same extension by type and applies the settings below to it.
        // https://docs.gradle.org/current/kotlin-dsl/gradle/org.gradle.kotlin.dsl/configure.html#:~:text=Looks%20for%20the%20extension%20of%20the%20specified%20type
        extensions.configure<MavenPublishBaseExtension> {
            // TODO: Configure the Central token and signing key outside the repository.
            // https://vanniktech.github.io/gradle-maven-publish-plugin/central/#secrets

            // Register Maven Central as an upload destination. The mavenCentral() declaration in
            // settings.gradle.kts only tells Gradle where to download dependencies.
            // https://vanniktech.github.io/gradle-maven-publish-plugin/central/#configuring-maven-central
            publishToMavenCentral()

            // Maven Central requires a PGP signature for each release artifact, including the POM.
            // https://central.sonatype.org/publish/requirements/#sign-files-with-gpgpgp
            signAllPublications()

            // Gradle derives the Maven coordinates from the project. Supply the additional metadata
            // Maven Central requires to identify the library, its license, developers and source repository.
            // https://central.sonatype.org/publish/requirements/#required-pom-metadata
            pom {
                name.set(displayName)
                description.set(summary)
                url.set("https://$repository")
                licenses {
                    // TODO: Confirm the license matches LICENSE before publishing.
                    license {
                        name.set("MIT License")
                        url.set("https://opensource.org/licenses/MIT")
                    }
                }
                developers {
                    developer {
                        id.set(developerId)
                        name.set(developerName)
                        url.set("https://github.com/$developerId")
                    }
                }
                scm {
                    // Maven distinguishes the repository's web page from the Git URLs for
                    // read-only access (connection) and read/write access (developerConnection).
                    // https://central.sonatype.org/publish/requirements/#scm-information
                    url.set("https://$repository")
                    connection.set("scm:git:https://$repository.git")
                    developerConnection.set("scm:git:ssh://git@$repository.git")
                }
            }
        }
    }
}

// TODO: Review each artifact's display name and description. Gradle project names are the artifact IDs.
project(":wiretap").configureMavenPublishing("Wiretap", "Structured logging and activity tracking for Kotlin/JVM")
project(":wiretap-slf4j").configureMavenPublishing("Wiretap SLF4J", "SLF4J integration for Wiretap")
project(":wiretap-logback").configureMavenPublishing("Wiretap Logback", "Logback integration for Wiretap")
project(":wiretap-log4j2").configureMavenPublishing("Wiretap Log4j 2", "Log4j 2 integration for Wiretap")
