plugins {
    id("lumio.android.feature")
}

android {
    namespace = "org.lumio.feature.player"

    lint {
        disable += "UnsafeOptInUsageError"
    }
}

tasks.withType<Test>().configureEach {
    maxHeapSize = "2048m"
}

dependencies {
    implementation(project(":core:logging"))
    implementation(project(":core:platform"))
    implementation(project(":core:coroutine"))
    implementation(project(":data:repository"))
    implementation(project(":data:datastore"))
    implementation(project(":media:playback-api"))
    implementation(project(":media:decoder-api"))
    implementation(project(":media:subtitles"))

    implementation(libs.androidx.media3.ui)
    implementation(libs.androidx.media3.common)
    implementation(libs.androidx.media3.cast)
    implementation(libs.play.services.cast.framework)
    implementation(libs.androidx.mediarouter)
    implementation(libs.coil.compose)

    testImplementation(libs.junit)
    testImplementation(libs.mockk)
    testImplementation(libs.turbine)
    testImplementation(libs.truth)
    testImplementation(libs.kotlinx.coroutines.test)
}
