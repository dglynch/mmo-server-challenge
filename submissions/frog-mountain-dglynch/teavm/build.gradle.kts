import org.teavm.gradle.api.OptimizationLevel

plugins {
    id("common-conventions")
    alias(libs.plugins.gdx.teavm)
}

dependencies {
    implementation(libs.gdx.teavm.backend.web)
    implementation(project(":core"))
    implementation(libs.teavm.extras.slf4j)
    teavm(libs.slf4j.simple)
}

gdxTeaVM {
    assets.from(
        configurations.runtimeClasspath
            .get()
            .allDependencies
            .withType(ProjectDependency::class.java)
            .map { project(it.path).tasks.named("processResources") },
    )

    webDefaults {
        mainClass = "com.dglynch.frogmountain.teavm.TeaVMLauncher"
        htmlTitle = "Frog Mountain"
    }

    js {
        devServer {
            enabled = true
            autoBuild = true
            autoReload = true
            optimization = OptimizationLevel.NONE
        }
    }

    js("release") {
        obfuscated = true
        serverPort = 8180
        optimization = OptimizationLevel.BALANCED
    }

    wasm("release") {
        obfuscated = true
        serverPort = 8181
        optimization = OptimizationLevel.BALANCED
    }
}

tasks.register("run") { dependsOn("gdx_teavm_web_wasm_release_run") }

tasks.named("build") { dependsOn("gdx_teavm_web_wasm_release_build") }
