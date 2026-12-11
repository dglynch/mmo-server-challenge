plugins {
    java
    id("com.diffplug.spotless")
    id("dev.openjavaformat.java-format")
}

val libs = extensions.getByType<VersionCatalogsExtension>().named("libs")

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(27)
    }
}

tasks.withType<JavaCompile>().configureEach {
    options.release = 25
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

dependencies {
    compileOnly(libs.findLibrary("slf4j-api").get())
}
