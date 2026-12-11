plugins {
    id("common-conventions")
    application
}

application { mainClass = "com.dglynch.frogmountain.lwjgl3.Lwjgl3Launcher" }

dependencies {
    implementation(libs.gdx.backend.lwjgl3)
    implementation(variantOf(libs.gdx.platform) { classifier("natives-desktop") })
    implementation(project(":core"))
    runtimeOnly(libs.rainbowgum)

    constraints {
        implementation(libs.lwjgl.core)
        implementation(libs.lwjgl.glfw)
        implementation(libs.lwjgl.jemalloc)
        implementation(libs.lwjgl.openal)
        implementation(libs.lwjgl.opengl)
        implementation(libs.lwjgl.stb)
    }
}

application {
    applicationDefaultJvmArgs =
        listOf(
            "--enable-native-access=ALL-UNNAMED",
            "--add-exports=java.base/jdk.internal.misc=ALL-UNNAMED",
            "--sun-misc-unsafe-memory-access=deny",
        )
}

tasks.withType<JavaExec>().configureEach { environment("__GL_THREADED_OPTIMIZATIONS", 0) }
