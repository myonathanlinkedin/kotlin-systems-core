package core

import java.util.ArrayDeque

data class Edge(val from: Int, val to: Int)

class Graph {
    val adjacency: MutableMap<Int, MutableList<Int>> = mutableMapOf()
    val vertices: MutableSet<Int> = mutableSetOf()

    fun addVertex(v: Int) {
        if (!vertices.contains(v)) {
            vertices.add(v)
            adjacency[v] = mutableListOf()
        }
    }

    fun addEdge(from: Int, to: Int) {
        addVertex(from)
        addVertex(to)
        adjacency[from]!!.add(to)
    }

    fun neighbors(v: Int): List<Int> {
        return adjacency[v]?.toList() ?: emptyList()
    }

    fun bfs(start: Int): List<Int> {
        if (!vertices.contains(start)) return emptyList()
        val visited = mutableSetOf<Int>()
        val order = mutableListOf<Int>()
        val queue: ArrayDeque<Int> = ArrayDeque()
        visited.add(start)
        queue.add(start)
        while (queue.isNotEmpty()) {
            val cur = queue.removeFirst()
            order.add(cur)
            for (nbr in neighbors(cur)) {
                if (!visited.contains(nbr)) {
                    visited.add(nbr)
                    queue.add(nbr)
                }
            }
        }
        return order
    }

    fun dfs(start: Int): List<Int> {
        if (!vertices.contains(start)) return emptyList()
        val visited = mutableSetOf<Int>()
        val order = mutableListOf<Int>()
        fun recur(v: Int) {
            visited.add(v)
            order.add(v)
            for (nbr in neighbors(v)) {
                if (!visited.contains(nbr)) {
                    recur(nbr)
                }
            }
        }
        recur(start)
        return order
    }

    fun hasCycle(): Boolean {
        val state = mutableMapOf<Int, Int>() // 0=unvisited,1=visiting,2=visited
        fun dfsVisit(v: Int): Boolean {
            state[v] = 1
            for (nbr in neighbors(v)) {
                when (state.getOrDefault(nbr, 0)) {
                    0 -> if (dfsVisit(nbr)) return true
                    1 -> return true // back edge
                }
            }
            state[v] = 2
            return false
        }
        for (v in vertices) {
            if (state.getOrDefault(v, 0) == 0) {
                if (dfsVisit(v)) return true
            }
        }
        return false
    }

    fun topologicalOrder(): List<Int>? {
        if (hasCycle()) return null
        val indegree = mutableMapOf<Int, Int>()
        for (v in vertices) indegree[v] = 0
        for ((_, outs) in adjacency) {
            for (to in outs) {
                indegree[to] = indegree.getOrDefault(to, 0) + 1
            }
        }
        val zeroQueue: ArrayDeque<Int> = ArrayDeque()
        for ((v, deg) in indegree) {
            if (deg == 0) zeroQueue.add(v)
        }
        val order = mutableListOf<Int>()
        while (zeroQueue.isNotEmpty()) {
            val cur = zeroQueue.removeFirst()
            order.add(cur)
            for (nbr in neighbors(cur)) {
                val newDeg = indegree[nbr]!! - 1
                indegree[nbr] = newDeg
                if (newDeg == 0) zeroQueue.add(nbr)
            }
        }
        return if (order.size == vertices.size) order else null
    }
}