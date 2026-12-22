package so.notype.android.core.audio

/**
 * Generation-guarded capture timing tracker ensuring stale startup callbacks cannot
 * report readiness after cancellation or restart, while preserving capture start time
 * independently of the first non-silent audio frame.
 *
 * Adapted idiomatically from upstream NoType `Sources/RecordingCaptureTiming.swift` (MIT).
 */
class RecordingCaptureTiming {
    data class ReadyEvent(
        val generation: Long,
        val startedAtNanos: Long,
    )

    private val lock = Any()
    private var generation: Long = 0L
    private var startedAtNanos: Long? = null
    private var reportedReady: Boolean = false

    fun prepare(): Long = synchronized(lock) {
        invalidateLocked()
        generation
    }

    fun start(startedAtNanos: Long, generation: Long) {
        synchronized(lock) {
            if (this.generation == generation && this.startedAtNanos == null) {
                this.startedAtNanos = startedAtNanos
            }
        }
    }

    fun invalidate() {
        synchronized(lock) {
            invalidateLocked()
        }
    }

    fun recordingStartIfReady(rms: Float): ReadyEvent? = synchronized(lock) {
        val start = startedAtNanos ?: return null
        if (reportedReady || !rms.isFinite() || rms <= 0f) return null
        reportedReady = true
        ReadyEvent(generation = generation, startedAtNanos = start)
    }

    fun isCurrent(generation: Long): Boolean = synchronized(lock) {
        this.generation == generation
    }

    fun isCurrent(event: ReadyEvent): Boolean = synchronized(lock) {
        startedAtNanos != null && this.generation == event.generation
    }

    private fun invalidateLocked() {
        generation += 1L
        startedAtNanos = null
        reportedReady = false
    }
}
