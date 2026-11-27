package com.itznikk.memo.capture

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow

sealed interface CaptureEvent {
    data class Saved(val memoryId: Long, val title: String) : CaptureEvent
    data class Duplicate(val existingId: Long, val title: String) : CaptureEvent
    data class BlockedProtected(val reason: String) : CaptureEvent
    data class Error(val message: String) : CaptureEvent
}

object CaptureBridge {
    private val _triggerRequests = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val triggerRequests = _triggerRequests.asSharedFlow()

    private val _serviceConnected = MutableStateFlow(false)
    val serviceConnected = _serviceConnected.asStateFlow()

    private val _captureEvents = MutableSharedFlow<CaptureEvent>(extraBufferCapacity = 8)
    val captureEvents = _captureEvents.asSharedFlow()

    fun requestCapture(source: String) {
        _triggerRequests.tryEmit(source)
    }

    fun setServiceConnected(connected: Boolean) {
        _serviceConnected.value = connected
    }

    fun emitEvent(event: CaptureEvent) {
        _captureEvents.tryEmit(event)
    }
}
