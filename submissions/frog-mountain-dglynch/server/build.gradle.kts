plugins {
    id("common-conventions")
    application
}

application { mainClass = "com.dglynch.frogmountain.server.ServerLauncher" }

dependencies {
    implementation(project(":shared"))
    implementation(libs.netty)
    runtimeOnly(libs.rainbowgum)
}

application {
    applicationDefaultJvmArgs = listOf("--enable-native-access=ALL-UNNAMED")
}
