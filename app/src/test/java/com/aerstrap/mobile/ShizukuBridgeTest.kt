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
