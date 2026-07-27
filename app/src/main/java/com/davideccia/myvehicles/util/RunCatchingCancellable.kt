package com.davideccia.myvehicles.util

import kotlinx.coroutines.CancellationException

/**
 * Like [runCatching], but never swallows [CancellationException].
 *
 * Plain `runCatching` around a suspending body also catches the cancellation signal, so a
 * screen that goes away mid-operation looks like a *failed* operation and the coroutine
 * reports an error instead of simply stopping. Always prefer this in ViewModels/repositories.
 */
inline fun <T> runCatchingCancellable(block: () -> T): Result<T> =
    runCatching(block).onFailure { if (it is CancellationException) throw it }
