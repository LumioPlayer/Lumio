plugins {
    id("lumio.android.library")
    id("lumio.android.hilt")
    id("lumio.android.compose")
}

android {
    namespace = "org.lumio.media.playback.libvlc"
}

dependencies {
    implementation(project(":core:model"))
    implementation(project(":core:common"))
    implementation(project(":core:coroutine"))
    implementation(project(":core:logging"))
    implementation(project(":media:playback-api"))
    implementation(project(":media:decoder-api"))

    implementation(libs.videolan.libvlc)

    implementation(libs.androidx.core.ktx)
    implementation(libs.kotlinx.coroutines.android)

    testImplementation(libs.junit)
    testImplementation(libs.mockk)
    testImplementation(libs.truth)
    testImplementation(libs.turbine)
    testImplementation(libs.kotlinx.coroutines.test)
}
