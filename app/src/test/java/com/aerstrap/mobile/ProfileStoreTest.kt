package com.aerstrap.mobile

import java.io.File
import java.nio.file.Files
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class ProfileStoreTest {
    @Test fun presetCielGrisUnSeulFlag() {
        val preset = FastFlags.presets["Test Ciel Gris (1 flag)"]
        assertEquals(mapOf("FFlagDebugSkyGray" to "true"), preset)
        assertTrue(FastFlags.validate(preset!!).valid)
    }

    @Test fun profilAllerRetour() {
        val flags = mapOf("FFlagDebugSkyGray" to "true", "DFIntDebugFRMQualityLevelOverride" to "2")
        val decoded = ProfileCodec.decode(ProfileCodec.encode("Test", flags, 123L))
        assertEquals("Test", decoded.name)
        assertEquals(flags, decoded.flags)
        assertEquals(123L, decoded.exportedAt)
    }

    @Test fun profilJsonBrutAccepte() {
        val decoded = ProfileCodec.decode("{\"FFlagDebugSkyGray\":true}")
        assertEquals(mapOf("FFlagDebugSkyGray" to "true"), decoded.flags)
    }

    @Test fun profilHorsAllowlistRefuse() {
        try {
            ProfileCodec.decode("{\"FlagInconnuXYZ\":true}")
            fail("aurait du refuser")
        } catch (expected: Exception) { assertTrue(expected.message!!.contains("allowlist")) }
    }

    @Test fun profilFormatInconnuRefuse() {
        try {
            ProfileCodec.decode("{\"format\":\"autre\",\"version\":1,\"name\":\"x\",\"flags\":{\"FFlagDebugSkyGray\":\"true\"}}")
            fail("aurait du refuser")
        } catch (expected: Exception) { assertTrue(expected.message!!.contains("Format")) }
    }

    @Test fun sauvegardesBorneesEtDerniere() {
        val dir = Files.createTempDirectory("aerstrap-test").toFile()
        val store = LocalStore(dir)
        repeat(12) { i -> store.saveBackup("{\"FFlagDebugSkyGray\":true}", 1_700_000_000_000L + i * 1000L) }
        assertEquals(LocalStore.MAX_BACKUPS, store.listBackups().size)
        assertTrue(store.latestBackup()!!.readText().contains("FFlagDebugSkyGray"))
        try { store.saveBackup("pas du json"); fail("aurait du refuser") } catch (expected: Exception) { }
        dir.deleteRecursively()
    }

    @Test fun historiqueBorneOrdreEtEffacement() {
        val dir = Files.createTempDirectory("aerstrap-test").toFile()
        val store = LocalStore(dir)
        repeat(105) { i -> store.appendHistory("Action$i", "detail", 1_700_000_000_000L + i * 1000L) }
        val history = store.history(200)
        assertEquals(LocalStore.MAX_HISTORY, history.size)
        assertTrue(history.first().contains("Action104"))
        store.clearHistory()
        assertTrue(store.history().isEmpty())
        dir.deleteRecursively()
    }
}
