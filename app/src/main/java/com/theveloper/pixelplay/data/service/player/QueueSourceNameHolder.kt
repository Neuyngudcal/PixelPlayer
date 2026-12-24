package com.theveloper.pixelplay.data.service.player

import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

/**
 * Name of the source the current queue was started from (album, playlist, "Liked Songs", ...).
 *
 * The queue can be named by the UI, by the saved queue after a cold start, or by a controller outside
 * the UI (Android Auto, the watch). This holder keeps all of them in step.
 */
@Singleton
class QueueSourceNameHolder @Inject constructor() {

    /** Name of the queue being played, or null when it is unknown. */
    @Volatile
    var current: String? = null
        private set

    // Not a StateFlow: starting the same album twice from the car must reach the UI both times.
    private val _namesSetOutsideUi = MutableSharedFlow<String>(
        replay = 1,
        onBufferOverflow = BufferOverflow.DROP_OLDEST
    )

    /** Names the UI has to take over because it did not start the queue itself. */
    val namesSetOutsideUi: SharedFlow<String> = _namesSetOutsideUi.asSharedFlow()

    fun onQueueNamed(name: String) {
        current = name.takeIf { it.isNotBlank() }
    }

    /** Call when Android Auto, the watch or another controller replaces the queue. */
    fun onQueueStartedOutsideUi(name: String) {
        current = name
        _namesSetOutsideUi.tryEmit(name)
    }

    /** Ignored if a new queue was already started, because that queue replaces the saved one. */
    fun restore(name: String?) {
        if (current != null || name.isNullOrBlank()) return
        onQueueStartedOutsideUi(name)
    }
}
