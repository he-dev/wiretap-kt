plugins {
    id("org.jetbrains.kotlin.jvm")
    id("org.gradle.application")
}

kotlin {
    jvmToolchain(21)
}

dependencies {
    implementation(project(":wiretap"))
    implementation(project(":wiretap-logback"))
}

application {
    mainClass.set("wiretap.demo.MainKt")
}
