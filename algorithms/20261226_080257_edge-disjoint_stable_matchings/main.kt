package main

import core.StableRoommates
import kotlin.random.Random

// Utility: check stability of a matching
fun isStable(matching: Map<Int, Int>, prefs: Array<List<Int>>): Boolean {
    var n = prefs.size
    for (i in 0 until n) {
        val partner = matching[i] ?: return false
        val iPrefs = prefs[i]
        val partnerRank = iPrefs.indexOf(partner)
        // Any person before partner in i's list?
        for (kIdx in 0 until partnerRank) {
            val k = iPrefs[kIdx]
            val kPartner = matching[k] ?: continue
            val kPrefs = prefs[k]
            if (kPrefs.indexOf(i) < kPrefs.indexOf(kPartner)) {
                // i and k prefer each other over current partners -> blocking pair
                return false
            }
        }
    }
    return true
}

// Enumerate all perfect matchings for even n (brute force, n <= 8)
fun allPerfectMatchings(n: Int): List<Map<Int, Int>> {
    require(n % 2 == 0)
    val result = mutableListOf<Map<Int, Int>>()
    fun backtrack(available: MutableSet<Int>, current: MutableMap<Int, Int>) {
        if (available.isEmpty()) {
            result.add(current.toMap())
            return
        }
        val i = available.first()
        available.remove(i)
        for (j in available) {
            val newCurrent = current.toMutableMap()
            newCurrent[i] = j
            newCurrent[j] = i
            val newAvailable = available.toMutableSet()
            newAvailable.remove(j)
            backtrack(newAvailable, newCurrent)
        }
    }
    backtrack((0 until n).toMutableSet(), mutableMapOf())
    return result
}

// Unit tests
fun testIrvingSimple() {
    // Example with a stable matching
    val prefs = arrayOf(
        listOf(1, 2, 3),
        listOf(0, 2, 3),
        listOf(3, 0, 1),
        listOf(2, 0, 1)
    )
    val sr = StableRoommates(4, prefs)
    val matching = sr.findStableMatching()
    check(matching != null) { "Expected a stable matching" }
    check(isStable(matching!!, prefs)) { "Matching not stable" }
}

fun testEdgeDisjointExists() {
    // Construct an instance known to have two edge‑disjoint stable matchings
    val prefs = arrayOf(
        listOf(1, 2, 3, 4),
        listOf(0, 2, 3, 4),
        listOf(3, 0, 1, 4),
        listOf(2, 0, 1, 4),
        listOf(0, 1, 2, 3) // participant 4 is indifferent but placed last
    )
    val sr = StableRoommates(5, prefs) // odd n -> no perfect matching
    check(sr.findStableMatching() == null) { "Odd number of participants should yield null" }

    // Use even n=4 subinstance
    val evenPrefs = arrayOf(
        listOf(1, 2, 3),
        listOf(0, 2, 3),
        listOf(3, 0, 1),
        listOf(2, 0, 1)
    )
    val srEven = StableRoommates(4, evenPrefs)
    val pair = srEven.findEdgeDisjointStableMatchings()
    check(pair != null) { "Expected two edge‑disjoint stable matchings" }
    val (m1, m2) = pair!!
    check(isStable(m1, evenPrefs)) { "First matching not stable" }
    check(isStable(m2, evenPrefs)) { "Second matching not stable" }
    // Verify edge‑disjointness
    for ((a, b) in m1) {
        check(m2[a] != b) { "Matchings share edge ($a,$b)" }
    }
}

fun testNoEdgeDisjoint() {
    // Instance with a unique stable matching
    val prefs = arrayOf(
        listOf(1, 2, 3),
        listOf(0, 2, 3),
        listOf(0, 1, 3),
        listOf(0, 1, 2)
    )
    val sr = StableRoommates(4, prefs)
    val pair = sr.findEdgeDisjointStableMatchings()
    check(pair == null) { "Should not find edge‑disjoint stable matchings" }
}

fun testExhaustiveSmall() {
    // Verify algorithm finds a matching whenever one exists for n=4
    val allPrefs = listOf(
        listOf(1, 2, 3),
        listOf(0, 2, 3),
        listOf(0, 1, 3),
        listOf(0, 1, 2)
    )
    // Randomly generate a few instances and compare with brute force
    repeat(20) {
        var n = 4
        val randPrefs = Array(n) { mutableListOf<Int>() }
        for (i in 0 until n) {
            val others = (0 until n).filter { it != i }.shuffled()
            randPrefs[i].addAll(others)
        }
        val prefsArray = Array(n) { randPrefs[it].toList() }
        val sr = StableRoommates(n, prefsArray)
        val algMatch = sr.findStableMatching()
        // Brute force check existence
        val allMatchings = allPerfectMatchings(n)
        var exists = false
        for (m in allMatchings) {
            if (isStable(m, prefsArray)) {
                exists = true
                break
            }
        }
        check((algMatch != null) == exists) { "Mismatch between algorithm and brute force" }
    }
}

fun main() {
    testIrvingSimple()
    testEdgeDisjointExists()
    testNoEdgeDisjoint()
    testExhaustiveSmall()
    println("All tests passed.")
}