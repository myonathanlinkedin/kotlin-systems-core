package lsm

import java.io.File

fun deleteDirectoryRecursively(dir: File) {
    if (dir.isDirectory) {
        dir.listFiles()?.forEach { child -> deleteDirectoryRecursively(child) }
    }
    dir.delete()
}

fun main() {
    // Prepare clean test environment
    val testDir = "lsm_test"
    val testPath = File(testDir)
    if (testPath.exists()) {
        deleteDirectoryRecursively(testPath)
    }
    testPath.mkdirs()

    // Configuration for the engine
    val config = EngineConfig(
        memTableThreshold = 3,
        maxSSTables = 2,
        dataDir = testDir
    )

    // ---------- Test 1: Basic put/get ----------
    val engine1 = LSMEngine(config)
    engine1.put(1, "alpha")
    engine1.put(2, "beta")
    check(engine1.get(1) == "alpha") { "Test1 failed: expected alpha" }
    check(engine1.get(2) == "beta") { "Test1 failed: expected beta" }
    engine1.close()

    // ---------- Test 2: Delete ----------
    val engine2 = LSMEngine(config)
    engine2.delete(1)
    check(engine2.get(1) == null) { "Test2 failed: expected null after delete" }
    check(engine2.get(2) == "beta") { "Test2 failed: beta should still exist" }
    engine2.close()

    // ---------- Test 3: Flush behavior ----------
    val engine3 = LSMEngine(config)
    engine3.put(3, "gamma")
    engine3.put(4, "delta") // This should trigger a flush (threshold = 3)
    // After flush, data should still be readable
    check(engine3.get(2) == "beta") { "Test3 failed: beta missing after flush" }
    check(engine3.get(3) == "gamma") { "Test3 failed: gamma missing after flush" }
    engine3.close()

    // ---------- Test 4: Recovery after restart ----------
    val engine4 = LSMEngine(config) // Re-open same directory
    check(engine4.get(2) == "beta") { "Test4 failed: beta missing after recovery" }
    check(engine4.get(3) == "gamma") { "Test4 failed: gamma missing after recovery" }
    check(engine4.get(1) == null) { "Test4 failed: key 1 should be deleted after recovery" }
    engine4.close()

    // ---------- Test 5: Compaction ----------
    val engine5 = LSMEngine(config)
    // Insert enough keys to create more than maxSSTables (2) and trigger compaction
    engine5.put(5, "epsilon")
    engine5.put(6, "zeta")
    engine5.put(7, "eta")   // Flush #1
    engine5.put(8, "theta")
    engine5.put(9, "iota")
    engine5.put(10, "kappa") // Flush #2 -> should trigger compaction
    // Verify compaction reduced SSTable count to 1
    check(engine5.sstables.size == 1) { "Test5 failed: expected 1 sstable after compaction, found ${engine5.sstables.size}" }
    // Verify all keys are still accessible
    val expected = mapOf(
        2 to "beta",
        3 to "gamma",
        5 to "epsilon",
        6 to "zeta",
        7 to "eta",
        8 to "theta",
        9 to "iota",
        10 to "kappa"
    )
    for ((k, v) in expected) {
        check(engine5.get(k) == v) { "Test5 failed: key $k expected $v, got ${engine5.get(k)}" }
    }
    engine5.close()

    // Clean up after tests
    deleteDirectoryRecursively(testPath)

    println("All LSM engine tests passed successfully.")
}