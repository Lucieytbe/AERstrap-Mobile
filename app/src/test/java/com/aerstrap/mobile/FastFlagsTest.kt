package com.aerstrap.mobile
import org.junit.Test;import org.junit.Assert.*
class FastFlagsTest{@Test fun presetsAllowlistOnly(){FastFlags.presets.values.forEach{p->p.keys.forEach{k->assertTrue(k,FastFlags.allowlist.contains(k))}}}}
