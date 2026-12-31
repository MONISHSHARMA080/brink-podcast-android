package com.brink.podcast.ui

import com.brink.podcast.model.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

@SingleIn(AppScope::class)
@Inject
class NotificationPermissionRequester {

    private val _requests = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val requests: SharedFlow<Unit> = _requests.asSharedFlow()

    fun requestIfNeeded() {
        _requests.tryEmit(Unit)
    }
}
