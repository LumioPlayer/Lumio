plugins {
    id("lumio.android.feature")
}

android {
    namespace = "org.lumio.feature.history"
}

dependencies {
    implementation(project(":data:repository"))
    implementation(project(":media:playback-api"))

    testImplementation(libs.junit)
    testImplementation(libs.mockk)
    testImplementation(libs.turbine)
    testImplementation(libs.truth)
}
