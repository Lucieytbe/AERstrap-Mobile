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

class RobloxCheckTest {
    @org.junit.Test
    fun comparaisonIdentique() {
        val m = mapOf("A" to "1", "B" to "true")
        org.junit.Assert.assertTrue(RobloxCheck.compareMaps(m, m).equal)
    }

    @org.junit.Test
    fun comparaisonDifferences() {
        val c = RobloxCheck.compareMaps(
            mapOf("A" to "1", "B" to "2"),
            mapOf("A" to "9", "C" to "3")
        )
        org.junit.Assert.assertFalse(c.equal)
        org.junit.Assert.assertEquals(listOf("B"), c.missing)
        org.junit.Assert.assertEquals(listOf("A"), c.different)
        org.junit.Assert.assertEquals(listOf("C"), c.extra)
    }
}

class BenchmarksTest {
    @org.junit.Test
    fun measureCompteLesIterations() {
        var count = 0
        val r = Benchmarks.measure("test", 50) { count++ }
        org.junit.Assert.assertEquals(50, r.iterations)
        org.junit.Assert.assertTrue(count >= 50)
        org.junit.Assert.assertTrue(r.summary().contains("µs/op"))
    }

    @org.junit.Test
    fun perOpCalcule() {
        val r = Benchmarks.Result("x", 100, 10.0)
        org.junit.Assert.assertEquals(100.0, r.perOpUs, 0.001)
    }
}
