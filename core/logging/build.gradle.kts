plugins {
    id("lumio.android.library")
}

android {
    namespace = "org.lumio.core.logging"

    testOptions {
        unitTests.isReturnDefaultValues = true
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    testImplementation(libs.junit)
}
