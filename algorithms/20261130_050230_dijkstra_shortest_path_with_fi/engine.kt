import kotlin.math.*

class FibonacciHeap {
    var minNode: FibHeapNode? = null
    var nodeCount: Int = 0

    private fun mergeLists(a: FibHeapNode?, b: FibHeapNode?): FibHeapNode? {
        if (a == null) return b
        if (b == null) return a
        // splice b into a's circular list
        val aRight = a.right
        val bLeft = b.left

        a.right = b
        b.left = a

        aRight?.let { aRight.left = bLeft }
        bLeft?.right = aRight

        return if (a.key <= b.key) a else b
    }

    fun insert(node: FibHeapNode) {
        // add to root list
        minNode = mergeLists(minNode, node)
        nodeCount++
    }

    fun isEmpty(): Boolean = minNode == null

    fun extractMin(): FibHeapNode? {
        val z = minNode ?: return null
        // add children of z to root list
        var child = z.child
        if (child != null) {
            val children = mutableListOf<FibHeapNode>()
            var x = child
            do {
                children.add(x!!)
                x = x.right
            } while (x != child)

            for (c in children) {
                // remove parent reference
                c.parent = null
                // add to root list
                minNode = mergeLists(minNode, c)
            }
        }

        // remove z from root list
        removeFromRootList(z)

        if (z == z.right) {
            minNode = null
        } else {
            minNode = z.right
            consolidate()
        }
        nodeCount--
        return z
    }

    private fun removeFromRootList(node: FibHeapNode) {
        node.left?.right = node.right
        node.right?.left = node.left
        node.left = node
        node.right = node
    }

    private fun consolidate() {
        val maxDegree = (Math.log(nodeCount.toDouble()) / Math.log(2.0)).toInt() + 2
        val A = arrayOfNulls<FibHeapNode>(maxDegree)

        // collect root nodes
        val rootNodes = mutableListOf<FibHeapNode>()
        var x = minNode
        if (x != null) {
            do {
                rootNodes.add(x!!)
                x = x.right
            } while (x != minNode)
        }

        for (w in rootNodes) {
            var xNode = w
            var d = xNode.degree
            while (A[d] != null) {
                var y = A[d]!!
                if (xNode.key > y.key) {
                    val temp = xNode
                    xNode = y
                    y = temp
                }
                link(y, xNode)
                A[d] = null
                d++
            }
            A[d] = xNode
        }

        minNode = null
        for (node in A) {
            if (node != null) {
                minNode = mergeLists(minNode, node)
            }
        }
    }

    private fun link(y: FibHeapNode, x: FibHeapNode) {
        // remove y from root list
        removeFromRootList(y)
        // make y a child of x
        y.parent = x
        y.mark = false
        if (x.child == null) {
            x.child = y
            y.left = y
            y.right = y
        } else {
            // add y to x's child list
            var child = x.child!!
            y.left = child
            y.right = child.right
            child.right?.left = y
            child.right = y
        }
        x.degree++
    }

    fun decreaseKey(node: FibHeapNode, newKey: Long) {
        if (newKey > node.key) {
            throw IllegalArgumentException("new key is greater than current key")
        }
        node.key = newKey
        var y = node.parent
        if (y != null && node.key < y.key) {
            cut(node, y)
            cascadingCut(y)
        }
        if (minNode == null || node.key < minNode!!.key) {
            minNode = node
        }
    }

    private fun cut(x: FibHeapNode, y: FibHeapNode) {
        // remove x from child list of y
        if (y.child == x) {
            if (x.right == x) {
                y.child = null
            } else {
                y.child = x.right
            }
        }
        x.left?.right = x.right
        x.right?.left = x.left
        y.degree--

        // add x to root list
        x.parent = null
        x.mark = false
        minNode = mergeLists(minNode, x)
    }

    private fun cascadingCut(y: FibHeapNode) {
        val z = y.parent
        if (z != null) {
            if (!y.mark) {
                y.mark = true
            } else {
                cut(y, z)
                cascadingCut(z)
            }
        }
    }
}

fun dijkstra(numVertices: Int, adjacency: List<List<Edge>>, source: Int = 0): LongArray {
    val INF = Long.MAX_VALUE / 4
    val dist = LongArray(numVertices) { INF }
    dist[source] = 0L

    val heap = FibonacciHeap()
    val nodeRefs = arrayOfNulls<FibHeapNode>(numVertices)

    val sourceNode = FibHeapNode(source, 0L)
    heap.insert(sourceNode)
    nodeRefs[source] = sourceNode

    while (!heap.isEmpty()) {
        var minNode = heap.extractMin() ?: break
        val u = minNode.vertex
        val dU = minNode.key
        if (dU != dist[u]) continue // stale entry

        for (edge in adjacency[u]) {
            val v = edge.to
            val weight = edge.weight
            if (dist[u] == INF) continue
            val newDist = dist[u] + weight
            if (newDist < dist[v]) {
                dist[v] = newDist
                val existingNode = nodeRefs[v]
                if (existingNode == null) {
                    val newNode = FibHeapNode(v, newDist)
                    heap.insert(newNode)
                    nodeRefs[v] = newNode
                } else {
                    heap.decreaseKey(existingNode, newDist)
                }
            }
        }
    }
    return dist
}
