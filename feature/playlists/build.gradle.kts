plugins {
    id("lumio.android.feature")
}

android {
    namespace = "org.lumio.feature.playlists"
}

dependencies {
    implementation(project(":data:repository"))
    implementation(project(":media:playback-api"))
    implementation(libs.coil.compose)

    testImplementation(libs.junit)
    testImplementation(libs.mockk)
    testImplementation(libs.turbine)
    testImplementation(libs.truth)
}
