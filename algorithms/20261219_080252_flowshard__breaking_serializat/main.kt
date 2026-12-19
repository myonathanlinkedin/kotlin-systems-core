import kotlin.math.*
import kotlin.random.Random

fun testShardPreservesEdges() {
    val edges = listOf(
        Edge(0, 1, 0.5),
        Edge(1, 2, 1.2),
        Edge(2, 3, 2.3),
        Edge(3, 0, 3.4),
        Edge(4, 5, 4.5),
        Edge(5, 4, 5.6)
    )
    val graph = Graph.fromEdges(edges)
    val shardCount = 3
    val shards = ShardManager.shardGraph(graph, shardCount)

    // Verify each edge resides in the shard determined by its source vertex
    for (shard in shards) {
        for ((vertex, edgeList) in shard.adjacency) {
            val expectedShard = (vertex % shardCount + shardCount) % shardCount
            check(expectedShard == shard.id) { "Vertex $vertex placed in wrong shard ${shard.id}" }
        }
    }

    // Serialize and deserialize each shard, then compare
    for (shard in shards) {
        val bytes = shard.serialize()
        val restored = Shard.deserialize(shard.id, bytes)
        check(restored.id == shard.id) { "Shard id mismatch after deserialization" }
        check(restored.adjacency == shard.adjacency) { "Shard adjacency mismatch after deserialization" }
    }

    // Reconstruct graph and compare edges
    val reconstructed = ShardManager.reconstructGraph(shards)
    val originalSet = graph.allEdges().toSet()
    val reconstructedSet = reconstructed.allEdges().toSet()
    check(originalSet == reconstructedSet) { "Reconstructed graph differs from original" }
}

fun testLargeRandomGraph() {
    val vertexCount = 1000
    val edgePerVertex = 5
    val random = Random(42)
    val edges = mutableListOf<Edge>()
    for (v in 0 until vertexCount) {
        repeat(edgePerVertex) {
            val target = random.nextInt(vertexCount)
            val weight = random.nextDouble()
            edges.add(Edge(v, target, weight))
        }
    }
    val graph = Graph.fromEdges(edges)
    val shardCount = 8
    val shards = ShardManager.shardGraph(graph, shardCount)
    val reconstructed = ShardManager.reconstructGraph(shards)
    check(graph.allEdges().toSet() == reconstructed.allEdges().toSet()) { "Large graph reconstruction failed" }
}

fun benchmarkSharding() {
    val vertexCount = 20000
    val edgePerVertex = 10
    val random = Random(123)
    val edges = mutableListOf<Edge>()
    for (v in 0 until vertexCount) {
        repeat(edgePerVertex) {
            val target = random.nextInt(vertexCount)
            val weight = random.nextDouble()
            edges.add(Edge(v, target, weight))
        }
    }
    val graph = Graph.fromEdges(edges)
    val shardCount = 16
    val start = System.nanoTime()
    val shards = ShardManager.shardGraph(graph, shardCount)
    val mid = System.nanoTime()
    val reconstructed = ShardManager.reconstructGraph(shards)
    val end = System.nanoTime()
    val shardTimeMs = (mid - start) / 1_000_000.0
    val reconstructTimeMs = (end - mid) / 1_000_000.0
    check(graph.allEdges().toSet() == reconstructed.allEdges().toSet()) { "Benchmark graph mismatch" }
    println("Sharding time: %.2f ms".format(shardTimeMs))
    println("Reconstruction time: %.2f ms".format(reconstructTimeMs))
}

fun main() {
    testShardPreservesEdges()
    testLargeRandomGraph()
    benchmarkSharding()
    println("All tests passed")
}
