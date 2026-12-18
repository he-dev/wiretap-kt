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
    // https://mvnrepository.com/artifact/ch.qos.logback/logback-classic
    api("ch.qos.logback:logback-classic:1.6.8")
    // https://mvnrepository.com/artifact/net.logstash.logback/logstash-logback-encoder
    compileOnly("net.logstash.logback:logstash-logback-encoder:9.0")

    // https://mvnrepository.com/artifact/org.jetbrains.kotlin/kotlin-test-junit5
    testImplementation("org.jetbrains.kotlin:kotlin-test-junit5:2.2.21")
}

tasks.test {
    useJUnitPlatform()
}
