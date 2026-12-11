import kotlin.math.abs
import kotlin.math.sqrt
import kotlin.random.Random

fun testSmallSystem() {
    // 3x3 SPD matrix:
    // [4 1 0]
    // [1 3 1]
    // [0 1 2]
    val rowPtr = intArrayOf(0, 2, 5, 7)
    val colIdx = intArrayOf(0, 1, 0, 1, 2, 1, 2)
    val values = doubleArrayOf(4.0, 1.0, 1.0, 3.0, 1.0, 1.0, 2.0)
    val A = SparseMatrixCSR(3, 3, rowPtr, colIdx, values)
    val b = doubleArrayOf(1.0, 2.0, 3.0)
    val x = conjugateGradient(A, b, tolerance = 1e-10, maxIter = 100)

    // Expected solution computed analytically
    val expected = doubleArrayOf(0.0909090909, 0.6363636364, 1.1818181818)
    for (i in x.indices) {
        check(abs(x[i] - expected[i]) < 1e-6) { "Small system test failed at index $i" }
    }
}

fun testRandomSPD() {
    val size = 100
    val density = 0.05
    val A = generateRandomSPD(size, density, Random(1234))
    val trueX = DoubleArray(size) { Random(5678).nextDouble() }
    val b = A.multiply(trueX)

    val computedX = conjugateGradient(A, b, tolerance = 1e-8, maxIter = 500)

    // Compute residual norm ||b - A*x||
    val residual = A.multiply(computedX)
    var norm = 0.0
    for (i in 0 until size) {
        val diff = residual[i] - b[i]
        norm += diff * diff
    }
    norm = sqrt(norm)
    check(norm < 1e-6) { "Random SPD test residual too large: $norm" }
}

fun testZeroVector() {
    val size = 5
    val rowPtr = intArrayOf(0, 0, 0, 0, 0, 0) // zero matrix
    val colIdx = intArrayOf()
    val values = doubleArrayOf()
    val A = SparseMatrixCSR(size, size, rowPtr, colIdx, values)
    val b = DoubleArray(size) { 0.0 }
    val x = conjugateGradient(A, b, tolerance = 1e-12, maxIter = 10)
    for (value in x) {
        check(abs(value) < 1e-12) { "Zero matrix test failed" }
    }
}

fun main() {
    testSmallSystem()
    testRandomSPD()
    testZeroVector()
    // Gracefully shutdown executor
    executor.shutdown()
    println("All tests passed")
}
