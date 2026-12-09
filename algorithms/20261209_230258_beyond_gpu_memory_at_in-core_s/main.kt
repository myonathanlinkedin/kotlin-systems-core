import kotlin.random.Random
import kotlin.math.*

fun main() {
    // Deterministic random generator
    val rng = Random(42)

    // Helper to generate a random initial condition with Dirichlet zero boundaries
    fun randomInitial(length: Int): DoubleArray {
        val arr = DoubleArray(length)
        // Set boundaries to zero
        arr[0] = 0.0
        arr[length - 1] = 0.0
        // Fill interior with random values in [0, 1)
        for (i in 1 until length - 1) {
            arr[i] = rng.nextDouble()
        }
        return arr
    }

    // Test configurations covering edge cases
    val testConfigs = listOf(
        // Small domain, block size = 1
        PDEConfig(length = 5, timeSteps = 10, alpha = 0.01, dx = 0.1, dt = 0.005, blockSize = 1),
        // Length not divisible by blockSize
        PDEConfig(length = 23, timeSteps = 15, alpha = 0.02, dx = 0.05, dt = 0.001, blockSize = 4),
        // Block size equals length (should behave like in‑core)
        PDEConfig(length = 30, timeSteps = 20, alpha = 0.015, dx = 0.2, dt = 0.01, blockSize = 30),
        // Larger domain, moderate block size
        PDEConfig(length = 100, timeSteps = 50, alpha = 0.01, dx = 0.01, dt = 0.0005, blockSize = 16)
    )

    for (cfg in testConfigs) {
        val init = randomInitial(cfg.length)

        val resultInCore = solveInCore(cfg, init)
        val resultStreaming = solveStreaming(cfg, init)

        // Verify that both results are numerically close
        val ok = arraysApproxEqual(resultInCore, resultStreaming, eps = 1e-8)
        check(ok) {
            "Streaming solver deviates from in‑core reference for config: $cfg"
        }

        // Additional sanity checks
        // Boundary values must remain unchanged (Dirichlet condition)
        check(resultStreaming[0] == init[0]) { "Left boundary altered." }
        check(resultStreaming[cfg.length - 1] == init[cfg.length - 1]) { "Right boundary altered." }
    }

    // Demonstration output (optional, not part of verification)
    val demoConfig = PDEConfig(length = 10, timeSteps = 5, alpha = 0.01, dx = 0.1, dt = 0.005, blockSize = 3)
    val demoInit = randomInitial(demoConfig.length)
    val demoResult = solveStreaming(demoConfig, demoInit)

    println("Demo initial: ${demoInit.joinToString(prefix = "[", postfix = "]") { "%.4f".format(it) }}")
    println("Demo final  : ${demoResult.joinToString(prefix = "[", postfix = "]") { "%.4f".format(it) }}")
}
