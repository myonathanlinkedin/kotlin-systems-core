package core

import kotlin.math.abs

data class Graph(val adjacency: Array<DoubleArray>) {
    val size: Int = adjacency.size

    init {
        require(adjacency.all { it.size == size }) { "Adjacency matrix must be square." }
    }

    /** Returns the degree matrix as a 2‑D array (diagonal matrix). */
    fun degreeMatrix(): Array<DoubleArray> {
        val d = Array(size) { DoubleArray(size) }
        for (i in 0 until size) {
            var sum = 0.0
            for (j in 0 until size) {
                sum += adjacency[i][j]
            }
            d[i][i] = sum
        }
        return d
    }

    /** Returns the (combinatorial) Laplacian L = D - A. */
    fun laplacianMatrix(): Array<DoubleArray> {
        val d = degreeMatrix()
        val l = Array(size) { DoubleArray(size) }
        for (i in 0 until size) {
            for (j in 0 until size) {
                l[i][j] = d[i][j] - adjacency[i][j]
            }
        }
        return l
    }
}

/** Multiply two square matrices (size n). */
fun multiplyMatrices(a: Array<DoubleArray>, b: Array<DoubleArray>): Array<DoubleArray> {
    val n = a.size
    require(b.size == n) { "Matrix size mismatch." }
    val result = Array(n) { DoubleArray(n) }
    for (i in 0 until n) {
        for (k in 0 until n) {
            val aik = a[i][k]
            if (aik == 0.0) continue
            for (j in 0 until n) {
                result[i][j] += aik * b[k][j]
            }
        }
    }
    return result
}

/** Multiply matrix (size n×n) with vector (size n). */
fun multiplyMatrixVector(m: Array<DoubleArray>, v: DoubleArray): DoubleArray {
    val n = m.size
    require(v.size == n) { "Vector size mismatch." }
    val result = DoubleArray(n)
    for (i in 0 until n) {
        var sum = 0.0
        for (j in 0 until n) {
            sum += m[i][j] * v[j]
        }
        result[i] = sum
    }
    return result
}

/**
 * Apply a polynomial filter h(L) = Σ_k coeffs[k] * L^k to a graph signal.
 * The implementation uses the recurrence:
 *   x_0 = signal
 *   x_k = L * x_{k-1}
 *   y   = Σ_k coeffs[k] * x_k
 */
fun applyPolynomialFilter(laplacian: Array<DoubleArray>, signal: DoubleArray, coeffs: DoubleArray): DoubleArray {
    val n = laplacian.size
    require(signal.size == n) { "Signal size must match graph size." }
    if (coeffs.isEmpty()) return DoubleArray(n) { 0.0 }

    var current = signal.copyOf()
    val result = DoubleArray(n) { 0.0 }

    for (k in coeffs.indices) {
        val coeff = coeffs[k]
        if (coeff != 0.0) {
            for (i in 0 until n) {
                result[i] += coeff * current[i]
            }
        }
        // Prepare next power L^{k+1} * signal
        if (k != coeffs.lastIndex) {
            current = multiplyMatrixVector(laplacian, current)
        }
    }
    return result
}

/** Helper to compare two DoubleArray with tolerance. Throws AssertionError on mismatch. */
fun assertDoubleArrayEquals(expected: DoubleArray, actual: DoubleArray, epsilon: Double = 1e-9) {
    require(expected.size == actual.size) { "Array size mismatch: ${expected.size} vs ${actual.size}" }
    for (i in expected.indices) {
        val diff = abs(expected[i] - actual[i])
        if (diff > epsilon) {
            throw AssertionError("Arrays differ at index $i: expected ${expected[i]}, actual ${actual[i]}, diff $diff")
        }
    }
}