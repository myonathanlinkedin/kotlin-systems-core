package main

import core.ByteArrayWrapper
import core.EdgeCache
import core.intersect
import kotlin.random.Random

fun testEmptySets() {
    val clientSet = emptySet<String>()
    val serverSet = emptySet<String>()
    val key = ByteArray(16) { 0 }
    val clientCache = EdgeCache(10)
    val serverCache = EdgeCache(10)
    val result = intersect(clientSet, serverSet, key, key, clientCache, serverCache)
    check(result.isEmpty()) { "Intersection of empty sets should be empty" }
}

fun testNoOverlap() {
    val clientSet = setOf("alice", "bob")
    val serverSet = setOf("carol", "dave")
    val key = ByteArray(16) { 1 }
    val clientCache = EdgeCache(5)
    val serverCache = EdgeCache(5)
    val result = intersect(clientSet, serverSet, key, key, clientCache, serverCache)
    check(result.isEmpty()) { "Intersection should be empty when there is no overlap" }
}

fun testFullOverlap() {
    val clientSet = setOf("x", "y", "z")
    val serverSet = setOf("x", "y", "z")
    val key = ByteArray(16) { 2 }
    val clientCache = EdgeCache(2)
    val serverCache = EdgeCache(2)
    val result = intersect(clientSet, serverSet, key, key, clientCache, serverCache)
    check(result == clientSet) { "Intersection should contain all elements when sets are identical" }
    // Verify cache eviction works (cache size limited to 2)
    check(clientCache.currentSize() <= 2) { "Client cache exceeded its max size" }
    check(serverCache.currentSize() <= 2) { "Server cache exceeded its max size" }
}

fun testPartialOverlapWithCacheEviction() {
    // Create more elements than cache capacity to force eviction
    val clientSet = (1..10).map { "c$it" }.toSet()
    val serverSet = (5..15).map { "c$it" }.toSet()
    val key = ByteArray(16) { 3 }
    val clientCache = EdgeCache(4)
    val serverCache = EdgeCache(4)
    val result = intersect(clientSet, serverSet, key, key, clientCache, serverCache)
    val expected = (5..10).map { "c$it" }.toSet()
    check(result == expected) { "Partial overlap result incorrect. Expected $expected, got $result" }
    // Cache sizes must respect limits
    check(clientCache.currentSize() <= 4) { "Client cache exceeded its max size after eviction" }
    check(serverCache.currentSize() <= 4) { "Server cache exceeded its max size after eviction" }
}

fun testDeterministicKey() {
    // Use a deterministic pseudo‑random key
    val rng = Random(12345)
    val key = ByteArray(16) { rng.nextInt(0, 256).toByte() }
    val clientSet = setOf("apple", "banana")
    val serverSet = setOf("banana", "cherry")
    val clientCache = EdgeCache(10)
    val serverCache = EdgeCache(10)
    val firstRun = intersect(clientSet, serverSet, key, key, clientCache, serverCache)

    // Reset caches and recompute; result must be identical
    val clientCache2 = EdgeCache(10)
    val serverCache2 = EdgeCache(10)
    val secondRun = intersect(clientSet, serverSet, key, key, clientCache2, serverCache2)
    check(firstRun == secondRun) { "Intersection must be deterministic with same key" }
    check(firstRun == setOf("banana")) { "Expected intersection to contain only 'banana'" }
}

fun main() {
    testEmptySets()
    testNoOverlap()
    testFullOverlap()
    testPartialOverlapWithCacheEviction()
    testDeterministicKey()
    println("All tests passed.")
}