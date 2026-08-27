plugins {
    id("lumio.android.library")
    id("lumio.android.hilt")
}

android {
    namespace = "org.lumio.data.mediastore"
}

dependencies {
    implementation(project(":core:model"))
    implementation(project(":core:common"))
    implementation(project(":core:coroutine"))
    implementation(project(":core:logging"))
    implementation(project(":media:metadata"))
    implementation(project(":data:database"))

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.work.runtime.ktx)
    implementation(libs.androidx.hilt.work)
    ksp(libs.androidx.hilt.compiler)

    testImplementation(libs.junit)
    testImplementation(libs.truth)
    testImplementation(libs.robolectric)
}
