plugins {
    id("lumio.android.library")
}

android {
    namespace = "org.lumio.nativeffmpeg"
}

dependencies {
    api(libs.jellyfin.media3.ffmpeg)
    implementation(libs.androidx.core.ktx)
}
