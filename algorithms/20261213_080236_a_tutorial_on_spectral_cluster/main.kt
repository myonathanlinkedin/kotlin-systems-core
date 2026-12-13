package main

import core.spectralClustering
import kotlin.math.*
import kotlin.random.Random

fun assertEqualClusters(trueLabels: List<Int>, predLabels: List<Int>) {
    require(trueLabels.size == predLabels.size) { "Label lists must have same size" }
    // Determine if there exists a permutation mapping pred -> true that makes them equal.
    // For two clusters we can simply check that points sharing a true label also share a pred label.
    val n = trueLabels.size
    for (i in 0 until n) {
        for (j in i + 1 until n) {
            val sameTrue = trueLabels[i] == trueLabels[j]
            val samePred = predLabels[i] == predLabels[j]
            check(sameTrue == samePred) { "Clustering mismatch at pair ($i,$j)" }
        }
    }
}

fun testTwoClearClusters() {
    // Generate two well-separated clusters in 2D
    val clusterA = List(10) { DoubleArray(2) { Random(1).nextDouble() * 0.5 } } // around (0,0)
    val clusterB = List(10) { DoubleArray(2) { 5.0 + Random(2).nextDouble() * 0.5 } } // around (5,5)
    val data = clusterA + clusterB
    val trueLabels = List(10) { 0 } + List(10) { 1 }

    val pred = spectralClustering(data, k = 2, sigma = 1.0)
    assertEqualClusters(trueLabels, pred)
}

fun testSingleCluster() {
    val data = List(5) { DoubleArray(3) { Random(3).nextDouble() } }
    val pred = spectralClustering(data, k = 1, sigma = 1.0)
    check(pred.all { it == 0 }) { "All points should be assigned to cluster 0" }
}

fun main() {
    testTwoClearClusters()
    testSingleCluster()
    println("All spectral clustering tests passed.")
}