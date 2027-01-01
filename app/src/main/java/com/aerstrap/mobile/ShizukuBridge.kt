package com.aerstrap.mobile

import android.content.Context
import android.content.pm.PackageManager
import rikka.shizuku.Shizuku

object ShizukuBridge {
    const val SHIZUKU_PACKAGE = "moe.shizuku.privileged.api"

    data class Diagnostic(
        val installed: Boolean,
        val active: Boolean,
        val permissionGranted: Boolean
    ) {
        val ready: Boolean
            get() = installed && active && permissionGranted

        fun summary(): String {
            fun mark(ok: Boolean): String = if (ok) "OK" else "NON"
            return listOf(
                "Shizuku installé : " + mark(installed),
                "Shizuku actif (binder) : " + mark(active),
                "Permission Shizuku accordée : " + mark(permissionGranted),
                if (ready) "État : prêt" else "État : non prêt"
            ).joinToString("\n")
        }
    }

    fun installed(context: Context): Boolean {
        return try {
            context.packageManager.getPackageInfo(SHIZUKU_PACKAGE, 0)
            true
        } catch (e: Exception) {
            false
        }
    }

    fun active(): Boolean {
        return try {
            Shizuku.pingBinder()
        } catch (e: Exception) {
            false
        }
    }

    fun permissionGranted(): Boolean {
        return try {
            active() &&
                Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
        } catch (e: Exception) {
            false
        }
    }

    fun diagnostic(context: Context): Diagnostic {
        val isInstalled = installed(context)
        val isActive = isInstalled && active()
        val granted = isActive && permissionGranted()
        return Diagnostic(
            installed = isInstalled,
            active = isActive,
            permissionGranted = granted
        )
    }

    fun available(): Boolean = active()

    fun requestPermission(code: Int = 1001) {
        if (active() && !permissionGranted()) {
            Shizuku.requestPermission(code)
        }
    }
}
