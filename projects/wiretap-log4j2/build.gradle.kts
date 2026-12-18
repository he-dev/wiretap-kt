plugins {
    // https://plugins.gradle.org/plugin/org.jetbrains.kotlin.jvm
    id("org.jetbrains.kotlin.jvm")
}

kotlin {
    jvmToolchain(21)
}

dependencies {
    api(project(":wiretap-slf4j"))
    // https://mvnrepository.com/artifact/io.reactivex.rxjava3/rxjava
    api("io.reactivex.rxjava3:rxjava:3.1.12")
    // https://mvnrepository.com/artifact/org.apache.logging.log4j/log4j-core
    api("org.apache.logging.log4j:log4j-core:2.25.2")
    // https://mvnrepository.com/artifact/org.apache.logging.log4j/log4j-slf4j2-impl
    runtimeOnly("org.apache.logging.log4j:log4j-slf4j2-impl:2.25.2")
}
