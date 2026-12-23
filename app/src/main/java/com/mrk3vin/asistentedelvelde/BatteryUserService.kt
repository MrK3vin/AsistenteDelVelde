package com.mrk3vin.asistentedelvelde

import android.os.RemoteException
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference

class BatteryUserService : IBatteryService.Stub() {
    override fun destroy() {
        System.exit(0)
    }

    override fun readBatteryStats(): String {
        val output = execute(arrayOf("/system/bin/dumpsys", "batterystats"))
        val start = output.indexOf(SUMMARY_HEADER)
        if (start < 0) return ""

        val summary = StringBuilder(SUMMARY_HEADER).append('\n')
        output.substring(start).lineSequence().forEach { line ->
            if (UID_SUMMARY_LINE.containsMatchIn(line.trimStart())) {
                summary.append(line).append('\n')
            }
        }
        return summary.toString()
    }

    override fun listInstalledApps(): String {
        val output = execute(arrayOf("/system/bin/dumpsys", "package"))
        return output.lineSequence()
            .filter { it.contains("Package [") || it.contains("userId=") }
            .joinToString("\n")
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
        )
    }

    private fun execute(command: Array<String>): String {
        val process = try {
            ProcessBuilder(*command).redirectErrorStream(true).start()
        } catch (error: Exception) {
            throw RemoteException("No se pudo ejecutar ${command[0]}: ${error.message}")
        }

        val output = StringBuilder()
        val readError = AtomicReference<Exception?>(null)
        val reader = Thread {
            try {
                process.inputStream.bufferedReader().use { input ->
                    input.forEachLine { line ->
                        synchronized(output) {
                            output.append(line).append('\n')
                        }
                    }
                }
            } catch (error: Exception) {
                readError.set(error)
            }
        }
        reader.start()

        if (!process.waitFor(COMMAND_TIMEOUT_SECONDS, TimeUnit.SECONDS)) {
            process.destroyForcibly()
            reader.join(1_000)
            throw RemoteException("El comando ${command[0]} excedió el tiempo de espera")
        }
        reader.join(2_000)

        readError.get()?.let {
            throw RemoteException("No se pudo leer la salida de ${command[0]}: ${it.message}")
        }
        val text = synchronized(output) { output.toString() }
        if (process.exitValue() != 0) {
            throw RemoteException(text.trim().ifEmpty { "El comando ${command[0]} falló" })
        }
        return text
    }

    private companion object {
        const val SUMMARY_HEADER = "Estimated power use (mAh):"
        const val COMMAND_TIMEOUT_SECONDS = 45L
        val UID_SUMMARY_LINE = Regex("""^Uid\s+(?:u\d+a\d+|\d+):\s*[0-9]""")
    }
}
