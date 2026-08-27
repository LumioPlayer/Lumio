package lumio.buildlogic

import com.android.build.api.dsl.ApplicationExtension
import com.android.build.api.dsl.ApplicationProductFlavor
import com.android.build.api.dsl.CommonExtension
import com.android.build.api.dsl.ProductFlavor
import org.gradle.api.Project

enum class FlavorDimension {
    distribution
}

enum class LumioFlavor(val dimension: FlavorDimension, val applicationIdSuffix: String? = null) {
    play(FlavorDimension.distribution),
    extended(FlavorDimension.distribution, applicationIdSuffix = ".extended"),
}

fun Project.configureFlavors(
    commonExtension: CommonExtension<*, *, *, *, *, *>,
    flavorConfigurationBlock: ProductFlavor.(flavor: LumioFlavor) -> Unit = {},
) {
    commonExtension.apply {
        flavorDimensions += FlavorDimension.distribution.name
        productFlavors {
            LumioFlavor.values().forEach { lumioFlavor ->
                create(lumioFlavor.name) {
                    dimension = lumioFlavor.dimension.name
                    flavorConfigurationBlock(this, lumioFlavor)
                    if (this@apply is ApplicationExtension && this is ApplicationProductFlavor) {
                        lumioFlavor.applicationIdSuffix?.let {
                            applicationIdSuffix = it
                        }
                    }
                }
            }
        }
    }
}
