package com.aerstrap.mobile

import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import org.json.JSONObject

/** Profil AERstrap exportable : un nom + des FastFlags deja valides. */
data class AerProfile(val name: String, val flags: Map<String, String>, val exportedAt: Long)

object ProfileCodec {
    const val FORMAT = "aerstrap-profile"
    const val VERSION = 1

    fun encode(name: String, flags: Map<String, String>, exportedAt: Long): String {
        require(name.isNotBlank()) { "Nom de profil vide" }
        val v = FastFlags.validate(flags); val problems = v.unknownKeys.map { "flag hors allowlist: $it" } + v.errors
        require(problems.isEmpty()) { problems.joinToString("; ") }
        val flagsJson = JSONObject()
        flags.toSortedMap().forEach { (key, value) ->
            flagsJson.put(key, value)
        }
        return JSONObject()
            .put("format", FORMAT)
            .put("version", VERSION)
            .put("name", name.trim())
            .put("exportedAt", exportedAt)
            .put("flags", flagsJson)
            .toString(2)
    }

    /** Accepte le format AERstrap et, en secours, un JSON brut de flags. */
    fun decode(text: String): AerProfile {
        val root = JSONObject(text.trim())
        val profile = if (root.has("format")) {
            require(root.optString("format") == FORMAT) { "Format de profil inconnu" }
            require(root.optInt("version", -1) == VERSION) { "Version de profil non supportee" }
            val flagsObject = root.optJSONObject("flags") ?: error("Champ flags absent")
            AerProfile(root.optString("name", "Profil importe"), toFlags(flagsObject), root.optLong("exportedAt", 0L))
        } else {
            AerProfile("Profil importe (JSON brut)", toFlags(root), 0L)
        }
        require(profile.name.isNotBlank()) { "Nom de profil vide" }
        require(profile.flags.isNotEmpty()) { "Profil sans flag" }
        val v = FastFlags.validate(profile.flags); val problems = v.unknownKeys.map { "flag hors allowlist: $it" } + v.errors
        require(problems.isEmpty()) { problems.joinToString("; ") }
        return profile
    }

    private fun toFlags(obj: JSONObject): Map<String, String> {
        val result = linkedMapOf<String, String>()
        val keys = obj.keys()
        while (keys.hasNext()) {
            val key = keys.next()
            result[key] = when (val value = obj.get(key)) {
                is Boolean, is Int, is String -> value.toString()
                is Long -> value.toString()
                else -> error("Type non supporte pour $key")
            }
        }
        return result
    }
}

/** Stockage local prive : sauvegardes ClientAppSettings + journal borne. */
class LocalStore(private val filesDir: File) {
    private val backupDir = File(filesDir, "backups")
    private val historyFile = File(filesDir, "history.tsv")

    fun saveBackup(rawClientAppSettings: String, now: Long = System.currentTimeMillis()): File {
        JSONObject(rawClientAppSettings.trim()) // refuse une sauvegarde illisible
        backupDir.mkdirs()
        val stamp = SimpleDateFormat("yyyyMMdd-HHmmss-SSS", Locale.US).format(Date(now))
        val file = File(backupDir, "ClientAppSettings-$stamp.json")
        file.writeText(rawClientAppSettings.trim() + "\n")
        listBackups().drop(MAX_BACKUPS).forEach { it.delete() }
        return file
    }

    fun listBackups(): List<File> =
        backupDir.listFiles { f -> f.isFile && f.name.startsWith("ClientAppSettings-") }
            ?.sortedByDescending { it.name } ?: emptyList()

    fun latestBackup(): File? = listBackups().firstOrNull()

    fun appendHistory(action: String, detail: String, now: Long = System.currentTimeMillis()) {
        filesDir.mkdirs()
        val clean = { s: String -> s.replace('\t', ' ').replace('\n', ' ').trim() }
        val lines = readHistoryLines().toMutableList()
        lines += "$now\t${clean(action)}\t${clean(detail)}"
        historyFile.writeText(lines.takeLast(MAX_HISTORY).joinToString("\n") + "\n")
    }

    fun history(limit: Int = 30): List<String> {
        val format = SimpleDateFormat("dd/MM HH:mm", Locale.FRANCE)
        return readHistoryLines().takeLast(limit).reversed().map { line ->
            val parts = line.split('\t', limit = 3)
            if (parts.size == 3) "${format.format(Date(parts[0].toLongOrNull() ?: 0L))} - ${parts[1]} - ${parts[2]}" else line
        }
    }

    fun clearHistory() { if (historyFile.exists()) historyFile.delete() }

    private fun readHistoryLines(): List<String> =
        if (historyFile.exists()) historyFile.readLines().filter { it.isNotBlank() } else emptyList()

    companion object {
        const val MAX_BACKUPS = 10
        const val MAX_HISTORY = 100
    }
}
