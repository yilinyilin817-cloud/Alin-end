package com.example.ALin.utils

import org.junit.Assert.*
import org.junit.Test

class ProactiveMessageManagerTest {

    @Test
    fun testGetRandomDelay() {
        val lowDelay = ProactiveMessageManager.getRandomDelay(1)
        assertTrue(lowDelay in (6 * 3600 * 1000)..(12 * 3600 * 1000))

        val medDelay = ProactiveMessageManager.getRandomDelay(2)
        assertTrue(medDelay in (3 * 3600 * 1000)..(6 * 3600 * 1000))

        val highDelay = ProactiveMessageManager.getRandomDelay(3)
        assertTrue(highDelay in (1 * 3600 * 1000)..(3 * 3600 * 1000))
    }

    @Test
    fun testGetProactiveGreeting() {
        val greeting = ProactiveMessageManager.getProactiveGreeting("温柔")
        assertNotNull(greeting)
        assertTrue(greeting.isNotBlank())
    }
}
