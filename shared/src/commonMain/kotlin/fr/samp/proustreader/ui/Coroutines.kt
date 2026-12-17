package fr.samp.proustreader.ui

import kotlin.coroutines.cancellation.CancellationException

/**
 * Comme `runCatching`, sauf qu'une annulation n'est jamais prise pour une erreur : elle est
 * relancée. Un chargement lancé par `LaunchedEffect` est annulé dès que ses clés changent
 * (un nouveau chargement le remplace) ; capturer cette annulation affichait à tort l'écran
 * d'erreur « The coroutine scope left the composition ».
 */
inline fun <T> runCatchingUnlessCancelled(block: () -> T): Result<T> =
    try {
        Result.success(block())
    } catch (cancellation: CancellationException) {
        throw cancellation
    } catch (error: Throwable) {
        Result.failure(error)
    }
