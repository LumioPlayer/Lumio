plugins {
    id("lumio.android.feature")
}

android {
    namespace = "org.lumio.feature.library"
}

dependencies {
    implementation(project(":core:platform"))
    implementation(project(":data:repository"))
    implementation(project(":data:datastore"))
    implementation(project(":media:playback-api"))

    testImplementation(libs.junit)
    testImplementation(libs.mockk)
    testImplementation(libs.turbine)
    testImplementation(libs.truth)
    testImplementation(libs.kotlinx.coroutines.test)
}
