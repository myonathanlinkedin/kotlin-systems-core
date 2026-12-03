import kotlin.math.abs
import kotlin.math.sqrt
import kotlin.random.Random

fun approxEqual(a: Double, b: Double, eps: Double = 1e-9): Boolean = abs(a - b) <= eps

fun testTriangle() {
    val pts = listOf(
        Point(0.0, 0.0),
        Point(1.0, 0.0),
        Point(0.0, 1.0)
    )
    val graph = GeometricGraph(pts, neighborCount = 2)
    val d01 = graph.approximateDistance(0, 1)
    check(approxEqual(d01, 1.0))
    val d12 = graph.approximateDistance(1, 2)
    check(approxEqual(d12, sqrt(2.0)))
    val d02 = graph.approximateDistance(0, 2)
    check(approxEqual(d02, 1.0))
}

fun testLine() {
    val pts = (0..9).map { i -> Point(i.toDouble(), 0.0) }
    val graph = GeometricGraph(pts, neighborCount = 2)
    val dStartEnd = graph.approximateDistance(0, 9)
    check(approxEqual(dStartEnd, 9.0))
    // Verify intermediate distances
    for (i in 0 until 9) {
        val d = graph.approximateDistance(i, i + 1)
        check(approxEqual(d, 1.0))
    }
}

fun testRandomApproximation() {
    val rnd = Random(42)
    val pts = List(50) { Point(rnd.nextDouble(0.0, 100.0), rnd.nextDouble(0.0, 100.0)) }
    val graph = GeometricGraph(pts, neighborCount = 4)

    for (trial in 0 until 20) {
        val a = rnd.nextInt(pts.size)
        val b = rnd.nextInt(pts.size)
        val approx = graph.approximateDistance(a, b)
        val direct = graph.euclidean(a, b)
        // Approximation must be at least the Euclidean distance (triangle inequality)
        check(approx + 1e-9 >= direct)
        // With 4-nearest neighbor graph, path should not be excessively longer
        check(approx <= direct * 3.0 + 1e-9)
    }
}

fun testZeroDistance() {
    val pts = listOf(Point(5.0, 5.0), Point(10.0, 10.0))
    val graph = GeometricGraph(pts, neighborCount = 1)
    val d = graph.approximateDistance(0, 0)
    check(approxEqual(d, 0.0))
}

fun main() {
    testTriangle()
    testLine()
    testRandomApproximation()
    testZeroDistance()
    println("All tests passed.")
}
