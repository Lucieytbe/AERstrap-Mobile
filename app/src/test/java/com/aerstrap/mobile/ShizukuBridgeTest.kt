package com.aerstrap.mobile

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ShizukuBridgeTest {
    @Test
    fun diagnosticPretQuandLesTroisEtatsSontOk() {
        val d = ShizukuBridge.Diagnostic(
            installed = true,
            active = true,
            permissionGranted = true
        )
        assertTrue(d.ready)
        assertTrue(d.summary().contains("État : prêt"))
    }

    @Test
    fun diagnosticNonPretSansPermission() {
        val d = ShizukuBridge.Diagnostic(
            installed = true,
            active = true,
            permissionGranted = false
        )
        assertFalse(d.ready)
        assertTrue(d.summary().contains("Permission Shizuku accordée : NON"))
    }
}

class FastFlagsValidateTest {
    @org.junit.Test
    fun presetValide() {
        val v = FastFlags.validate(FastFlags.presets["Stable 60 A21s"]!!)
        org.junit.Assert.assertTrue(v.valid)
    }

    @org.junit.Test
    fun flagInconnuBloque() {
        val v = FastFlags.validate(mapOf("FFlagInconnuXYZ" to "true"))
        org.junit.Assert.assertFalse(v.valid)
        org.junit.Assert.assertTrue(v.summary().contains("BLOQUÉ"))
    }
}

class FastFlagsAllowlistTest {
    @org.junit.Test
    fun valeurVideBloque() {
        val key = FastFlags.allowlist.first()
        val v = FastFlags.validate(mapOf(key to ""))
        org.junit.Assert.assertFalse(v.valid)
        org.junit.Assert.assertTrue(v.summary().contains("valeur vide"))
    }

    @org.junit.Test
    fun filteredRetireLesInconnus() {
        val key = FastFlags.allowlist.first()
        val out = FastFlags.filtered(mapOf(key to "true", "Inconnu" to "1"))
        org.junit.Assert.assertEquals(setOf(key), out.keys)
    }

    @org.junit.Test
    fun tousLesPresetsSontValides() {
        FastFlags.presets.values.forEach { flags ->
            org.junit.Assert.assertTrue(FastFlags.validate(flags).valid)
        }
    }
}
