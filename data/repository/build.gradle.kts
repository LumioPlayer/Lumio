plugins {
    id("lumio.android.library")
    id("lumio.android.hilt")
}

android {
    namespace = "org.lumio.data.repository"
}

dependencies {
    implementation(project(":core:model"))
    implementation(project(":core:common"))
    implementation(project(":core:coroutine"))
    implementation(project(":core:logging"))
    implementation(project(":core:platform"))

    implementation(project(":data:database"))
    api(project(":data:datastore"))
    implementation(project(":data:media-store"))
    implementation(project(":data:thumbnail"))

    implementation(libs.androidx.core.ktx)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.androidx.work.runtime.ktx)
    implementation(libs.androidx.hilt.work)
    ksp(libs.androidx.hilt.compiler)

    testImplementation(libs.junit)
    testImplementation(libs.mockk)
    testImplementation(libs.turbine)
    testImplementation(libs.truth)
    testImplementation(libs.kotlinx.coroutines.test)
}
