plugins {
    id("common-conventions")
    application
}

application { mainClass = "com.dglynch.frogmountain.server.ServerLauncher" }

dependencies {
    implementation(project(":shared"))
    runtimeOnly(libs.rainbowgum)
}
