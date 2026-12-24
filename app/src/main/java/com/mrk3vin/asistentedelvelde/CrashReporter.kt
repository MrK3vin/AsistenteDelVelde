package com.mrk3vin.asistentedelvelde

import android.content.Context
import java.io.File

object CrashReporter {
    private const val FILE_NAME = "last_crash.txt"
    private const val MAX_TRACE_CHARS = 16_000
    private var installed = false

    @Synchronized
    fun install(context: Context) {
        if (installed) return
        val applicationContext = context.applicationContext
        val previousHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            record(applicationContext, throwable)
            previousHandler?.uncaughtException(thread, throwable)
        }
        installed = true
    }

    fun record(context: Context, throwable: Throwable) {
        try {
            val trace = throwable.stackTraceToString()
            val limitedTrace = if (trace.length > MAX_TRACE_CHARS) trace.takeLast(MAX_TRACE_CHARS) else trace
            File(context.filesDir, FILE_NAME).writeText(limitedTrace)
        } catch (_: Throwable) {
        }
    }

    fun consume(context: Context): String? {
        val file = File(context.filesDir, FILE_NAME)
        if (!file.exists()) return null
        return try {
            file.readText().also { file.delete() }
        } catch (_: Exception) {
            null
        }
    }
}
