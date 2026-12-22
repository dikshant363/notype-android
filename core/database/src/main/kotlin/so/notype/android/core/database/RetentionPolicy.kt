package so.notype.android.core.database

private const val DAY_MS = 24L * 60L * 60L * 1_000L

enum class RetentionPolicy(
    val displayName: String,
    val maxAgeMs: Long?,
) {
    NONE("Do not save history", 0L),
    SEVEN_DAYS("Keep 7 days", 7L * DAY_MS),
    THIRTY_DAYS("Keep 30 days", 30L * DAY_MS),
    UNLIMITED("Keep until deleted", null),
    ;

    val savesHistory: Boolean
        get() = this != NONE

    fun pruneCutoffEpochMs(nowEpochMs: Long): Long? {
        val age = maxAgeMs ?: return null
        return if (age == 0L) Long.MAX_VALUE else (nowEpochMs - age).coerceAtLeast(0L)
    }

    companion object {
        const val MILLIS_PER_DAY = DAY_MS

        fun fromName(name: String?): RetentionPolicy =
            entries.firstOrNull { it.name == name } ?: THIRTY_DAYS
    }
}
