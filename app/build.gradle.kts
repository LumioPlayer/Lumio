plugins {
    id("lumio.android.application")
    id("lumio.android.hilt")
    id("lumio.android.compose")
    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "org.lumio.player"

    defaultConfig {
        applicationId = "org.lumio.player"
        versionCode = 1
        versionName = "1.0.0"

        ndk {
            abiFilters.addAll(listOf("arm64-v8a", "armeabi-v7a"))
        }
    }

    compileOptions {
        isCoreLibraryDesugaringEnabled = true
    }

    buildTypes {
        release {
            signingConfig = signingConfigs.getByName("debug")
        }
    }

    lint {
        checkReleaseBuilds = false
        abortOnError = false
    }
}

dependencies {
    coreLibraryDesugaring(libs.android.desugar.jdk.libs)

    implementation(project(":core:model"))
    implementation(project(":core:common"))
    implementation(project(":core:coroutine"))
    implementation(project(":core:logging"))
    implementation(project(":core:platform"))
    implementation(project(":core:designsystem"))

    implementation(project(":media:playback-api"))
    implementation(project(":media:playback-media3"))
    implementation(libs.androidx.media3.session)
    implementation(project(":media:decoder-api"))
    implementation(project(":media:metadata"))
    implementation(project(":media:subtitles"))
    implementation(project(":media:network"))
    implementation(project(":native:ffmpeg"))

    implementation(project(":data:database"))
    implementation(project(":data:datastore"))
    implementation(project(":data:media-store"))
    implementation(project(":data:thumbnail"))
    implementation(project(":data:repository"))

    implementation(project(":feature:library"))
    implementation(project(":feature:player"))
    implementation(project(":feature:playlists"))
    implementation(project(":feature:favorites"))
    implementation(project(":feature:history"))
    implementation(project(":feature:settings"))
    implementation(project(":feature:diagnostics"))

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.fragment.ktx)
    implementation(libs.play.services.cast.framework)
    implementation(libs.androidx.mediarouter)
    implementation(libs.androidx.media3.cast)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.hilt.navigation.compose)
    implementation(libs.androidx.profileinstaller)
    implementation(libs.coil.compose)

    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
}
