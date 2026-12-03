import java.util.PriorityQueue
import kotlin.math.sqrt
import kotlin.math.abs

data class Point(val x: Double, val y: Double)

class GeometricGraph(val points: List<Point>, val neighborCount: Int = 5) {
    var adjacency: List<List<Pair<Int, Double>>>

    init {
        adjacency = buildAdjacency()
    }

    fun euclidean(i: Int, j: Int): Double {
        val dx = points[i].x - points[j].x
        val dy = points[i].y - points[j].y
        return sqrt(dx * dx + dy * dy)
    }

    fun approximateDistance(start: Int, goal: Int): Double {
        if (start == goal) return 0.0
        val n = points.size
        val openSet = PriorityQueue<Node>(compareBy { it.f })
        val gScore = DoubleArray(n) { Double.POSITIVE_INFINITY }
        val closed = BooleanArray(n)

        gScore[start] = 0.0
        openSet.add(Node(start, 0.0, euclidean(start, goal)))

        while (openSet.isNotEmpty()) {
            val current = openSet.poll()
            if (current.idx == goal) return gScore[goal]
            if (closed[current.idx]) continue
            closed[current.idx] = true

            for ((neighborIdx, weight) in adjacency[current.idx]) {
                val tentative = gScore[current.idx] + weight
                if (tentative + 1e-12 < gScore[neighborIdx]) {
                    gScore[neighborIdx] = tentative
                    val f = tentative + euclidean(neighborIdx, goal)
                    openSet.add(Node(neighborIdx, tentative, f))
                }
            }
        }
        return Double.POSITIVE_INFINITY
    }

    private fun buildAdjacency(): List<List<Pair<Int, Double>>> {
        val n = points.size
        val tempAdj = MutableList(n) { mutableListOf<Pair<Int, Double>>() }

        for (i in 0 until n) {
            val distances = mutableListOf<Pair<Int, Double>>()
            for (j in 0 until n) {
                if (i == j) continue
                val d = euclidean(i, j)
                distances.add(Pair(j, d))
            }
            distances.sortBy { it.second }
            val limit = if (neighborCount < distances.size) neighborCount else distances.size
            for (k in 0 until limit) {
                val (j, d) = distances[k]
                tempAdj[i].add(Pair(j, d))
                // Ensure undirected edge
                if (!tempAdj[j].any { it.first == i }) {
                    tempAdj[j].add(Pair(i, d))
                }
            }
        }
        // Convert to immutable lists
        return tempAdj.map { it.toList() }
    }

    data class Node(val idx: Int, val g: Double, val f: Double)
}
