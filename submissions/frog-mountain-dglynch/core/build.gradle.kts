plugins {
    id("common-conventions")
    `java-library`
}

dependencies {
    api(libs.gdx.core)
    api(project(":shared"))
}
