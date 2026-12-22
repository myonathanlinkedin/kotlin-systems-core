package rphtp

import kotlin.random.Random

import kotlin.math.*

fun main() {
    // Helper to generate random matrix
    fun randomMatrix(rows: Int, cols: Int, seed: Long = 123L): Matrix {
        val rand = Random(seed)
        val data = Array(rows) { DoubleArray(cols) }
        for (i in 0 until rows) {
            for (j in 0 until cols) {
                data[i][j] = rand.nextDouble() * 2 - 1
            }
        }
        return Matrix(rows, cols, data)
    }

    // Helper to generate sparse vector
    fun randomSparseVector(size: Int, sparsity: Int, seed: Long = 456L): DoubleArray {
        val rand = Random(seed)
        val vec = DoubleArray(size)
        val indices = (0 until size).toMutableList()
        indices.shuffle(rand)
        for (i in 0 until sparsity) {
            vec[indices[i]] = rand.nextDouble() * 10 - 5
        }
        return vec
    }

    // Test 1: Basic functionality
    val A = randomMatrix(50, 30)
    val xTrue = randomSparseVector(30, 5)
    val y = matrixVectorMultiply(A, xTrue)
    val xEst = rphtp(A, y, sparsity = 5, maxIter = 20, tolerance = 1e-6)
    val residual = matrixVectorMultiply(A, xEst)
    val resNorm = norm2(residual.mapIndexed { i, v -> v - y[i] }.toDoubleArray())
    check(resNorm < 1e-3) { "Residual too high: $resNorm" }
    val supportSize = xEst.count { it != 0.0 }
    check(supportSize <= 5) { "Support size exceeds sparsity: $supportSize" }

    // Test 2: Zero matrix
    val zeroA = Matrix(10, 10, Array(10) { DoubleArray(10) })
    val zeroY = DoubleArray(10)
    val zeroX = rphtp(zeroA, zeroY, sparsity = 3, maxIter = 10, tolerance = 1e-6)
    check(zeroX.all { it == 0.0 }) { "Zero matrix test failed" }

    // Test 3: k > n
    val smallA = randomMatrix(5, 3)
    val smallY = matrixVectorMultiply(smallA, randomSparseVector(3, 2))
    val est = rphtp(smallA, smallY, sparsity = 10, maxIter = 10, tolerance = 1e-6)
    check(est.size == 3) { "Output size mismatch" }

    // Test 4: k = 0
    val anyA = randomMatrix(4, 4)
    val anyY = DoubleArray(4) { 1.0 }
    val zeroK = rphtp(anyA, anyY, sparsity = 0, maxIter = 5, tolerance = 1e-6)
    check(zeroK.all { it == 0.0 }) { "Zero sparsity test failed" }

    // Demo output
    println("All tests passed.")
    println("Estimated vector (first 10 entries): ${xEst.sliceArray(0 until min(10, xEst.size)).joinToString(", ")}")
}