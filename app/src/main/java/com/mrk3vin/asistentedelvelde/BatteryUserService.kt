package com.mrk3vin.asistentedelvelde

import android.os.RemoteException
import java.util.ArrayDeque
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference

class BatteryUserService : IBatteryService.Stub() {
    override fun destroy() {
        System.exit(0)
    }

    override fun readBatteryStats(): String {
        val summary = StringBuilder()
        var foundHeader = false
        execute(arrayOf("/system/bin/dumpsys", "batterystats")) { line ->
            if (!foundHeader) {
                if (line.contains(SUMMARY_HEADER)) {
                    foundHeader = true
                    summary.append(SUMMARY_HEADER).append('\n')
                }
                return@execute
            }
            if (UID_SUMMARY_LINE.containsMatchIn(line.trimStart())) {
                summary.append(line).append('\n')
            }
        }
        return if (foundHeader) summary.toString() else ""
    }

    override fun listInstalledApps(): String {
        val filtered = StringBuilder()
        execute(arrayOf("/system/bin/dumpsys", "package")) { line ->
            if (line.contains("Package [") || line.contains("userId=")) {
                filtered.append(line).append('\n')
            }
        }
        return filtered.toString()
    }

    override fun setDataSaver(enabled: Boolean) {
        execute(
            arrayOf(
                "/system/bin/settings",
                "put",
                "global",
                "data_saver_mode",
                if (enabled) "1" else "0"
            )
        ) {}
    }

    private fun execute(command: Array<String>, onLine: (String) -> Unit) {
        val process = try {
            ProcessBuilder(*command).redirectErrorStream(true).start()
        } catch (error: Exception) {
            throw RemoteException("No se pudo ejecutar ${command[0]}: ${error.message}")
        }

        val recentLines = ArrayDeque<String>(ERROR_LINES_LIMIT)
        val readError = AtomicReference<Throwable?>(null)
        val reader = Thread {
            try {
                process.inputStream.bufferedReader().use { input ->
                    input.forEachLine { line ->
                        synchronized(recentLines) {
                            if (recentLines.size >= ERROR_LINES_LIMIT) {
                                recentLines.removeFirst()
                            }
                            recentLines.addLast(line)
                        }
                        onLine(line)
                    }
                }
            } catch (error: Throwable) {
                readError.set(error)
            }
        }
        reader.start()

        try {
            if (!process.waitFor(COMMAND_TIMEOUT_SECONDS, TimeUnit.SECONDS)) {
                process.destroyForcibly()
                reader.join(1_000)
                throw RemoteException("El comando ${command[0]} excedió el tiempo de espera")
            }
            reader.join(2_000)
        } catch (error: InterruptedException) {
            process.destroyForcibly()
            Thread.currentThread().interrupt()
            throw RemoteException("La lectura de ${command[0]} fue interrumpida")
        }

        if (reader.isAlive) {
            process.destroyForcibly()
            throw RemoteException("La lectura de ${command[0]} no terminó a tiempo")
        }
        readError.get()?.let {
            val message = it.message?.takeIf { message -> message.isNotBlank() }
                ?: it.javaClass.simpleName
            throw RemoteException("No se pudo leer la salida de ${command[0]}: $message")
        }
        if (process.exitValue() != 0) {
            val details = synchronized(recentLines) { recentLines.joinToString("\n") }
            throw RemoteException(
                details.take(MAX_ERROR_CHARS).ifEmpty { "El comando ${command[0]} falló" }
            )
        }
    }

    private companion object {
        const val SUMMARY_HEADER = "Estimated power use (mAh):"
        const val COMMAND_TIMEOUT_SECONDS = 45L
        const val ERROR_LINES_LIMIT = 20
        const val MAX_ERROR_CHARS = 2_000
        val UID_SUMMARY_LINE = Regex("""^Uid\s+(?:u\d+a\d+|\d+):\s*[0-9]""")
    }
}
