import kotlin.system.measureTimeMillis

fun testSimpleGraph() {
    // Graph:
    // 0 -> 1 (4), 0 -> 2 (1)
    // 2 -> 1 (2), 1 -> 3 (1)
    // 2 -> 3 (5)
    val edges = listOf(
        Edge(0, 1, 4L),
        Edge(0, 2, 1L),
        Edge(2, 1, 2L),
        Edge(1, 3, 1L),
        Edge(2, 3, 5L)
    )
    val g = Graph(4, edges)

    val dDijkstra = dijkstra(g, 0)
    val (dBellman, hasNeg) = bellmanFord(g, 0)
    assert(!hasNeg) { "Unexpected negative cycle." }

    val expected = longArrayOf(0L, 3L, 1L, 4L)
    assert(distancesEqual(dDijkstra, expected)) { "Dijkstra failed on simple graph." }
    assert(distancesEqual(dBellman, expected)) { "Bellman‑Ford failed on simple graph." }
}

fun testNegativeWeightNoCycle() {
    // Graph with a negative edge but no negative cycle
    // 0 -> 1 (5), 0 -> 2 (2)
    // 2 -> 1 (-3), 1 -> 3 (1)
    val edges = listOf(
        Edge(0, 1, 5L),
        Edge(0, 2, 2L),
        Edge(2, 1, -3L),
        Edge(1, 3, 1L)
    )
    val g = Graph(4, edges)

    val (distBellman, hasNeg) = bellmanFord(g, 0)
    assert(!hasNeg) { "Graph should not contain a negative cycle." }

    val distDijkstra = dijkstra(g, 0)
    // Dijkstra is not reliable with negative edges; we only check Bellman‑Ford correctness.
    val expected = longArrayOf(0L, -1L, 2L, 0L)
    assert(distancesEqual(distBellman, expected)) { "Bellman‑Ford incorrect on negative‑weight graph." }

    // Ensure Dijkstra does not produce the same (it may give larger distances)
    assert(!distancesEqual(distDijkstra, expected)) { "Dijkstra should not match on negative‑weight graph." }
}

fun testFloydWarshallConsistency() {
    // Generate a dense random graph without negative edges
    var n = 6
    val g = generateRandomGraph(
        vertexCount = n,
        edgeProbability = 0.7,
        weightRange = 1L..10L,
        allowNegative = false
    )

    val fw = floydWarshall(g)

    // Compare each source's distances with Dijkstra
    for (src in 0 until n) {
        val d = dijkstra(g, src)
        for (dst in 0 until n) {
            val expected = d[dst]
            val actual = fw[src][dst]
            assert(expected == actual) {
                "Mismatch at src=$src dst=$dst: Dijkstra=$expected FloydWarshall=$actual"
            }
        }
    }
}

fun testSingleVertex() {
    val g = Graph(1, emptyList())
    val d = dijkstra(g, 0)
    assert(d.size == 1 && d[0] == 0L) { "Single vertex Dijkstra failed." }

    val (distBF, hasNeg) = bellmanFord(g, 0)
    assert(!hasNeg && distBF[0] == 0L) { "Single vertex Bellman‑Ford failed." }

    val fw = floydWarshall(g)
    assert(fw.size == 1 && fw[0][0] == 0L) { "Single vertex Floyd‑Warshall failed." }
}

fun testDisconnectedGraph() {
    // Two components: 0‑1 and 2‑3
    val edges = listOf(
        Edge(0, 1, 3L),
        Edge(2, 3, 4L)
    )
    val g = Graph(4, edges)

    val d0 = dijkstra(g, 0)
    assert(d0[2] == Long.MAX_VALUE && d0[3] == Long.MAX_VALUE) { "Unreachable vertices should have INF." }

    val (distBF, hasNeg) = bellmanFord(g, 2)
    assert(!hasNeg && distBF[0] == Long.MAX_VALUE) { "Bellman‑Ford unreachable handling failed." }

    val fw = floydWarshall(g)
    assert(fw[0][2] == Long.MAX_VALUE && fw[2][0] == Long.MAX_VALUE) { "Floyd‑Warshall unreachable handling failed." }
}

fun benchmarkAlgorithms() {
    var n = 500
    val dense = generateRandomGraph(n, 0.9, 1L..100L, allowNegative = false)
    val sparse = generateRandomGraph(n, 0.02, 1L..100L, allowNegative = false)

    val timeDenseDijkstra = measureTimeMillis { dijkstra(dense, 0) }
    val timeDenseFW = measureTimeMillis { floydWarshall(dense) }

    val timeSparseDijkstra = measureTimeMillis { dijkstra(sparse, 0) }
    val timeSparseFW = measureTimeMillis { floydWarshall(sparse) }

    println("Benchmark (n=$n):")
    println("Dense graph – Dijkstra: ${timeDenseDijkstra}ms, Floyd‑Warshall: ${timeDenseFW}ms")
    println("Sparse graph – Dijkstra: ${timeSparseDijkstra}ms, Floyd‑Warshall: ${timeSparseFW}ms")
}

fun main() {
    testSimpleGraph()
    testNegativeWeightNoCycle()
    testFloydWarshallConsistency()
    testSingleVertex()
    testDisconnectedGraph()
    benchmarkAlgorithms()
    println("All tests passed.")
}
