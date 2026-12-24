package federated

import kotlin.math.*

fun main() {
    // Test 1: Two clients with simple linear data
    val client1 = Client(
        id = 1,
        data = listOf(
            DataPoint(1.0, 3.0), // y = 2*x + 1
            DataPoint(2.0, 5.0)
        ),
        weight = 2.0
    )
    val client2 = Client(
        id = 2,
        data = listOf(
            DataPoint(1.0, 4.0), // y = 3*x + 1
            DataPoint(2.0, 7.0)
        ),
        weight = 2.0
    )
    val globalInit = Model(listOf(0.0, 0.0))
    val epochs = 10
    val lr = 0.1

    val updated1 = localTrain(client1, globalInit, epochs, lr)
    val updated2 = localTrain(client2, globalInit, epochs, lr)

    val aggregated = aggregate(listOf(updated1 to client1.weight, updated2 to client2.weight))

    // Expected: average of the two trained models (equal weights)
    val manualAvg = Model(
        listOf(
            (updated1.weights[0] + updated2.weights[0]) / 2.0,
            (updated1.weights[1] + updated2.weights[1]) / 2.0
        )
    )
    check(approxEquals(aggregated, manualAvg))

    // Test 2: Single client aggregation returns its model
    val singleAgg = aggregate(listOf(updated1 to client1.weight))
    check(approxEquals(singleAgg, updated1))

    // Test 3: Zero clients returns zero model
    val zeroAgg = aggregate(emptyList())
    check(zeroAgg.weights.all { abs(it) < 1e-9 })

    // Test 4: Client with empty data does not change model
    val emptyClient = Client(id = 3, data = emptyList(), weight = 1.0)
    val unchanged = localTrain(emptyClient, globalInit, epochs, lr)
    check(approxEquals(unchanged, globalInit))

    // Test 5: Weighted aggregation with different weights
    val weightedAgg = aggregate(listOf(updated1 to 1.0, updated2 to 3.0))
    val totalW = 1.0 + 3.0
    val expectedW = Model(
        listOf(
            (updated1.weights[0] * 1.0 + updated2.weights[0] * 3.0) / totalW,
            (updated1.weights[1] * 1.0 + updated2.weights[1] * 3.0) / totalW
        )
    )
    check(approxEquals(weightedAgg, expectedW))

    println("All federated learning tests passed.")
}