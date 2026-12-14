package lsm

import java.util.TreeMap

/**
 * In‑memory mutable component of the LSM tree.
 * It stores entries in key order for deterministic flushing.
 */
class MemTable(private val maxSize: Int) {
    private val map = TreeMap<String, Entry>()
    val size: Int
        get() = map.size

    fun put(entry: Entry) {
        map[entry.key] = entry
    }

    operator fun get(key: String): Entry? = map[key]

    fun clear() {
        map.clear()
    }

    fun snapshot(): List<Entry> = map.values.toList()
}

/**
 * Immutable on‑disk run (a sorted string table).
 * In this reference implementation it lives in memory.
 */
class Run(entries: List<Entry>) {
    private val map = TreeMap<String, Entry>()

    init {
        for (e in entries) {
            map[e.key] = e
        }
    }

    operator fun get(key: String): Entry? = map[key]

    fun allEntries(): Collection<Entry> = map.values
}

/**
 * A minimal LSM‑tree with bounded tail (maximum number of runs).
 * Flushes when the memtable exceeds [maxMemSize] and compacts
 * when the number of runs exceeds [maxRuns].
 */
class LSMTree(
    private val maxMemSize: Int = 4,
    private val maxRuns: Int = 3
) {
    private var timestampCounter: Long = 0L
    private val memTable = MemTable(maxMemSize)
    private val runs = mutableListOf<Run>()

    /** Generates a strictly increasing timestamp. */
    private fun nextTimestamp(): Long {
        timestampCounter += 1L
        return timestampCounter
    }

    /** Public API: insert or update a key. */
    fun put(key: String, value: String) {
        val entry = Entry(key, value, nextTimestamp())
        memTable.put(entry)
        maybeFlush()
    }

    /** Public API: delete a key (writes a tombstone). */
    fun delete(key: String) {
        val entry = Entry(key, null, nextTimestamp())
        memTable.put(entry)
        maybeFlush()
    }

    /** Public API: retrieve the latest visible value for a key. */
    operator fun get(key: String): String? {
        // 1. Search the mutable component.
        val memEntry = memTable.get(key)
        if (memEntry != null) {
            return memEntry.value          // May be null → tombstone.
        }

        // 2. Search immutable runs from newest to oldest.
        for (i in runs.indices.reversed()) {
            val entry = runs[i].get(key)
            if (entry != null) {
                return entry.value
            }
        }
        return null
    }

    /** Flushes the memtable if it exceeds the configured size. */
    private fun maybeFlush() {
        if (memTable.size > maxMemSize) {
            flushMemTable()
            if (runs.size > maxRuns) {
                compactRuns()
            }
        }
    }

    /** Moves the current memtable contents to a new immutable run. */
    private fun flushMemTable() {
        val newRun = Run(memTable.snapshot())
        runs.add(newRun)
        memTable.clear()
    }

    /**
     * Compacts all existing runs into a single run.
     * The merge respects timestamps so that the newest version wins.
     */
    private fun compactRuns() {
        val merged = TreeMap<String, Entry>()
        // Older runs first; newer runs overwrite older entries.
        for (run in runs) {
            for (e in run.allEntries()) {
                merged[e.key] = e
            }
        }
        runs.clear()
        runs.add(Run(merged.values.toList()))
    }

    // -------------------------------------------------------------------------
    // Helper methods for unit‑testing and introspection (public by design).
    // -------------------------------------------------------------------------
    fun runCount(): Int = runs.size
    fun memSize(): Int = memTable.size
}