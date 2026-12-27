package org.lumio.core.designsystem.theme

import androidx.compose.ui.tooling.preview.Preview

/**
 * Multi-device preview annotation representing phone portrait/landscape,
 * foldable unfolded, and large tablet display specs.
 */
@Retention(AnnotationRetention.BINARY)
@Target(AnnotationTarget.ANNOTATION_CLASS, AnnotationTarget.FUNCTION)
@Preview(name = "Phone Portrait", device = "spec:width=412dp,height=915dp", showBackground = true)
@Preview(name = "Phone Landscape", device = "spec:width=915dp,height=412dp", showBackground = true)
@Preview(name = "Foldable", device = "spec:width=673dp,height=841dp", showBackground = true)
@Preview(name = "Tablet", device = "spec:width=1280dp,height=800dp", showBackground = true)
annotation class MultiDevicePreviews
