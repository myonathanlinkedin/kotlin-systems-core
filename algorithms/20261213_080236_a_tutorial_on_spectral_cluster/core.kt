package core

import kotlin.math.*
import kotlin.random.Random

// Euclidean distance squared between two vectors
fun euclideanDistSq(a: DoubleArray, b: DoubleArray): Double {
    var sum = 0.0
    for (i in a.indices) {
        val d = a[i] - b[i]
        sum += d * d
    }
    return sum
}

// Compute Gaussian similarity matrix W (n x n)
fun computeSimilarityMatrix(data: List<DoubleArray>, sigma: Double): Array<DoubleArray> {
    val n = data.size
    val w = Array(n) { DoubleArray(n) }
    val twoSigmaSq = 2.0 * sigma * sigma
    for (i in 0 until n) {
        w[i][i] = 0.0
        for (j in i + 1 until n) {
            val distSq = euclideanDistSq(data[i], data[j])
            val sim = exp(-distSq / twoSigmaSq)
            w[i][j] = sim
            w[j][i] = sim
        }
    }
    return w
}

// Degree matrix as a vector (diagonal entries)
fun computeDegreeVector(w: Array<DoubleArray>): DoubleArray {
    val n = w.size
    val d = DoubleArray(n)
    for (i in 0 until n) {
        var sum = 0.0
        for (j in 0 until n) {
            sum += w[i][j]
        }
        d[i] = sum
    }
    return d
}

// Unnormalized Laplacian L = D - W
fun computeLaplacian(w: Array<DoubleArray>, d: DoubleArray): Array<DoubleArray> {
    val n = w.size
    val l = Array(n) { DoubleArray(n) }
    for (i in 0 until n) {
        for (j in 0 until n) {
            l[i][j] = if (i == j) d[i] - w[i][j] else -w[i][j]
        }
    }
    return l
}

// Clone a matrix (deep copy)
fun cloneMatrix(m: Array<DoubleArray>): Array<DoubleArray> {
    val n = m.size
    return Array(n) { i -> m[i].clone() }
}

// Jacobi eigenvalue algorithm for symmetric matrices.
// Returns Pair(eigenvectors matrix V (columns are eigenvectors), eigenvalues array)
fun jacobiEigenDecomposition(aInput: Array<DoubleArray>): Pair<Array<DoubleArray>, DoubleArray> {
    val n = aInput.size
    val a = cloneMatrix(aInput) // work on a copy
    val v = Array(n) { i -> DoubleArray(n) { j -> if (i == j) 1.0 else 0.0 } } // identity
    val eps = 1e-12
    var iter = 0
    val maxIter = 5 * n * n

    while (iter < maxIter) {
        // Find largest off-diagonal absolute element
        var p = 0
        var q = 1
        var max = 0.0
        for (i in 0 until n) {
            for (j in i + 1 until n) {
                val absVal = kotlin.math.abs(a[i][j])
                if (absVal > max) {
                    max = absVal
                    p = i
                    q = j
                }
            }
        }
        if (max < eps) break

        // Compute rotation angle
        val phi = 0.5 * atan2(2.0 * a[p][q], a[q][q] - a[p][p])
        val c = cos(phi)
        val s = sin(phi)

        // Rotate matrix a
        for (i in 0 until n) {
            if (i != p && i != q) {
                val aip = a[i][p]
                val aiq = a[i][q]
                a[i][p] = c * aip - s * aiq
                a[p][i] = a[i][p]
                a[i][q] = s * aip + c * aiq
                a[q][i] = a[i][q]
            }
        }
        val app = a[p][p]
        val aqq = a[q][q]
        val apq = a[p][q]
        a[p][p] = c * c * app - 2.0 * s * c * apq + s * s * aqq
        a[q][q] = s * s * app + 2.0 * s * c * apq + c * c * aqq
        a[p][q] = 0.0
        a[q][p] = 0.0

        // Rotate eigenvector matrix v
        for (i in 0 until n) {
            val vip = v[i][p]
            val viq = v[i][q]
            v[i][p] = c * vip - s * viq
            v[i][q] = s * vip + c * viq
        }
        iter++
    }

    val eigenValues = DoubleArray(n) { i -> a[i][i] }
    return Pair(v, eigenValues)
}

// Simple k-means clustering on a list of vectors.
// Returns a list of cluster indices (0 .. k-1) for each data point.
fun kMeans(data: List<DoubleArray>, k: Int, maxIter: Int = 100): List<Int> {
    require(k >= 1) { "k must be at least 1" }
    require(data.isNotEmpty()) { "data must not be empty" }
    val dim = data[0].size
    val n = data.size
    // Initialize centroids by randomly picking k distinct points
    val indices = (0 until n).shuffled(Random(0)).take(k)
    val centroids = indices.map { data[it].clone() }.toMutableList()

    var assignments = IntArray(n) { -1 }

    repeat(maxIter) {
        var changed = false
        // Assignment step
        for (i in 0 until n) {
            var bestIdx = 0
            var bestDist = euclideanDistSq(data[i], centroids[0])
            for (c in 1 until k) {
                val dist = euclideanDistSq(data[i], centroids[c])
                if (dist < bestDist) {
                    bestDist = dist
                    bestIdx = c
                }
            }
            if (assignments[i] != bestIdx) {
                changed = true
                assignments[i] = bestIdx
            }
        }
        if (!changed) return@repeat

        // Update step
        val sums = Array(k) { DoubleArray(dim) }
        val counts = IntArray(k)
        for (i in 0 until n) {
            val cluster = assignments[i]
            counts[cluster]++
            val point = data[i]
            for (d in 0 until dim) {
                sums[cluster][d] += point[d]
            }
        }
        for (c in 0 until k) {
            if (counts[c] == 0) continue // empty cluster stays unchanged
            for (d in 0 until dim) {
                centroids[c][d] = sums[c][d] / counts[c]
            }
        }
    }
    return assignments.toList()
}

// Spectral clustering entry point.
// Returns a list of cluster labels (0 .. k-1) for each input point.
fun spectralClustering(data: List<DoubleArray>, k: Int, sigma: Double = 1.0): List<Int> {
    require(k >= 1) { "k must be at least 1" }
    require(data.isNotEmpty()) { "data must not be empty" }
    val n = data.size
    if (k == 1) return List(n) { 0 }

    // 1. Similarity matrix
    val w = computeSimilarityMatrix(data, sigma)

    // 2. Degree vector
    val d = computeDegreeVector(w)

    // 3. Laplacian
    val l = computeLaplacian(w, d)

    // 4. Eigen decomposition
    val (eigVecs, eigVals) = jacobiEigenDecomposition(l)

    // 5. Sort eigenvalues ascending, keep first k eigenvectors
    val idxSorted = eigVals.indices.sortedBy { eigVals[it] }
    val selectedIndices = idxSorted.take(k)

    // Build matrix U (n x k) where row i contains the i-th components of selected eigenvectors
    val uRows = List(n) { i ->
        DoubleArray(k) { colIdx -> eigVecs[i][selectedIndices[colIdx]] }
    }

    // 6. Row normalization (optional but common)
    val normalizedRows = uRows.map { row ->
        val norm = sqrt(row.map { it * it }.sum())
        if (norm < 1e-12) row else row.map { it / norm }.toDoubleArray()
    }

    // 7. k-means on rows of U
    return kMeans(normalizedRows, k)
}