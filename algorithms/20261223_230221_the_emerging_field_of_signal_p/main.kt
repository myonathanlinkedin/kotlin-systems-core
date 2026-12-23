package main

import core.Graph
import core.applyPolynomialFilter
import core.assertDoubleArrayEquals
import kotlin.math.abs

fun testTriangleGraph() {
    val adjacency = arrayOf(
        doubleArrayOf(0.0, 1.0, 1.0),
        doubleArrayOf(1.0, 0.0, 1.0),
        doubleArrayOf(1.0, 1.0, 0.0)
    )
    val graph = Graph(adjacency)
    val laplacian = graph.laplacianMatrix()
    var signal = doubleArrayOf(1.0, 2.0, 3.0)

    // Expected L * signal = [-3, 0, 3]
    val expectedLx = doubleArrayOf(-3.0, 0.0, 3.0)

    // Filter: h(L) = L (coeffs [0,1])
    val coeffsL = doubleArrayOf(0.0, 1.0)
    val resultL = applyPolynomialFilter(laplacian, signal, coeffsL)
    assertDoubleArrayEquals(expectedLx, resultL)

    // Filter: h(L) = I (coeffs [1])
    val coeffsI = doubleArrayOf(1.0)
    val resultI = applyPolynomialFilter(laplacian, signal, coeffsI)
    assertDoubleArrayEquals(signal, resultI)

    // Filter: h(L) = 0.5*I + 0.5*L
    val coeffsHalf = doubleArrayOf(0.5, 0.5)
    val expectedHalf = DoubleArray(3) { i -> 0.5 * signal[i] + 0.5 * expectedLx[i] }
    val resultHalf = applyPolynomialFilter(laplacian, signal, coeffsHalf)
    assertDoubleArrayEquals(expectedHalf, resultHalf)
}

fun testEmptyGraph() {
    val adjacency = arrayOf<DoubleArray>()
    val graph = Graph(adjacency)
    val laplacian = graph.laplacianMatrix()
    var signal = doubleArrayOf()
    val coeffs = doubleArrayOf(1.0)
    val result = applyPolynomialFilter(laplacian, signal, coeffs)
    assert(result.isEmpty()) { "Result should be empty for empty graph." }
}

fun testSingleNodeGraph() {
    val adjacency = arrayOf(doubleArrayOf(0.0))
    val graph = Graph(adjacency)
    val laplacian = graph.laplacianMatrix() // should be [[0]]
    var signal = doubleArrayOf(5.0)

    // Any polynomial of L (which is zero) reduces to coeff[0]*signal
    val coeffs = doubleArrayOf(2.0, 3.0, 4.0) // 2*I + 3*L + 4*L^2 = 2*I
    val result = applyPolynomialFilter(laplacian, signal, coeffs)
    val expected = doubleArrayOf(2.0 * 5.0)
    assertDoubleArrayEquals(expected, result)
}

fun main() {
    testTriangleGraph()
    testEmptyGraph()
    testSingleNodeGraph()
    println("All tests passed.")
}