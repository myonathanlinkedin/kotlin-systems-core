package main

class Allocator {

    /**
     * Computes the Pareto‑optimal allocations of objects under two constraints:
     *   * totalMemory ≤ capacity
     *   * totalDma    ≤ bandwidth
     *
     * The Pareto frontier contains allocations that are not strictly dominated:
     *   (m1, d1) dominates (m2, d2) iff m1 ≤ m2 && d1 ≤ d2 && (m1 < m2 || d1 < d2)
     *
     * @param objects   list of candidate objects
     * @param capacity  maximum SPM memory available
     * @param bandwidth maximum DMA bandwidth per allocation step
     * @return list of AllocationResult forming the Pareto frontier (unsorted)
     */
    fun computeParetoFrontier(
        objects: List<ObjectSpec>,
        capacity: Int,
        bandwidth: Int
    ): List<AllocationResult> {
        // Map from (memory, dma) to the set of object ids achieving that pair
        val frontier = mutableMapOf<Pair<Int, Int>, Set<Int>>()
        // Start with empty allocation
        frontier[Pair(0, 0)] = emptySet()

        for (obj in objects) {
            // Snapshot current entries to avoid concurrent modification
            val currentEntries = frontier.entries.toList()
            for ((pair, ids) in currentEntries) {
                val newMem = pair.first + obj.memory
                val newDma = pair.second + obj.dma
                // Early discard if both constraints are already exceeded
                if (newMem > capacity && newDma > bandwidth) continue

                val newPair = Pair(newMem, newDma)
                // If an existing entry dominates the new one, skip insertion
                if (isDominatedByAny(newPair, frontier.keys)) continue

                // Insert new entry
                frontier[newPair] = ids + obj.id

                // Remove any existing entries that are now dominated by the new entry
                val dominatedKeys = frontier.keys.filter { existing ->
                    existing != newPair && dominates(newPair, existing)
                }
                for (key in dominatedKeys) {
                    frontier.remove(key)
                }
            }
        }

        // Filter entries that respect both hard constraints
        val feasible = frontier.filter { (pair, _) ->
            pair.first <= capacity && pair.second <= bandwidth
        }

        // Convert to AllocationResult list
        return feasible.map { (pair, ids) ->
            AllocationResult(
                allocatedIds = ids,
                totalMemory = pair.first,
                totalDma = pair.second
            )
        }
    }

    // Returns true if a dominates b (a is better or equal in both dimensions and strictly better in at least one)
    private fun dominates(a: Pair<Int, Int>, b: Pair<Int, Int>): Boolean {
        return a.first <= b.first && a.second <= b.second &&
                (a.first < b.first || a.second < b.second)
    }

    // Returns true if any key in the set dominates the candidate pair
    private fun isDominatedByAny(candidate: Pair<Int, Int>, keys: Set<Pair<Int, Int>>): Boolean {
        for (key in keys) {
            if (dominates(key, candidate)) return true
        }
        return false
    }
}