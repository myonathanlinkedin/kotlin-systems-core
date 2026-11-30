import kotlin.math.*

data class Edge(val to: Int, val weight: Long)

data class FibHeapNode(
    val vertex: Int,
    var key: Long,
    var degree: Int = 0,
    var parent: FibHeapNode? = null,
    var child: FibHeapNode? = null,
    var mark: Boolean = false,
    var left: FibHeapNode? = null,
    var right: FibHeapNode? = null
) {
    init {
        left = this
        right = this
    }
}
