import kotlin.math.*

fun main() {
    // Helper to assert equality with descriptive message
    fun assertEqual(actual: Int, expected: Int, message: String) {
        check(actual == expected) { "FAIL: $message – expected $expected, got $actual" }
    }

    // Test 1: Empty array
    run {
        val arr = intArrayOf()
        val result = interpolationSearch(arr, 5)
        assertEqual(result.index, -1, "Empty array should not find any element")
    }

    // Test 2: Single-element array – key present
    run {
        val arr = intArrayOf(42)
        val result = interpolationSearch(arr, 42)
        assertEqual(result.index, 0, "Single-element array should find the key at index 0")
    }

    // Test 3: Single-element array – key absent
    run {
        val arr = intArrayOf(42)
        val result = interpolationSearch(arr, 7)
        assertEqual(result.index, -1, "Single-element array should not find absent key")
    }

    // Test 4: Uniformly distributed sorted array
    run {
        val arr = IntArray(101) { it * 10 } // 0,10,20,...,1000
        val keys = listOf(0, 250, 500, 1000, 999)
        val expectedIndices = listOf(0, 25, 50, 100, -1)
        for (i in keys.indices) {
            val result = interpolationSearch(arr, keys[i])
            assertEqual(result.index, expectedIndices[i], "Uniform array search for ${keys[i]}")
        }
    }

    // Test 5: Non‑uniform sorted array
    run {
        val arr = intArrayOf(1, 2, 4, 8, 16, 32, 64, 128, 256, 512, 1024)
        val keys = listOf(1, 3, 16, 500, 1024, 2048)
        val expected = listOf(0, -1, 4, -1, 10, -1)
        for (i in keys.indices) {
            val result = interpolationSearch(arr, keys[i])
            assertEqual(result.index, expected[i], "Non‑uniform array search for ${keys[i]}")
        }
    }

    // Test 6: Array with duplicate values
    run {
        val arr = intArrayOf(5, 5, 5, 5, 5)
        val result = interpolationSearch(arr, 5)
        // Any index from 0 to 4 is acceptable; we verify it's within bounds
        check(result.index in 0..4) { "Duplicate array should return a valid index, got ${result.index}" }
    }

    // Test 7: Verify that comparisons count is non‑negative
    run {
        val arr = IntArray(1000) { it }
        val result = interpolationSearch(arr, 999)
        check(result.comparisons >= 0) { "Comparisons should be non‑negative" }
    }

    // All tests passed
    println("All interpolation search tests passed.")
}
