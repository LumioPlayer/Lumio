package org.lumio.core.model.scan

import kotlinx.serialization.Serializable

@Serializable
data class ScanLocation(
    val id: String,
    val uri: String,
    val path: String? = null,
    val isMediaStore: Boolean = false,
    val lastScannedAt: Long = 0L,
    val isEnabled: Boolean = true,
)
