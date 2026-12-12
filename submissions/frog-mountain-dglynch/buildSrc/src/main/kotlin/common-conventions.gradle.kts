import net.ltgt.gradle.errorprone.errorprone
import net.ltgt.gradle.nullaway.nullaway

plugins {
    java
    id("com.diffplug.spotless")
    id("dev.openjavaformat.java-format")
    id("net.ltgt.errorprone")
    id("net.ltgt.nullaway")
}

val libs = extensions.getByType<VersionCatalogsExtension>().named("libs")

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(27)
    }
}

tasks.withType<JavaCompile>().configureEach {
    options.release = 25
    options.errorprone {
        disableAllChecks = true
        nullaway {
            handleTestAssertionLibraries = true
        }
    }
}

repositories {
    mavenCentral()
}

spotless {
    kotlin {
        ktfmt(libs.findVersion("ktfmt").get().requiredVersion).kotlinlangStyle()
    }
    kotlinGradle {
        ktfmt(libs.findVersion("ktfmt").get().requiredVersion).kotlinlangStyle()
    }
}

nullaway {
    onlyNullMarked = true
    jspecifyMode = true
    error()
}

dependencies {
    implementation(libs.findLibrary("jspecify").get())

    compileOnly(libs.findLibrary("slf4j-api").get())

    testImplementation(libs.findLibrary("assertj").get())
    testImplementation(libs.findLibrary("junit-jupiter").get())
    testRuntimeOnly(libs.findLibrary("junit-platform-launcher").get())

    errorprone(libs.findLibrary("errorprone-core").get())
    errorprone(libs.findLibrary("nullaway").get())
}

tasks.test {
    useJUnitPlatform()
}
