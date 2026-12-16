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
    runtimeOnly("net.logstash.logback:logstash-logback-encoder:9.0")
}

application {
    mainClass.set("wiretap.demo.MainKt")
}
