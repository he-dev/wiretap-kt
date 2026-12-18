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
    implementation(project(":wiretap-logback"))
    // https://mvnrepository.com/artifact/net.logstash.logback/logstash-logback-encoder
    runtimeOnly("net.logstash.logback:logstash-logback-encoder:9.0")
}

application {
    mainClass.set("wiretap.demo.MainKt")
}
