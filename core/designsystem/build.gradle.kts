plugins {
    id("lumio.android.library")
    id("lumio.android.compose")
}

android {
    namespace = "org.lumio.core.designsystem"
}

dependencies {
    implementation(project(":core:model"))
    implementation(project(":core:common"))
    implementation(project(":core:platform"))

    implementation(libs.coil.compose)
    implementation(libs.androidx.core.ktx)

    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
}
