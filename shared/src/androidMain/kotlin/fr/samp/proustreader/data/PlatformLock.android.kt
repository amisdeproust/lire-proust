package fr.samp.proustreader.data

import java.util.concurrent.locks.ReentrantLock
import kotlin.concurrent.withLock

actual class PlatformLock actual constructor() {
    private val lock = ReentrantLock()

    actual fun <T> withLock(block: () -> T): T = lock.withLock(block)
}
