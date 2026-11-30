import kotlin.math.*

fun testFibonacciHeapBasic() {
    val heap = FibonacciHeap()
    val nodes = listOf(
        FibHeapNode(1, 10L),
        FibHeapNode(2, 5L),
        FibHeapNode(3, 15L),
        FibHeapNode(4, 3L)
    )
    for (n in nodes) heap.insert(n)

    val min1 = heap.extractMin()
    check(min1?.vertex == 4 && min1?.key == 3L) { "Expected vertex 4 with key 3" }

    heap.decreaseKey(nodes[0], 2L) // vertex 1 key from 10 to 2
    val min2 = heap.extractMin()
    check(min2?.vertex == 1 && min2?.key == 2L) { "Expected vertex 1 with key 2 after decreaseKey" }

    val min3 = heap.extractMin()
    check(min3?.vertex == 2 && min3?.key == 5L) { "Expected vertex 2 with key 5" }

    val min4 = heap.extractMin()
    check(min4?.vertex == 3 && min4?.key == 15L) { "Expected vertex 3 with key 15" }

    check(heap.isEmpty()) { "Heap should be empty after extracting all elements" }
}

fun testDijkstraSimple() {
    val n = 5
    val adj = List(n) { mutableListOf<Edge>() }
    // graph from CLRS example
    adj[0].add(Edge(1, 10L))
    adj[0].add(Edge(3, 5L))
    adj[1].add(Edge(2, 1L))
    adj[2].add(Edge(3, 2L))
    adj[3].add(Edge(1, 3L))
    adj[3].add(Edge(2, 9L))
    adj[3].add(Edge(4, 2L))
    adj[4].add(Edge(0, 7L))
    adj[4].add(Edge(2, 6L))

    val distances = dijkstra(n, adj, source = 0)
    val expected = longArrayOf(0L, 8L, 9L, 5L, 7L)
    for (i in 0 until n) {
        check(distances[i] == expected[i]) {
            "Vertex $i: expected ${expected[i]}, got ${distances[i]}"
        }
    }
}

fun testDijkstraDisconnected() {
    val n = 3
    val adj = List(n) { mutableListOf<Edge>() }
    adj[0].add(Edge(1, 4L))
    // vertex 2 is isolated

    val distances = dijkstra(n, adj, source = 0)
    val INF = Long.MAX_VALUE / 4
    check(distances[0] == 0L) { "Source distance should be 0" }
    check(distances[1] == 4L) { "Vertex 1 distance should be 4" }
    check(distances[2] == INF) { "Vertex 2 should be unreachable (INF)" }
}

fun main() {
    testFibonacciHeapBasic()
    testDijkstraSimple()
    testDijkstraDisconnected()
    println("All tests passed.")
}
