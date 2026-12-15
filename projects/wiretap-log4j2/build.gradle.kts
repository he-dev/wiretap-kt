plugins {
    id("org.jetbrains.kotlin.jvm")
}

kotlin {
    jvmToolchain(21)
}

dependencies {
    api(project(":wiretap-slf4j"))
    api("io.reactivex.rxjava3:rxjava:3.1.12")
    api("org.apache.logging.log4j:log4j-core:2.25.2")
    runtimeOnly("org.apache.logging.log4j:log4j-slf4j2-impl:2.25.2")
}
