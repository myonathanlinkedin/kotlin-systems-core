import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import kotlin.math.*

data class Edge(val from: Int, val to: Int, val weight: Double = 1.0)

data class Graph(val adjacency: Map<Int, List<Edge>>) {
    companion object {
        fun fromEdges(edgeList: List<Edge>): Graph {
            val map = mutableMapOf<Int, MutableList<Edge>>()
            for (e in edgeList) {
                map.computeIfAbsent(e.from) { mutableListOf() }.add(e)
                // Ensure vertices with no outgoing edges are present
                map.computeIfAbsent(e.to) { mutableListOf() }
            }
            // Convert mutable lists to immutable lists
            val immutableMap = map.mapValues { it.value.toList() }
            return Graph(immutableMap)
        }
    }

    fun allEdges(): List<Edge> = adjacency.values.flatten()
}

data class Shard(val id: Int, val adjacency: Map<Int, List<Edge>>) {
    fun serialize(): ByteArray {
        val baos = ByteArrayOutputStream()
        DataOutputStream(baos).use { dos ->
            dos.writeInt(adjacency.size)
            for ((vertex, edges) in adjacency) {
                dos.writeInt(vertex)
                dos.writeInt(edges.size)
                for (e in edges) {
                    dos.writeInt(e.to)
                    dos.writeDouble(e.weight)
                }
            }
        }
        return baos.toByteArray()
    }

    companion object {
        fun deserialize(id: Int, data: ByteArray): Shard {
            val dis = DataInputStream(ByteArrayInputStream(data))
            val vertexCount = dis.readInt()
            val map = mutableMapOf<Int, MutableList<Edge>>()
            repeat(vertexCount) {
                val vertex = dis.readInt()
                val edgeCount = dis.readInt()
                val edges = mutableListOf<Edge>()
                repeat(edgeCount) {
                    val to = dis.readInt()
                    val weight = dis.readDouble()
                    edges.add(Edge(vertex, to, weight))
                }
                map[vertex] = edges
            }
            // Ensure vertices without outgoing edges are represented
            for (v in map.keys) {
                // already present
            }
            val immutableMap = map.mapValues { it.value.toList() }
            return Shard(id, immutableMap)
        }
    }
}

object ShardManager {
    fun shardGraph(graph: Graph, shardCount: Int): List<Shard> {
        require(shardCount > 0) { "shardCount must be positive" }
        val shardMaps = Array(shardCount) { mutableMapOf<Int, MutableList<Edge>>() }
        for ((vertex, edges) in graph.adjacency) {
            val shardId = (vertex % shardCount + shardCount) % shardCount
            val targetMap = shardMaps[shardId]
            targetMap[vertex] = edges.toMutableList()
        }
        // Ensure vertices with no outgoing edges are present in their shard
        for (vertex in graph.adjacency.keys) {
            val shardId = (vertex % shardCount + shardCount) % shardCount
            val targetMap = shardMaps[shardId]
            targetMap.computeIfAbsent(vertex) { mutableListOf() }
        }
        return shardMaps.mapIndexed { idx, map ->
            val immutableMap = map.mapValues { it.value.toList() }
            Shard(idx, immutableMap)
        }
    }

    fun reconstructGraph(shards: List<Shard>): Graph {
        val combined = mutableMapOf<Int, MutableList<Edge>>()
        for (shard in shards) {
            for ((vertex, edges) in shard.adjacency) {
                combined.computeIfAbsent(vertex) { mutableListOf() }.addAll(edges)
            }
        }
        // Ensure vertices that only appear as targets are present
        for (shard in shards) {
            for (edges in shard.adjacency.values) {
                for (e in edges) {
                    combined.computeIfAbsent(e.to) { mutableListOf() }
                }
            }
        }
        val immutableMap = combined.mapValues { it.value.toList() }
        return Graph(immutableMap)
    }
}
