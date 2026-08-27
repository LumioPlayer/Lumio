plugins {
    id("lumio.android.library")
}

android {
    namespace = "org.lumio.core.logging"
}

dependencies {
    implementation(libs.androidx.core.ktx)
    testImplementation(libs.junit)
}
