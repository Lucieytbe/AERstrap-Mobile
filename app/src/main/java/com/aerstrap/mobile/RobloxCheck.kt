package com.aerstrap.mobile

import android.content.Context
import android.os.Build

object RobloxCheck {
    const val ROBLOX_PACKAGE = "com.roblox.client"

    data class Status(
        val installed: Boolean,
        val versionName: String?,
        val versionCode: Long?
    ) {
        fun summary(): String {
            return if (!installed) {
                "Roblox installé : NON"
            } else {
                "Roblox installé : OK" +
                    "\nVersion : " + (versionName ?: "?") +
                    " (" + (versionCode?.toString() ?: "?") + ")"
            }
        }
    }

    data class Comparison(
        val missing: List<String>,
        val different: List<String>,
        val extra: List<String>
    ) {
        val equal: Boolean
            get() = missing.isEmpty() && different.isEmpty() && extra.isEmpty()

        fun summary(): String {
            if (equal) return "Comparaison : identique à l'éditeur"
            val parts = mutableListOf<String>()
            if (missing.isNotEmpty()) {
                parts.add("manquants : " + missing.joinToString(", "))
            }
            if (different.isNotEmpty()) {
                parts.add("différents : " + different.joinToString(", "))
            }
            if (extra.isNotEmpty()) {
                parts.add("en trop : " + extra.joinToString(", "))
            }
            return "Comparaison : " + parts.joinToString(" ; ")
        }
    }

    fun status(context: Context): Status {
        return try {
            val info = context.packageManager.getPackageInfo(ROBLOX_PACKAGE, 0)
            val code = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                info.longVersionCode
            } else {
                @Suppress("DEPRECATION")
                info.versionCode.toLong()
            }
            Status(true, info.versionName, code)
        } catch (e: Exception) {
            Status(false, null, null)
        }
    }

    fun compareMaps(
        expected: Map<String, String>,
        actual: Map<String, String>
    ): Comparison {
        val missing = expected.keys.filter { k -> k !in actual }
        val different = expected.keys.filter { k ->
            k in actual && actual[k] != expected[k]
        }
        val extra = actual.keys.filter { k -> k !in expected }
        return Comparison(missing, different, extra)
    }
}
