plugins {
    `kotlin-dsl`
}

group = "lumio.buildlogic"

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

dependencies {
    compileOnly(libs.android.gradlePlugin)
    compileOnly(libs.kotlin.gradlePlugin)
    compileOnly(libs.compose.compiler.gradlePlugin)
    compileOnly(libs.ksp.gradlePlugin)
    compileOnly(libs.room.gradlePlugin)
    compileOnly(libs.hilt.gradlePlugin)
    compileOnly(libs.detekt.gradlePlugin)
}

gradlePlugin {
    plugins {
        register("androidApplication") {
            id = "lumio.android.application"
            implementationClass = "lumio.buildlogic.plugins.AndroidApplicationConventionPlugin"
        }
        register("androidLibrary") {
            id = "lumio.android.library"
            implementationClass = "lumio.buildlogic.plugins.AndroidLibraryConventionPlugin"
        }
        register("androidFeature") {
            id = "lumio.android.feature"
            implementationClass = "lumio.buildlogic.plugins.AndroidFeatureConventionPlugin"
        }
        register("androidCompose") {
            id = "lumio.android.compose"
            implementationClass = "lumio.buildlogic.plugins.AndroidComposeConventionPlugin"
        }
        register("androidHilt") {
            id = "lumio.android.hilt"
            implementationClass = "lumio.buildlogic.plugins.AndroidHiltConventionPlugin"
        }
        register("androidRoom") {
            id = "lumio.android.room"
            implementationClass = "lumio.buildlogic.plugins.AndroidRoomConventionPlugin"
        }
        register("jvmLibrary") {
            id = "lumio.jvm.library"
            implementationClass = "lumio.buildlogic.plugins.JvmLibraryConventionPlugin"
        }
    }
}
