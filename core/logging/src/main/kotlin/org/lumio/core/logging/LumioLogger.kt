package org.lumio.core.logging

import android.util.Log

interface LumioLogger {
    fun v(tag: String, message: String, throwable: Throwable? = null)
    fun d(tag: String, message: String, throwable: Throwable? = null)
    fun i(tag: String, message: String, throwable: Throwable? = null)
    fun w(tag: String, message: String, throwable: Throwable? = null)
    fun e(tag: String, message: String, throwable: Throwable? = null)
}

object LumioLog : LumioLogger {
    private var isDebug: Boolean = true

    fun setDebug(debug: Boolean) {
        isDebug = debug
    }

    override fun v(tag: String, message: String, throwable: Throwable?) {
        if (isDebug) Log.v(tag, message, throwable)
    }

    override fun d(tag: String, message: String, throwable: Throwable?) {
        if (isDebug) Log.d(tag, message, throwable)
    }

    override fun i(tag: String, message: String, throwable: Throwable?) {
        Log.i(tag, message, throwable)
    }

    override fun w(tag: String, message: String, throwable: Throwable?) {
        Log.w(tag, message, throwable)
    }

    override fun e(tag: String, message: String, throwable: Throwable?) {
        Log.e(tag, message, throwable)
    }
}
