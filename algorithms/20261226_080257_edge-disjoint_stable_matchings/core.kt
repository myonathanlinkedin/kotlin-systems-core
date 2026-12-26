package core

import kotlin.math.*

data class StableRoommates(val n: Int, val originalPrefs: Array<List<Int>>) {
    // Compute rank matrix for O(1) comparisons
    private fun computeRank(): Array<IntArray> {
        val rank = Array(n) { IntArray(n) { -1 } }
        for (i in 0 until n) {
            val list = originalPrefs[i]
            for (pos in list.indices) {
                rank[i][list[pos]] = pos
            }
        }
        return rank
    }

    // Public API: find a single stable matching using Irving's algorithm
    fun findStableMatching(): Map<Int, Int>? {
        val rank = computeRank()
        // Deep copy mutable preference lists
        val prefs = Array(n) { originalPrefs[it].toMutableList() }
        if (!phaseOne(prefs, rank)) return null
        if (!phaseTwo(prefs, rank)) return null
        // Build matching: each participant's first (and only) choice
        val matching = mutableMapOf<Int, Int>()
        for (i in 0 until n) {
            if (prefs[i].size != 1) return null
            val partner = prefs[i][0]
            matching[i] = partner
        }
        // Ensure symmetry
        for ((i, j) in matching) {
            if (matching[j] != i) return null
        }
        return matching
    }

    // Public API: find two edge‑disjoint stable matchings if they exist
    fun findEdgeDisjointStableMatchings(): Pair<Map<Int, Int>, Map<Int, Int>>? {
        val first = findStableMatching() ?: return null
        // Build modified preferences by deleting edges of the first matching
        val modified = Array(n) { originalPrefs[it].toMutableList() }
        for ((a, b) in first) {
            modified[a].remove(b)
            modified[b].remove(a)
        }
        // Run Irving on the modified instance
        val secondInstance = StableRoommates(n, modified.map { it.toList() }.toTypedArray())
        val second = secondInstance.findStableMatching() ?: return null
        // Verify edge‑disjointness
        for ((a, b) in first) {
            if (second[a] == b) return null
        }
        return Pair(first, second)
    }

    // ---------- Irving's Algorithm ----------
    private fun phaseOne(prefs: Array<MutableList<Int>>, rank: Array<IntArray>): Boolean {
        var changed: Boolean
        do {
            changed = false
            for (i in 0 until n) {
                if (prefs[i].isEmpty()) return false
                val firstChoice = prefs[i][0]
                // i proposes to firstChoice; firstChoice rejects all worse than i
                val idx = rank[firstChoice][i]
                if (idx == -1) return false // should not happen
                val toRemove = mutableListOf<Int>()
                for (k in prefs[firstChoice]) {
                    if (rank[firstChoice][k] > idx) {
                        toRemove.add(k)
                    }
                }
                for (k in toRemove) {
                    prefs[firstChoice].remove(k)
                    prefs[k].remove(firstChoice)
                    if (prefs[k].isEmpty()) return false
                }
                changed = true
            }
        } while (changed)
        // Check no empty lists
        for (list in prefs) if (list.isEmpty()) return false
        return true
    }

    private fun phaseTwo(prefs: Array<MutableList<Int>>, rank: Array<IntArray>): Boolean {
        while (true) {
            val rotation = findRotation(prefs, rank) ?: break
            eliminateRotation(prefs, rotation)
            // After elimination, check for empty lists
            for (list in prefs) if (list.isEmpty()) return false
        }
        // All lists should be size 1
        for (list in prefs) if (list.size != 1) return false
        return true
    }

    // Find a rotation; returns list of (i, j) pairs or null if none
    private fun findRotation(prefs: Array<MutableList<Int>>, rank: Array<IntArray>): List<Pair<Int, Int>>? {
        for (start in 0 until n) {
            if (prefs[start].size <= 1) continue
            val rotation = mutableListOf<Pair<Int, Int>>()
            var i = start
            val visited = BooleanArray(n)
            while (true) {
                if (visited[i]) break
                visited[i] = true
                val j = prefs[i][0]
                rotation.add(Pair(i, j))
                // Find i's position in j's list
                val posInJ = prefs[j].indexOf(i)
                if (posInJ == -1 || posInJ + 1 >= prefs[j].size) {
                    // No second element, cannot continue rotation
                    break
                }
                val next = prefs[j][posInJ + 1]
                i = next
                if (i == start) {
                    // Completed a cycle
                    return rotation
                }
            }
        }
        return null
    }

    private fun eliminateRotation(prefs: Array<MutableList<Int>>, rotation: List<Pair<Int, Int>>) {
        for ((i, j) in rotation) {
            // Remove j from i's list (it is the first element)
            prefs[i].removeAt(0)
            // Also remove i from j's list
            prefs[j].remove(i)
        }
    }
}