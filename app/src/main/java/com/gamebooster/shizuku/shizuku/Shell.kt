package com.gamebooster.shizuku.shizuku

import rikka.shizuku.ShizukuRemoteProcess

object Shell {

    data class Result(val exitCode: Int, val stdout: String, val stderr: String) {
        val isSuccess: Boolean get() = exitCode == 0
    }

    fun exec(command: String): Result {
        val process = ShizukuRemoteProcess(arrayOf("sh", "-c", command), null, null)
        return try {
            val stdout = process.inputStream.bufferedReader().use { it.readText() }
            val stderr = process.errorStream.bufferedReader().use { it.readText() }
            Result(process.waitFor(), stdout.trim(), stderr.trim())
        } finally {
            process.destroy()
        }
    }

    fun execChecked(command: String): String {
        val result = exec(command)
        check(result.isSuccess) {
            "«$command» завершилась с кодом ${result.exitCode}: " +
                result.stderr.ifBlank { result.stdout.ifBlank { "нет вывода" } }
        }
        return result.stdout
    }
}
