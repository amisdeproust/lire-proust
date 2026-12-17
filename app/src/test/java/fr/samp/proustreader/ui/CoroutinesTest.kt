package fr.samp.proustreader.ui

import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.yield
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CoroutinesTest {
    @Test
    fun cancellationIsNotReportedAsAFailure() {
        var captured: Result<Unit>? = null
        runBlocking {
            val job = launch { captured = runCatchingUnlessCancelled { delay(60_000) } }
            yield()
            job.cancelAndJoin()
        }
        assertNull("Une annulation ne doit pas produire de résultat (ni donc d'écran d'erreur).", captured)
    }

    @Test
    fun realErrorsAreStillReported() {
        val result = runCatchingUnlessCancelled { error("base illisible") }
        assertTrue(result.isFailure)
        assertEquals("base illisible", result.exceptionOrNull()?.message)
        assertEquals(42, runCatchingUnlessCancelled { 42 }.getOrNull())
    }
}
