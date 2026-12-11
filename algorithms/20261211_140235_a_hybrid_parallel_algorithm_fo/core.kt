import java.util.concurrent.Callable
import java.util.concurrent.Executors
import java.util.concurrent.Future
import kotlin.math.abs
import kotlin.math.sqrt
import kotlin.random.Random

// Fixed-size thread pool for deterministic parallelism
val executor = Executors.newFixedThreadPool(4)

// Sparse matrix in Compressed Sparse Row (CSR) format
data class SparseMatrixCSR(
    val rows: Int,
    val cols: Int,
    val rowPtr: IntArray,   // size rows+1
    val colIdx: IntArray,   // size nnz
    val values: DoubleArray // size nnz
) {
    init {
        check(rowPtr.size == rows + 1) { "rowPtr length must be rows+1" }
        check(colIdx.size == values.size) { "colIdx and values must have same length" }
        check(rowPtr[rows] == colIdx.size) { "rowPtr last element must equal nnz" }
    }

    // Multiply matrix by dense vector: result = this * x
    fun multiply(x: DoubleArray): DoubleArray {
        check(x.size == cols) { "Dimension mismatch in multiply" }
        var result = DoubleArray(rows) { 0.0 }
        for (i in 0 until rows) {
            var sum = 0.0
            var start = rowPtr[i]
            val end = rowPtr[i + 1]
            for (idx in start until end) {
                sum += values[idx] * x[colIdx[idx]]
            }
            result[i] = sum
        }
        return result
    }
}

// Parallel dot product of two vectors
fun parallelDot(a: DoubleArray, b: DoubleArray): Double {
    check(a.size == b.size) { "Vectors must be same length for dot product" }
    val n = a.size
    val numThreads = 4
    val chunk = (n + numThreads - 1) / numThreads
    val tasks = mutableListOf<Callable<Double>>()
    var start = 0
    while (start < n) {
        val end = minOf(start + chunk, n)
        tasks.add(Callable {
            var partial = 0.0
            for (i in start until end) {
                partial += a[i] * b[i]
            }
            partial
        })
        start = end
    }
    val futures: List<Future<Double>> = executor.invokeAll(tasks)
    var total = 0.0
    for (f in futures) {
        total += f.get()
    }
    return total
}

// Parallel axpy: result = a * x + y
fun parallelAxpy(alpha: Double, x: DoubleArray, y: DoubleArray, result: DoubleArray) {
    check(x.size == y.size && y.size == result.size) { "All vectors must have same length for axpy" }
    val n = x.size
    val numThreads = 4
    val chunk = (n + numThreads - 1) / numThreads
    val tasks = mutableListOf<Runnable>()
    var start = 0
    while (start < n) {
        val end = minOf(start + chunk, n)
        tasks.add(Runnable {
            for (i in start until end) {
                result[i] = alpha * x[i] + y[i]
            }
        })
        start = end
    }
    val futures = tasks.map { executor.submit(it) }
    for (f in futures) {
        f.get()
    }
}

// Parallel vector copy: dest = src
fun parallelCopy(src: DoubleArray, dest: DoubleArray) {
    check(src.size == dest.size) { "Vectors must be same length for copy" }
    val n = src.size
    val numThreads = 4
    val chunk = (n + numThreads - 1) / numThreads
    val tasks = mutableListOf<Runnable>()
    var start = 0
    while (start < n) {
        val end = minOf(start + chunk, n)
        tasks.add(Runnable {
            for (i in start until end) {
                dest[i] = src[i]
            }
        })
        start = end
    }
    val futures = tasks.map { executor.submit(it) }
    for (f in futures) {
        f.get()
    }
}

// Conjugate Gradient solver for SPD sparse matrix
fun conjugateGradient(
    A: SparseMatrixCSR,
    b: DoubleArray,
    tolerance: Double = 1e-8,
    maxIter: Int = 1000
): DoubleArray {
    check(A.rows == A.cols) { "Matrix must be square" }
    check(b.size == A.rows) { "Right-hand side dimension mismatch" }
    val n = b.size
    var x = DoubleArray(n) { 0.0 }          // initial guess zero
    var r = DoubleArray(n)                // residual
    var Ap = DoubleArray(n)
    var p = DoubleArray(n)

    // r = b - A * x   (x is zero)
    parallelCopy(b, r)

    // p = r
    parallelCopy(r, p)

    var rsOld = parallelDot(r, r)
    if (sqrt(rsOld) < tolerance) {
        return x
    }

    for (iter in 0 until maxIter) {
        // Ap = A * p
        val ApTemp = A.multiply(p)
        parallelCopy(ApTemp, Ap)

        val pAp = parallelDot(p, Ap)
        check(pAp != 0.0) { "Breakdown: p^T A p is zero" }
        val alpha = rsOld / pAp

        // x = x + alpha * p
        parallelAxpy(alpha, p, x, x)

        // r = r - alpha * Ap
        parallelAxpy(-alpha, Ap, r, r)

        val rsNew = parallelDot(r, r)
        if (sqrt(rsNew) < tolerance) {
            break
        }

        val beta = rsNew / rsOld

        // p = r + beta * p
        for (i in 0 until n) {
            p[i] = r[i] + beta * p[i]
        }

        rsOld = rsNew
    }
    return x
}

// Utility to generate a random symmetric positive-definite sparse matrix
fun generateRandomSPD(size: Int, density: Double, rng: Random = Random(42)): SparseMatrixCSR {
    require(density in 0.0..1.0) { "Density must be between 0 and 1" }
    val maxNnz = (size * size * density).toInt()
    val rowsList = mutableListOf<Int>()
    val colsList = mutableListOf<Int>()
    val valuesList = mutableListOf<Double>()

    // Build lower triangular part
    for (i in 0 until size) {
        for (j in 0..i) {
            if (rng.nextDouble() < density || i == j) {
                val value = rng.nextDouble() + if (i == j) size.toDouble() else 0.0 // diagonal dominance
                rowsList.add(i)
                colsList.add(j)
                valuesList.add(value)
                if (i != j) {
                    // symmetric entry
                    rowsList.add(j)
                    colsList.add(i)
                    valuesList.add(value)
                }
            }
        }
    }

    // Convert to CSR
    val nnz = valuesList.size
    val rowPtr = IntArray(size + 1)
    val colIdx = IntArray(nnz)
    val values = DoubleArray(nnz)

    // Temporary list per row
    val perRow = Array(size) { mutableListOf<Pair<Int, Double>>() }
    for (k in 0 until nnz) {
        var r = rowsList[k]
        perRow[r].add(Pair(colsList[k], valuesList[k]))
    }
    var pos = 0
    for (i in 0 until size) {
        rowPtr[i] = pos
        val sorted = perRow[i].sortedBy { it.first }
        for ((c, v) in sorted) {
            colIdx[pos] = c
            values[pos] = v
            pos++
        }
    }
    rowPtr[size] = pos
    return SparseMatrixCSR(size, size, rowPtr, colIdx, values)
}
