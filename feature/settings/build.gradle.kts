plugins {
    id("lumio.android.feature")
}

android {
    namespace = "org.lumio.feature.settings"
}

dependencies {
    implementation(project(":core:platform"))
    implementation(project(":data:repository"))
    implementation(project(":data:datastore"))
    implementation(libs.coil.compose)

    testImplementation(libs.junit)
    testImplementation(libs.mockk)
    testImplementation(libs.turbine)
    testImplementation(libs.truth)
}
