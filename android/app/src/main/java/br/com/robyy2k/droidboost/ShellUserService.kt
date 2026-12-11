package br.com.robyy2k.droidboost

import android.content.Context
import kotlin.system.exitProcess

/**
 * UserService do Shizuku: roda num processo com identidade shell (UID 2000),
 * o mesmo nível de um `adb shell`. É o caminho suportado na API 13.x —
 * Shizuku.newProcess é privado/depreciado.
 */
class ShellUserService : IShellService.Stub {

    constructor() : super()
    constructor(@Suppress("UNUSED_PARAMETER") context: Context) : super()

    override fun exec(command: String): String {
        return try {
            val process = ProcessBuilder("sh", "-c", command)
                .redirectErrorStream(true)
                .start()
            val output = process.inputStream.bufferedReader().readText()
            val code = process.waitFor()
            "$code\n$output"
        } catch (e: Exception) {
            "-1\n${e.message}"
        }
    }

    override fun destroy() {
        exitProcess(0)
    }
}
