package rphtp

import kotlin.random.Random
import kotlin.math.*

fun matrixVectorMultiply(matrix: Matrix, vector: DoubleArray): DoubleArray {
    val result = DoubleArray(matrix.rows)
    for (i in 0 until matrix.rows) {
        var sum = 0.0
        val row = matrix.data[i]
        for (j in 0 until matrix.cols) {
            sum += row[j] * vector[j]
        }
        result[i] = sum
    }
    return result
}

fun transpose(matrix: Matrix): Matrix {
    val transposedData = Array(matrix.cols) { DoubleArray(matrix.rows) }
    for (i in 0 until matrix.rows) {
        for (j in 0 until matrix.cols) {
            transposedData[j][i] = matrix.data[i][j]
        }
    }
    return Matrix(matrix.cols, matrix.rows, transposedData)
}

fun dot(a: DoubleArray, b: DoubleArray): Double {
    var sum = 0.0
    for (i in a.indices) {
        sum += a[i] * b[i]
    }
    return sum
}

fun norm2(v: DoubleArray): Double = sqrt(dot(v, v))

fun topKIndices(values: DoubleArray, k: Int): IntArray {
    val indices = (0 until values.size).toMutableList()
    indices.sortWith(compareByDescending { values[it] })
    val selected = indices.subList(0, min(k, indices.size))
    return selected.toIntArray()
}

fun unionIndices(a: IntArray, b: IntArray): IntArray {
    val set = mutableSetOf<Int>()
    for (i in a) set.add(i)
    for (j in b) set.add(j)
    return set.toIntArray()
}

fun solveLinearSystem(A: Array<DoubleArray>, b: DoubleArray): DoubleArray {
    val n = A.size
    val m = A[0].size
    val augmented = Array(n) { DoubleArray(m + 1) }
    for (i in 0 until n) {
        for (j in 0 until m) {
            augmented[i][j] = A[i][j]
        }
        augmented[i][m] = b[i]
    }
    // Gaussian elimination with partial pivoting
    for (i in 0 until n) {
        // Pivot
        var maxRow = i
        var maxVal = abs(augmented[i][i])
        for (k in i + 1 until n) {
            val valK = abs(augmented[k][i])
            if (valK > maxVal) {
                maxVal = valK
                maxRow = k
            }
        }
        if (maxVal == 0.0) continue
        if (maxRow != i) {
            val temp = augmented[i]
            augmented[i] = augmented[maxRow]
            augmented[maxRow] = temp
        }
        // Eliminate
        for (k in i + 1 until n) {
            val factor = augmented[k][i] / augmented[i][i]
            for (j in i until m + 1) {
                augmented[k][j] -= factor * augmented[i][j]
            }
        }
    }
    // Back substitution
    var x = DoubleArray(m)
    for (i in n - 1 downTo 0) {
        var sum = augmented[i][m]
        for (j in i + 1 until m) {
            sum -= augmented[i][j] * x[j]
        }
        x[i] = if (augmented[i][i] == 0.0) 0.0 else sum / augmented[i][i]
    }
    return x
}

fun hardThreshold(x: DoubleArray, k: Int): DoubleArray {
    val indices = topKIndices(x.map { abs(it) }.toDoubleArray(), k)
    val result = DoubleArray(x.size)
    for (i in indices) {
        result[i] = x[i]
    }
    return result
}

fun preconditionMatrix(matrix: Matrix): Pair<Matrix, DoubleArray> {
    val colNorms = DoubleArray(matrix.cols)
    for (j in 0 until matrix.cols) {
        var sum = 0.0
        for (i in 0 until matrix.rows) {
            sum += matrix.data[i][j] * matrix.data[i][j]
        }
        colNorms[j] = sqrt(sum)
    }
    val scaling = DoubleArray(matrix.cols)
    for (j in 0 until matrix.cols) {
        scaling[j] = if (colNorms[j] == 0.0) 1.0 else 1.0 / colNorms[j]
    }
    val precondData = Array(matrix.rows) { DoubleArray(matrix.cols) }
    for (i in 0 until matrix.rows) {
        for (j in 0 until matrix.cols) {
            precondData[i][j] = matrix.data[i][j] * scaling[j]
        }
    }
    val precondMatrix = Matrix(matrix.rows, matrix.cols, precondData)
    return Pair(precondMatrix, scaling)
}

fun rphtp(
    matrix: Matrix,
    y: DoubleArray,
    sparsity: Int,
    maxIter: Int,
    tolerance: Double
): DoubleArray {
    val n = matrix.cols
    if (n == 0 || y.isEmpty()) return DoubleArray(n)
    val k = min(sparsity, n)
    if (k == 0) return DoubleArray(n)
    val (precondMatrix, scaling) = preconditionMatrix(matrix)
    val yPrecond = y
    var x = DoubleArray(n)
    var support = IntArray(0)
    val rand = Random(42)
    for (iter in 0 until maxIter) {
        val Ax = matrixVectorMultiply(precondMatrix, x)
        val residual = DoubleArray(yPrecond.size)
        for (i in yPrecond.indices) {
            residual[i] = yPrecond[i] - Ax[i]
        }
        val At = transpose(precondMatrix)
        val gradient = matrixVectorMultiply(At, residual)
        // Randomization: add small noise
        val epsilon = 1e-6
        for (i in gradient.indices) {
            gradient[i] += epsilon * rand.nextDouble()
        }
        val newIndices = topKIndices(gradient, k)
        support = unionIndices(support, newIndices)
        // Build submatrix A_S
        val A_S_data = Array(precondMatrix.rows) { DoubleArray(support.size) }
        for (i in 0 until precondMatrix.rows) {
            for (j in support.indices) {
                A_S_data[i][j] = precondMatrix.data[i][support[j]]
            }
        }
        val A_S = Matrix(precondMatrix.rows, support.size, A_S_data)
        // Solve least squares: (A_S^T A_S) z = A_S^T y
        val AtA = Array(support.size) { DoubleArray(support.size) }
        for (i in 0 until support.size) {
            for (j in 0 until support.size) {
                var sum = 0.0
                for (l in 0 until precondMatrix.rows) {
                    sum += A_S.data[l][i] * A_S.data[l][j]
                }
                AtA[i][j] = sum
            }
        }
        val AtY = DoubleArray(support.size)
        for (i in 0 until support.size) {
            var sum = 0.0
            for (l in 0 until precondMatrix.rows) {
                sum += A_S.data[l][i] * yPrecond[l]
            }
            AtY[i] = sum
        }
        var z = solveLinearSystem(AtA, AtY)
        var xNew = DoubleArray(n)
        for (i in support.indices) {
            xNew[support[i]] = z[i]
        }
        // Hard threshold to keep only k largest entries
        xNew = hardThreshold(xNew, k)
        // Check convergence
        val diff = DoubleArray(n)
        for (i in 0 until n) {
            diff[i] = xNew[i] - x[i]
        }
        if (norm2(diff) < tolerance) {
            x = xNew
            break
        }
        x = xNew
    }
    // Undo preconditioning
    val xFinal = DoubleArray(n)
    for (i in 0 until n) {
        xFinal[i] = x[i] * scaling[i]
    }
    return xFinal
}