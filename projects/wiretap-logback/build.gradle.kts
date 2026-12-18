plugins {
    id("org.jetbrains.kotlin.jvm")
}

kotlin {
    jvmToolchain(21)
}

dependencies {
    api(project(":wiretap-slf4j"))
    api("io.reactivex.rxjava3:rxjava:3.1.12")
    api("ch.qos.logback:logback-classic:1.6.8")
    compileOnly("net.logstash.logback:logstash-logback-encoder:9.0")

    testImplementation("org.jetbrains.kotlin:kotlin-test-junit5:2.2.21")
}

tasks.test {
    useJUnitPlatform()
}
