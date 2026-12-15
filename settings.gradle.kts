pluginManagement {
    repositories {
        gradlePluginPortal()
        mavenCentral()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)

    repositories {
        mavenCentral()
    }
}

rootProject.name = "wiretap-kt"

include("wiretap")
include("wiretap-slf4j")
include("demo-logback")

project(":wiretap").projectDir = file("projects/wiretap")
project(":wiretap-slf4j").projectDir = file("projects/wiretap-slf4j")
project(":demo-logback").projectDir = file("projects/demo-logback")

include("wiretap-logback")
project(":wiretap-logback").projectDir = file("projects/wiretap-logback")

include("wiretap-log4j2")
project(":wiretap-log4j2").projectDir = file("projects/wiretap-log4j2")

include("demo-log4j2")
project(":demo-log4j2").projectDir = file("projects/demo-log4j2")
