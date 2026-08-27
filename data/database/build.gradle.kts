plugins {
    id("lumio.android.library")
    id("lumio.android.room")
    id("lumio.android.hilt")
}

android {
    namespace = "org.lumio.data.database"
}

dependencies {
    implementation(project(":core:model"))
    implementation(project(":core:common"))
    implementation(project(":core:logging"))

    implementation(libs.androidx.core.ktx)
    implementation(libs.kotlinx.coroutines.android)

    testImplementation(libs.junit)
    testImplementation(libs.truth)
    testImplementation(libs.robolectric)
}
