plugins {
    id("lumio.android.feature")
}

android {
    namespace = "org.lumio.feature.diagnostics"
}

dependencies {
    implementation(project(":data:repository"))
    implementation(project(":media:playback-api"))
    implementation(project(":media:decoder-api"))

    testImplementation(libs.junit)
    testImplementation(libs.mockk)
    testImplementation(libs.turbine)
    testImplementation(libs.truth)
    testImplementation(libs.kotlinx.coroutines.test)
}
