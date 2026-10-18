plugins {
    id("lumio.android.library")
    id("lumio.android.hilt")
}

android {
    namespace = "org.lumio.media.playback.media3"
}

dependencies {
    implementation(project(":core:model"))
    implementation(project(":core:common"))
    implementation(project(":core:coroutine"))
    implementation(project(":core:logging"))
    implementation(project(":core:platform"))
    implementation(project(":media:playback-api"))
    implementation(project(":media:decoder-api"))
    implementation(project(":media:network"))
    implementation(project(":native:ffmpeg"))

    // AndroidX Media3 Core & Modules
    implementation(libs.androidx.media3.exoplayer)
    implementation(libs.androidx.media3.exoplayer.hls)
    implementation(libs.androidx.media3.exoplayer.dash)
    implementation(libs.androidx.media3.exoplayer.rtsp)
    api(libs.androidx.media3.session)
    implementation(libs.androidx.media3.common)
    implementation(libs.androidx.media3.datasource)
    implementation(libs.androidx.media3.datasource.okhttp)
    implementation(libs.androidx.media3.extractor)
    implementation(libs.androidx.media3.ui)

    implementation(libs.androidx.core.ktx)
    implementation(libs.kotlinx.coroutines.android)

    testImplementation(libs.junit)
    testImplementation(libs.mockk)
    testImplementation(libs.truth)
    testImplementation(libs.turbine)
    testImplementation(libs.robolectric)
}
