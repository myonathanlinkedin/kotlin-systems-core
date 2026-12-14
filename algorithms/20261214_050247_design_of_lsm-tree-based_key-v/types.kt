package lsm

import java.util.TreeMap

/**
 * Represents a versioned key‑value entry.
 * A null [value] denotes a tombstone (deletion).
 */
data class Entry(
    val key: String,
    val value: String?,
    val timestamp: Long
)