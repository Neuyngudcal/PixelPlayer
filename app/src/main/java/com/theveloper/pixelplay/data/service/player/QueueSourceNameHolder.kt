package com.theveloper.pixelplay.data.service.player

import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Name of the source the current queue was started from (album, playlist, "Liked Songs", ...).
 *
 * The UI knows this name, but the queue itself is saved and restored by the playback service. This
 * holder lets the service store the name with the queue and hand it back after a cold start.
 */
@Singleton
class QueueSourceNameHolder @Inject constructor() {

    /** Name of the queue being played, or null when it is unknown. */
    @Volatile
    var current: String? = null
        private set

    private val _restoredName = MutableStateFlow<String?>(null)

    /** Name read back from the saved queue. Only the service's restore changes it. */
    val restoredName: StateFlow<String?> = _restoredName.asStateFlow()

    fun onQueueNamed(name: String) {
        current = name.takeIf { it.isNotBlank() }
    }

    /** Ignored if a new queue was already started, because that queue replaces the saved one. */
    fun restore(name: String?) {
        if (current != null || name.isNullOrBlank()) return
        current = name
        _restoredName.value = name
    }
}
