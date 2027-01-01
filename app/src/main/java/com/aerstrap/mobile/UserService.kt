package com.aerstrap.mobile

import java.io.File
import kotlin.system.exitProcess

class UserService : IUserService.Stub() {

    override fun destroy() {
        exitProcess(0)
    }

    override fun exit() {
        destroy()
    }

    override fun ping(): String {
        return "pong uid=" + android.os.Process.myUid()
    }

    override fun writeClientAppSettings(json: String?): String {
        if (json.isNullOrBlank()) {
            return "ERREUR: JSON vide"
        }
        return try {
            val file = clientAppSettingsFile()
            file.parentFile?.mkdirs()
            file.writeText(json)
            "OK: " + file.absolutePath + " (" + file.length() + " octets)"
        } catch (e: Exception) {
            "ERREUR: " + e.javaClass.simpleName + ": " + e.message
        }
    }

    override fun readClientAppSettings(): String {
        return try {
            val file = clientAppSettingsFile()
            if (file.exists()) file.readText() else ""
        } catch (e: Exception) {
            "ERREUR: " + e.javaClass.simpleName + ": " + e.message
        }
    }

    private fun clientAppSettingsFile(): File {
        return File(
            "/storage/emulated/0/Android/data/com.roblox.client" +
                "/files/ClientSettings/ClientAppSettings.json"
        )
    }
}
