package com.mrk3vin.asistentedelvelde

import android.content.Context
import java.io.File

object CrashReporter {
    private const val FILE_NAME = "last_crash.txt"
    private var installed = false

    @Synchronized
    fun install(context: Context) {
        if (installed) return
        installed = true
        val applicationContext = context.applicationContext
        val previousHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            record(applicationContext, throwable)
            previousHandler?.uncaughtException(thread, throwable)
        }
    }

    fun record(context: Context, throwable: Throwable) {
        try {
            File(context.filesDir, FILE_NAME).writeText(throwable.stackTraceToString())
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
