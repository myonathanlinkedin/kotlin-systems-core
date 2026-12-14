package lsm

fun main() {
    // -------------------------------------------------------------------------
    // Configuration: tiny thresholds to force frequent flushes/compactions.
    // -------------------------------------------------------------------------
    val tree = LSMTree(maxMemSize = 2, maxRuns = 2)

    // --------------------------- Basic put / get ---------------------------
    tree.put("a", "1")
    assert(tree.get("a") == "1") { "GET after first PUT failed" }

    tree.put("b", "2")
    // Next put triggers a flush because maxMemSize == 2.
    tree.put("c", "3")
    assert(tree.runCount() == 1) { "Expected one run after first flush" }
    assert(tree.get("a") == "1") { "GET a after flush failed" }
    assert(tree.get("b") == "2") { "GET b after flush failed" }
    assert(tree.get("c") == "3") { "GET c (still in memtable) failed" }

    // --------------------------- Delete (tombstone) ---------------------------
    tree.delete("b")
    assert(tree.get("b") == null) { "DELETE semantics broken" }

    // Force another flush → second run.
    tree.put("d", "4")   // mem: c,d
    tree.put("e", "5")   // triggers flush of c,d
    assert(tree.runCount() == 2) { "Expected two runs before compaction" }

    // Next put creates third run → compaction should collapse to one run.
    tree.put("f", "6")
    assert(tree.runCount() == 1) { "Compaction did not reduce run count" }

    // --------------------------- Verify state after compaction -------------
    assert(tree.get("a") == "1") { "a lost after compaction" }
    assert(tree.get("b") == null) { "b tombstone lost after compaction" }
    assert(tree.get("c") == "3") { "c lost after compaction" }
    assert(tree.get("d") == "4") { "d lost after compaction" }
    assert(tree.get("e") == "5") { "e lost after compaction" }
    assert(tree.get("f") == "6") { "f missing after compaction" }

    // --------------------------- Overwrite existing key --------------------
    tree.put("a", "10")
    assert(tree.get("a") == "10") { "Overwrite of a failed" }

    // --------------------------- Stress: many puts to trigger multiple cycles
    // The loop forces enough activity to cause several flush/compact cycles.
    for (i in 1..20) {
        tree.put("k$i", "v$i")
    }
    // After many operations the tree must still answer correctly for a few keys.
    assert(tree.get("a") == "10") { "Final check of a failed" }
    assert(tree.get("k5") == "v5") { "Final check of k5 failed" }

    // --------------------------- Edge case: read non‑existent key ----------
    assert(tree.get("nonexistent") == null) { "Non‑existent key should return null" }

    println("All LSMTree tests passed.")
}