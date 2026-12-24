import java.util.PriorityQueue
import kotlin.math.min
import kotlin.random.Random

data class Edge(val from: Int, val to: Int, val weight: Long)

class Graph(val vertexCount: Int, edges: List<Edge>) {
    val adjacency: Array<MutableList<Edge>> = Array(vertexCount) { mutableListOf() }

    init {
        for (e in edges) {
            require(e.from in 0 until vertexCount && e.to in 0 until vertexCount) {
                "Edge vertices must be within graph size."
            }
            adjacency[e.from].add(e)
        }
    }
}

/**
 * Dijkstra's algorithm for graphs with non‑negative edge weights.
 * Returns an array of distances where unreachable vertices have Long.MAX_VALUE.
 */
fun dijkstra(graph: Graph, source: Int): LongArray {
    val n = graph.vertexCount
    val dist = LongArray(n) { Long.MAX_VALUE }
    require(source in 0 until n) { "Source out of range." }
    dist[source] = 0L

    val pq = PriorityQueue<Pair<Long, Int>>(compareBy { it.first })
    pq.add(0L to source)

    while (pq.isNotEmpty()) {
        val (d, v) = pq.poll()
        if (d != dist[v]) continue
        for (e in graph.adjacency[v]) {
            val nd = d + e.weight
            if (nd < dist[e.to]) {
                dist[e.to] = nd
                pq.add(nd to e.to)
            }
        }
    }
    return dist
}

/**
 * Bellman‑Ford algorithm. Returns a pair of (distances, hasNegativeCycle).
 * Distances are Long.MAX_VALUE for unreachable vertices.
 */
fun bellmanFord(graph: Graph, source: Int): Pair<LongArray, Boolean> {
    val n = graph.vertexCount
    val dist = LongArray(n) { Long.MAX_VALUE }
    require(source in 0 until n) { "Source out of range." }
    dist[source] = 0L

    // Relax edges up to n‑1 times
    repeat(n - 1) {
        var updated = false
        for (v in 0 until n) {
            val dv = dist[v]
            if (dv == Long.MAX_VALUE) continue
            for (e in graph.adjacency[v]) {
                val nd = dv + e.weight
                if (nd < dist[e.to]) {
                    dist[e.to] = nd
                    updated = true
                }
            }
        }
        if (!updated) return Pair(dist, false)
    }

    // Check for negative cycles
    for (v in 0 until n) {
        val dv = dist[v]
        if (dv == Long.MAX_VALUE) continue
        for (e in graph.adjacency[v]) {
            if (dv + e.weight < dist[e.to]) {
                return Pair(dist, true)
            }
        }
    }
    return Pair(dist, false)
}

/**
 * Floyd‑Warshall algorithm for all‑pairs shortest paths.
 * Returns a matrix where result[i][j] is the shortest distance from i to j,
 * or Long.MAX_VALUE if j is unreachable from i.
 */
fun floydWarshall(graph: Graph): Array<LongArray> {
    val n = graph.vertexCount
    val dist = Array(n) { LongArray(n) { Long.MAX_VALUE } }

    for (i in 0 until n) {
        dist[i][i] = 0L
        for (e in graph.adjacency[i]) {
            dist[i][e.to] = min(dist[i][e.to], e.weight)
        }
    }

    for (k in 0 until n) {
        for (i in 0 until n) {
            val dik = dist[i][k]
            if (dik == Long.MAX_VALUE) continue
            for (j in 0 until n) {
                val dkj = dist[k][j]
                if (dkj == Long.MAX_VALUE) continue
                val nd = dik + dkj
                if (nd < dist[i][j]) {
                    dist[i][j] = nd
                }
            }
        }
    }
    return dist
}

/**
 * Generates a random directed graph.
 *
 * @param vertexCount Number of vertices.
 * @param edgeProbability Probability (0.0‑1.0) that a directed edge exists between any ordered pair.
 * @param weightRange Inclusive range of edge weights.
 * @param allowNegative If true, negative weights may appear (but no guarantee of absence of negative cycles).
 */
fun generateRandomGraph(
    vertexCount: Int,
    edgeProbability: Double,
    weightRange: LongRange,
    allowNegative: Boolean = false
): Graph {
    require(vertexCount >= 0) { "Vertex count must be non‑negative." }
    require(edgeProbability in 0.0..1.0) { "Edge probability must be between 0 and 1." }
    val edges = mutableListOf<Edge>()
    for (i in 0 until vertexCount) {
        for (j in 0 until vertexCount) {
            if (i == j) continue
            if (Random.nextDouble() <= edgeProbability) {
                var w = Random.nextLong(weightRange.first, weightRange.last + 1)
                if (!allowNegative && w < 0L) w = -w
                edges.add(Edge(i, j, w))
            }
        }
    }
    return Graph(vertexCount, edges)
}

/**
 * Utility to compare two distance arrays for equality, treating Long.MAX_VALUE as a special sentinel.
 */
fun distancesEqual(a: LongArray, b: LongArray): Boolean {
    if (a.size != b.size) return false
    for (i in a.indices) {
        if (a[i] != b[i]) return false
    }
    return true
}

/**
 * Utility to compare two distance matrices for equality.
 */
fun matricesEqual(a: Array<LongArray>, b: Array<LongArray>): Boolean {
    if (a.size != b.size) return false
    for (i in a.indices) {
        if (!distancesEqual(a[i], b[i])) return false
    }
    return true
}
