package lumio.buildlogic.plugins

import com.android.build.api.dsl.CommonExtension
import lumio.buildlogic.configureAndroidCompose
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.findByType

class AndroidComposeConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            pluginManager.apply("org.jetbrains.kotlin.plugin.compose")

            val extension = extensions.findByType(CommonExtension::class.java)
                ?: error("Android CommonExtension not found in project ${target.name}")
            configureAndroidCompose(extension)
        }
    }
}
