package main

import core.Graph
import core.Edge
import kotlin.system.exitProcess

fun testEmptyGraph() {
    val g = Graph()
    check(g.bfs(1).isEmpty()) { "BFS on empty graph should be empty" }
    check(g.dfs(1).isEmpty()) { "DFS on empty graph should be empty" }
    check(!g.hasCycle()) { "Empty graph should have no cycle" }
    val topo = g.topologicalOrder()
    check(topo != null && topo.isEmpty()) { "Topological order of empty graph should be empty list" }
}

fun testSingleVertex() {
    val g = Graph()
    g.addVertex(42)
    check(g.bfs(42) == listOf(42)) { "BFS single vertex failed" }
    check(g.dfs(42) == listOf(42)) { "DFS single vertex failed" }
    check(!g.hasCycle()) { "Single vertex graph should have no cycle" }
    val topo = g.topologicalOrder()
    check(topo != null && topo == listOf(42)) { "Topological order single vertex failed" }
}

fun testSimpleDAG() {
    val g = Graph()
    g.addEdge(1, 2)
    g.addEdge(1, 3)
    g.addEdge(2, 4)
    g.addEdge(3, 4)
    val bfsResult = g.bfs(1)
    check(bfsResult == listOf(1, 2, 3, 4)) { "BFS order incorrect: $bfsResult" }
    val dfsResult = g.dfs(1)
    check(dfsResult == listOf(1, 2, 4, 3) || dfsResult == listOf(1, 3, 4, 2)) { "DFS order unexpected: $dfsResult" }
    check(!g.hasCycle()) { "Simple DAG should have no cycle" }
    val topo = g.topologicalOrder()
    check(topo != null) { "Topological order should exist" }
    // Verify that for each edge, source appears before target
    val position = mutableMapOf<Int, Int>()
    topo!!.forEachIndexed { idx, v -> position[v] = idx }
    for (edge in listOf(Edge(1,2), Edge(1,3), Edge(2,4), Edge(3,4))) {
        check(position[edge.from]!! < position[edge.to]!!) { "Topological order violates edge $edge" }
    }
}

fun testCycleDetection() {
    val g = Graph()
    g.addEdge(1, 2)
    g.addEdge(2, 3)
    g.addEdge(3, 1)
    check(g.hasCycle()) { "Cycle should be detected" }
    check(g.topologicalOrder() == null) { "Topological order must be null for cyclic graph" }
}

fun testDisconnectedGraph() {
    val g = Graph()
    g.addVertex(10)
    g.addVertex(20)
    g.addVertex(30)
    check(g.bfs(10) == listOf(10)) { "BFS on disconnected vertex failed" }
    check(g.dfs(20) == listOf(20)) { "DFS on disconnected vertex failed" }
    check(!g.hasCycle()) { "Disconnected graph should have no cycle" }
    val topo = g.topologicalOrder()
    check(topo != null && topo!!.size == 3) { "Topological order size mismatch for disconnected graph" }
    // All vertices must be present
    for (v in listOf(10,20,30)) {
        check(topo.contains(v)) { "Topological order missing vertex $v" }
    }
}

fun testComplexGraph() {
    val g = Graph()
    // Build a graph with multiple branches
    g.addEdge(5, 11)
    g.addEdge(7, 11)
    g.addEdge(7, 8)
    g.addEdge(3, 8)
    g.addEdge(3, 10)
    g.addEdge(11, 2)
    g.addEdge(11, 9)
    g.addEdge(11, 10)
    g.addEdge(8, 9)
    // No cycles expected
    check(!g.hasCycle()) { "Complex graph should be acyclic" }
    val topo = g.topologicalOrder()
    check(topo != null) { "Topological order should exist for complex graph" }
    // Validate ordering constraints
    val pos = mutableMapOf<Int, Int>()
    topo!!.forEachIndexed { idx, v -> pos[v] = idx }
    val edges = listOf(
        Edge(5,11), Edge(7,11), Edge(7,8), Edge(3,8),
        Edge(3,10), Edge(11,2), Edge(11,9), Edge(11,10),
        Edge(8,9)
    )
    for (e in edges) {
        check(pos[e.from]!! < pos[e.to]!!) { "Edge $e violates topological order" }
    }
}

fun main() {
    testEmptyGraph()
    testSingleVertex()
    testSimpleDAG()
    testCycleDetection()
    testDisconnectedGraph()
    testComplexGraph()
    println("All tests passed.")
    exitProcess(0)
}