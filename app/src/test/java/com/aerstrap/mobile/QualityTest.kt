package com.aerstrap.mobile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
class QualityTest {
    @Test fun tousPresetsValides() {
        FastFlags.presets.forEach { (name, flags) ->
            assertTrue(name, FastFlags.validate(flags).valid)
        }
    }
    @Test fun ultraExisteEtValide() {
        val ultra = FastFlags.presets["Ultra low-end"]
        assertTrue(ultra != null && ultra.isNotEmpty())
        assertTrue(FastFlags.validate(ultra!!).valid)
    }
    @Test fun allerRetourJson() {
        val flags = FastFlags.presets.values.first()
        assertEquals(flags, FastFlags.parse(FastFlags.toJson(flags)))
    }
}
