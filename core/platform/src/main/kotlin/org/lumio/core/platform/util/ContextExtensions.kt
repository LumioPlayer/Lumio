package org.lumio.core.platform.util

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper

/**
 * Traverses ContextWrapper hierarchy to find the enclosing Activity.
 */
tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

inline fun <reified T : Activity> Context.findActivityAs(): T? = findActivity() as? T
