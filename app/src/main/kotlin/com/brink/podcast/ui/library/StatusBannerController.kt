package com.brink.podcast.ui.library

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

internal data class StatusBannerMessage(
    val text: String,
    val isError: Boolean = false,
)

internal class StatusBannerController(
    private val scope: CoroutineScope,
    private val infoDurationMs: Long = INFO_STATUS_DURATION_MS,
) {
    private val _state = MutableStateFlow<StatusBannerMessage?>(null)
    val state: StateFlow<StatusBannerMessage?> = _state.asStateFlow()

    private var dismissJob: Job? = null

    fun show(
        message: String,
        isError: Boolean = false,
        autoDismiss: Boolean = true,
    ) {
        dismissJob?.cancel()
        val next = StatusBannerMessage(text = message, isError = isError)
        _state.value = next
        if (autoDismiss) {
            val durationMs = if (isError) ERROR_STATUS_DURATION_MS else infoDurationMs
            dismissJob = scope.launch {
                delay(durationMs)
                if (_state.value == next) {
                    _state.value = null
                }
            }
        }
    }

    fun dismiss() {
        dismissJob?.cancel()
        dismissJob = null
        _state.value = null
    }

    private companion object {
        const val INFO_STATUS_DURATION_MS = 2_000L
        const val ERROR_STATUS_DURATION_MS = 3_500L
    }
}
