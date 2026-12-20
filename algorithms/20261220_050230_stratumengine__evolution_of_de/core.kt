package core

import java.util.TreeMap
import java.util.Collections

data class StratumEntry(val value: String, var priority: Int)

class StratumEngine {
    // Primary storage: key -> entry (value + mutable priority)
    val store = mutableMapOf<String, StratumEntry>()

    // Secondary index: priority -> set of keys, sorted descending by priority
    val priorityIndex = TreeMap<Int, MutableSet<String>>(Collections.reverseOrder())

    /** Insert or replace a key with given value and priority. */
    fun put(key: String, value: String, priority: Int) {
        // If key already exists, remove it from old priority bucket first
        val existing = store[key]
        if (existing != null) {
            removeFromPriorityIndex(key, existing.priority)
        }
        // Store new entry
        store[key] = StratumEntry(value, priority)
        // Add to priority bucket
        addToPriorityIndex(key, priority)
    }

    /** Retrieve the value associated with a key, or null if absent. */
    operator fun get(key: String): String? = store[key]?.value

    /** Remove a key from the engine. Returns true if the key existed. */
    fun remove(key: String): Boolean {
        val entry = store.remove(key) ?: return false
        removeFromPriorityIndex(key, entry.priority)
        return true
    }

    /** Update the priority of an existing key. Returns true if the key existed. */
    fun updatePriority(key: String, newPriority: Int): Boolean {
        val entry = store[key] ?: return false
        if (entry.priority == newPriority) return true
        removeFromPriorityIndex(key, entry.priority)
        entry.priority = newPriority
        addToPriorityIndex(key, newPriority)
        return true
    }

    /** Return up to [limit] keys with highest priority, ordered from highest to lowest. */
    fun topKeys(limit: Int): List<String> {
        if (limit <= 0) return emptyList()
        val result = mutableListOf<String>()
        for ((_, keySet) in priorityIndex) {
            for (k in keySet) {
                result.add(k)
                if (result.size == limit) return result
            }
        }
        return result
    }

    /** Return up to [limit] (key, value) pairs with highest priority, ordered from highest to lowest. */
    fun topEntries(limit: Int): List<Pair<String, String>> {
        val keys = topKeys(limit)
        return keys.map { key -> Pair(key, store[key]!!.value) }
    }

    private fun addToPriorityIndex(key: String, priority: Int) {
        val bucket = priorityIndex.getOrPut(priority) { mutableSetOf() }
        bucket.add(key)
    }

    private fun removeFromPriorityIndex(key: String, priority: Int) {
        val bucket = priorityIndex[priority] ?: return
        bucket.remove(key)
        if (bucket.isEmpty()) {
            priorityIndex.remove(priority)
        }
    }
}