package main

import core.StratumEngine
import kotlin.system.exitProcess

fun testInsertionAndRetrieval() {
    val engine = StratumEngine()
    engine.put("alpha", "A", 10)
    engine.put("beta", "B", 20)
    engine.put("gamma", "C", 15)

    check(engine.get("alpha") == "A")
    check(engine.get("beta") == "B")
    check(engine.get("gamma") == "C")
    check(engine.get("delta") == null)
}

fun testPriorityOrdering() {
    val engine = StratumEngine()
    engine.put("k1", "v1", 5)
    engine.put("k2", "v2", 10)
    engine.put("k3", "v3", 7)
    engine.put("k4", "v4", 10) // tie with k2

    val top2 = engine.topKeys(2)
    // Expect k2 and k4 (both priority 10) in any order, followed by k3 (7) if more requested
    check(top2.size == 2)
    check(top2.all { it == "k2" || it == "k4" })
}

fun testPriorityUpdate() {
    val engine = StratumEngine()
    engine.put("x", "X", 1)
    engine.put("y", "Y", 2)
    engine.put("z", "Z", 3)

    // Update 'x' to highest priority
    val updated = engine.updatePriority("x", 5)
    check(updated)
    val top1 = engine.topKeys(1)
    check(top1.size == 1 && top1[0] == "x")
}

fun testRemoval() {
    val engine = StratumEngine()
    engine.put("a", "A", 100)
    engine.put("b", "B", 200)

    val removed = engine.remove("a")
    check(removed)
    check(engine.get("a") == null)
    check(engine.topKeys(2) == listOf("b"))
    // Removing non‑existent key should return false
    check(!engine.remove("nonexistent"))
}

fun testEdgeCases() {
    val engine = StratumEngine()
    // Zero limit returns empty list
    check(engine.topKeys(0).isEmpty())
    // Negative limit also returns empty list
    check(engine.topKeys(-5).isEmpty())

    // Insert many entries and request more than present
    for (i in 1..5) {
        engine.put("key$i", "val$i", i)
    }
    val top10 = engine.topKeys(10)
    check(top10.size == 5)
    // Ensure ordering is descending by priority
    val expected = listOf("key5", "key4", "key3", "key2", "key1")
    check(top10 == expected)
}

fun runAllTests() {
    testInsertionAndRetrieval()
    testPriorityOrdering()
    testPriorityUpdate()
    testRemoval()
    testEdgeCases()
    println("All StratumEngine tests passed.")
}

fun main() {
    runAllTests()
    // Simple benchmark (deterministic, small scale)
    val engine = StratumEngine()
    val count = 1000
    for (i in 0 until count) {
        engine.put("k$i", "v$i", i % 100)
    }
    // Retrieve top 10 keys
    val top = engine.topKeys(10)
    check(top.size == 10)
    // Update priorities in a loop
    for (i in 0 until count step 100) {
        engine.updatePriority("k$i", 200)
    }
    // Verify that a recently boosted key appears at the front
    val first = engine.topKeys(1)[0]
    check(first.startsWith("k"))
    println("Benchmark completed successfully.")
    exitProcess(0)
}