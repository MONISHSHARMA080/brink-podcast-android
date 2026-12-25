package com.brink.podcast.ui.home

import org.junit.Assert.assertEquals
import org.junit.Test

class HomeHeroCarouselTest {

    @Test
    fun resolveLoopRealIndexWrapsForwardAndBackward() {
        assertEquals(0, resolveLoopRealIndex(virtualPage = 0, realCount = 3))
        assertEquals(1, resolveLoopRealIndex(virtualPage = 1, realCount = 3))
        assertEquals(2, resolveLoopRealIndex(virtualPage = 2, realCount = 3))
        assertEquals(0, resolveLoopRealIndex(virtualPage = 3, realCount = 3))
        assertEquals(2, resolveLoopRealIndex(virtualPage = -1, realCount = 3))
        assertEquals(0, resolveLoopRealIndex(virtualPage = 600, realCount = 3))
        assertEquals(1, resolveLoopRealIndex(virtualPage = 601, realCount = 3))
    }

    @Test
    fun resolveLoopRealIndexHandlesEmptyAndSingleItem() {
        assertEquals(0, resolveLoopRealIndex(virtualPage = 0, realCount = 0))
        assertEquals(0, resolveLoopRealIndex(virtualPage = 5, realCount = 0))
        assertEquals(0, resolveLoopRealIndex(virtualPage = 0, realCount = 1))
        assertEquals(0, resolveLoopRealIndex(virtualPage = 12, realCount = 1))
    }
}
