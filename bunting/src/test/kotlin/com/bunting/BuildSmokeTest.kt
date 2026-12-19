package com.bunting

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class BuildSmokeTest {
    @Test
    fun bundleVersionIsPinned() {
        assertEquals("2026-12-19.1", BuildInfo.CONFORMANCE_BUNDLE_VERSION)
    }
}
