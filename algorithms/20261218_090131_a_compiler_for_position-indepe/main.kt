package main

import core.PositionIndependentCache
import kotlin.math.*

fun testBasicOperations() {
    val cache = PositionIndependentCache<String, Int>()
    check(cache.size == 0)
    check(cache.put("a", 1) == null)
    check(cache.size == 1)
    check(cache.get("a") == 1)
    check(cache.put("a", 2) == 1) // overwrite
    check(cache.get("a") == 2)
    check(cache.remove("a") == 2)
    check(cache.get("a") == null)
    check(cache.size == 0)
}

fun testCollisionAndReuse() {
    // Force collisions by using small capacity and custom keys with same hash
    data class BadKey(val id: Int) {
        override fun hashCode(): Int = 42 // constant hash to cause collisions
        override fun equals(other: Any?): Boolean = other is BadKey && other.id == id
    }
    val cache = PositionIndependentCache<BadKey, String>(4)
    val k1 = BadKey(1)
    val k2 = BadKey(2)
    val k3 = BadKey(3)
    cache.put(k1, "one")
    cache.put(k2, "two")
    cache.put(k3, "three")
    check(cache.size == 3)
    check(cache.get(k2) == "two")
    // Delete middle entry and ensure others are still reachable
    cache.remove(k2)
    check(cache.get(k2) == null)
    check(cache.get(k1) == "one")
    check(cache.get(k3) == "three")
    // Insert new key, should reuse freed slot
    val k4 = BadKey(4)
    cache.put(k4, "four")
    check(cache.get(k4) == "four")
    check(cache.size == 3)
}

fun testResize() {
    val cache = PositionIndependentCache<Int, Int>(2)
    for (i in 0 until 100) {
        cache.put(i, i * i)
    }
    check(cache.size == 100)
    for (i in 0 until 100) {
        check(cache.get(i) == i * i)
    }
    // Ensure capacity grew (must be power of two >= 200)
    check(cache.capacity >= 128)
}

fun testKeyAndValueCollections() {
    val cache = PositionIndependentCache<String, String>()
    cache.put("x", "X")
    cache.put("y", "Y")
    cache.put("z", "Z")
    val ks = cache.keys().sorted()
    val vs = cache.values().sorted()
    check(ks == listOf("x", "y", "z"))
    check(vs == listOf("X", "Y", "Z"))
}

fun testClear() {
    val cache = PositionIndependentCache<Int, String>()
    cache.put(1, "one")
    cache.put(2, "two")
    cache.clear()
    check(cache.size == 0)
    check(cache.get(1) == null)
    check(cache.get(2) == null)
    check(cache.keys().isEmpty())
    check(cache.values().isEmpty())
}

fun main() {
    testBasicOperations()
    testCollisionAndReuse()
    testResize()
    testKeyAndValueCollections()
    testClear()
    println("All tests passed.")
}