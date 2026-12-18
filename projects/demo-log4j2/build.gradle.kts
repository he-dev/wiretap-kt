plugins {
    // https://plugins.gradle.org/plugin/org.jetbrains.kotlin.jvm
    id("org.jetbrains.kotlin.jvm")
    // https://docs.gradle.org/current/userguide/application_plugin.html
    id("org.gradle.application")
}

kotlin {
    jvmToolchain(21)
}

dependencies {
    implementation(project(":wiretap"))
    implementation(project(":wiretap-log4j2"))
    // https://mvnrepository.com/artifact/org.apache.logging.log4j/log4j-layout-template-json
    runtimeOnly("org.apache.logging.log4j:log4j-layout-template-json:2.25.2")
}

application {
    mainClass.set("wiretap.demo.MainKt")
}
