package core

import kotlin.math.*

data class Bucket<K, V>(val key: K, var value: V)

class PositionIndependentCache<K, V>(initialCapacity: Int = 8) {
    var capacity: Int = if (initialCapacity < 1) 8 else {
        var cap = 1
        while (cap < initialCapacity) cap = cap shl 1
        cap
    }
    var table: Array<Bucket<K, V>?> = arrayOfNulls(capacity)
    var size: Int = 0
    private val loadFactor = 0.5

    private fun indexFor(hash: Int): Int = hash and (capacity - 1)

    private fun needResize(): Boolean = size.toDouble() / capacity > loadFactor

    private fun resize() {
        val oldTable = table
        capacity = capacity shl 1
        table = arrayOfNulls(capacity)
        size = 0
        for (bucket in oldTable) {
            if (bucket != null) {
                put(bucket.key, bucket.value)
            }
        }
    }

    fun put(key: K, value: V): V? {
        check(key != null) { "Null keys are not supported" }
        if (needResize()) resize()
        var idx = indexFor(key.hashCode())
        while (true) {
            val existing = table[idx]
            if (existing == null) {
                table[idx] = Bucket(key, value)
                size++
                return null
            } else if (existing.key == key) {
                val old = existing.value
                existing.value = value
                return old
            } else {
                idx = (idx + 1) and (capacity - 1)
            }
        }
    }

    operator fun get(key: K): V? {
        check(key != null) { "Null keys are not supported" }
        var idx = indexFor(key.hashCode())
        while (true) {
            val bucket = table[idx] ?: return null
            if (bucket.key == key) return bucket.value
            idx = (idx + 1) and (capacity - 1)
        }
    }

    fun remove(key: K): V? {
        check(key != null) { "Null keys are not supported" }
        var idx = indexFor(key.hashCode())
        while (true) {
            val bucket = table[idx] ?: return null
            if (bucket.key == key) {
                val oldValue = bucket.value
                table[idx] = null
                size--
                // Rehash subsequent cluster
                var nextIdx = (idx + 1) and (capacity - 1)
                while (true) {
                    val nextBucket = table[nextIdx] ?: break
                    table[nextIdx] = null
                    size--
                    put(nextBucket.key, nextBucket.value)
                    nextIdx = (nextIdx + 1) and (capacity - 1)
                }
                return oldValue
            } else {
                idx = (idx + 1) and (capacity - 1)
            }
        }
    }

    fun containsKey(key: K): Boolean = get(key) != null

    fun clear() {
        table = arrayOfNulls(capacity)
        size = 0
    }

    fun keys(): List<K> {
        val list = mutableListOf<K>()
        for (bucket in table) {
            if (bucket != null) list.add(bucket.key)
        }
        return list
    }

    fun values(): List<V> {
        val list = mutableListOf<V>()
        for (bucket in table) {
            if (bucket != null) list.add(bucket.value)
        }
        return list
    }
}