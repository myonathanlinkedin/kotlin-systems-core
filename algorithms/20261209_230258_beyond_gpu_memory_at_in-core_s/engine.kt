import kotlin.math.*

/**
 * Perform one explicit finite-difference step of the 1D heat equation.
 * Boundary points are assumed to be fixed (Dirichlet) and are not updated.
 *
 * current: current temperature values (size = n)
 * next:    array to store the next temperature values (size = n)
 * alpha:   diffusion coefficient
 * dx:      spatial step size
 * dt:      temporal step size
 */
fun explicitHeatStep(current: DoubleArray, next: DoubleArray, alpha: Double, dx: Double, dt: Double) {
    val n = current.size
    val coeff = alpha * dt / (dx * dx)
    // Update interior points only
    for (i in 1 until n - 1) {
        next[i] = current[i] + coeff * (current[i - 1] - 2.0 * current[i] + current[i + 1])
    }
    // Preserve Dirichlet boundaries (could be zero or any fixed value)
    next[0] = current[0]
    next[n - 1] = current[n - 1]
}

/**
 * In‑core solver: computes the solution using the full grid in memory.
 * Returns the final temperature distribution after `config.timeSteps` steps.
 */
fun solveInCore(config: PDEConfig, initial: DoubleArray): DoubleArray {
    require(initial.size == config.length) { "Initial array length must match config.length." }
    var cur = initial.copyOf()
    var nxt = DoubleArray(config.length)
    repeat(config.timeSteps) {
        explicitHeatStep(cur, nxt, config.alpha, config.dx, config.dt)
        // swap references
        val tmp = cur
        cur = nxt
        nxt = tmp
    }
    return cur
}

/**
 * Streaming solver: simulates limited in‑core memory by processing the domain
 * in blocks of size `config.blockSize`. The full state resides in a FlashGrid.
 *
 * Returns the final temperature distribution after `config.timeSteps` steps.
 */
fun solveStreaming(config: PDEConfig, initial: DoubleArray): DoubleArray {
    require(initial.size == config.length) { "Initial array length must match config.length." }
    require(config.blockSize >= 1) { "Block size must be at least 1." }

    // Persistent storage (simulated flash)
    val flash = FlashGrid(initial.copyOf())

    // Two auxiliary buffers for double buffering within a block (including ghost cells)
    // Buffer size = blockSize + 2 (one ghost cell on each side)
    val bufSize = config.blockSize + 2
    var bufferCur = DoubleArray(bufSize)
    var bufferNxt = DoubleArray(bufSize)

    // Helper to compute the global index of the first interior point of a block
    fun blockStart(blockIdx: Int): Int = blockIdx * config.blockSize

    val numBlocks = (config.length + config.blockSize - 1) / config.blockSize

    repeat(config.timeSteps) {
        // Process each block sequentially
        for (b in 0 until numBlocks) {
            val globalStart = blockStart(b)
            val blockLen = min(config.blockSize, config.length - globalStart)

            // Load block plus ghost cells from flash
            // Left ghost: if at domain start, duplicate boundary value
            val leftIdx = if (globalStart == 0) 0 else globalStart - 1
            // Right ghost: if at domain end, duplicate boundary value
            val rightIdx = if (globalStart + blockLen >= config.length) config.length - 1 else globalStart + blockLen

            // Fill bufferCur[0] with left ghost, bufferCur[1..blockLen] with block, bufferCur[blockLen+1] with right ghost
            bufferCur[0] = flash.data[leftIdx]
            flash.readSlice(globalStart, globalStart + blockLen).copyInto(bufferCur, destinationOffset = 1)
            bufferCur[blockLen + 1] = flash.data[rightIdx]

            // Perform explicit step on the interior of the buffer (indices 1..blockLen)
            explicitHeatStep(bufferCur, bufferNxt, config.alpha, config.dx, config.dt)

            // Write back the interior results to flash (excluding ghost cells)
            val resultSlice = bufferNxt.copyOfRange(1, blockLen + 1)
            flash.writeSlice(globalStart, resultSlice)
        }
    }
    // After all steps, flash holds the final state
    return flash.data.copyOf()
}

/**
 * Utility to compare two DoubleArrays element‑wise within a tolerance.
 */
fun arraysApproxEqual(a: DoubleArray, b: DoubleArray, eps: Double = 1e-9): Boolean {
    if (a.size != b.size) return false
    for (i in a.indices) {
        if (kotlin.math.abs(a[i] - b[i]) > eps) return false
    }
    return true
}
