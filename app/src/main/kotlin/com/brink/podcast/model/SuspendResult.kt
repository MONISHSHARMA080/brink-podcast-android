package com.brink.podcast.model

import kotlin.coroutines.cancellation.CancellationException

inline fun <R> runSuspendCatching(block: () -> R): Result<R> =
    runCatching(block).onFailure { error ->
        if (error is CancellationException) throw error
    }
