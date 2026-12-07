package federated

import kotlin.math.*
import kotlin.random.Random

fun generateSyntheticData(
    trueModel: Model,
    sampleCount: Int,
    noiseStd: Double,
    rng: Random
): List<Sample> {
    val data = mutableListOf<Sample>()
    repeat(sampleCount) {
        val x = rng.nextDouble(-10.0, 10.0)
        val noise = rng.nextGaussian() * noiseStd
        var y = predict(trueModel, x) + noise
        data.add(Sample(x, y))
    }
    return data
}

// Extension to generate Gaussian noise using Box-Muller transform
fun Random.nextGaussian(): Double {
    var u: Double
    var v: Double
    var s: Double
    do {
        u = nextDouble(-1.0, 1.0)
        v = nextDouble(-1.0, 1.0)
        s = u * u + v * v
    } while (s == 0.0 || s >= 1.0)
    val multiplier = sqrt(-2.0 * ln(s) / s)
    return u * multiplier
}

fun main() {
    // Fixed seed for reproducibility
    val rng = Random(42)

    // True underlying model: y = 2.0 + 3.0 * x
    val trueModel = Model(listOf(2.0, 3.0))

    // Create three clients with varying data sizes
    val client1 = Client(1, generateSyntheticData(trueModel, 100, 0.5, rng))
    val client2 = Client(2, generateSyntheticData(trueModel, 150, 0.5, rng))
    val client3 = Client(3, generateSyntheticData(trueModel, 80, 0.5, rng))

    var clients = listOf(client1, client2, client3)

    // Initial global model (zero weights)
    val initialModel = Model(listOf(0.0, 0.0))
    var server = Server(initialModel)

    // Evaluate initial loss on combined data
    val allData = clients.flatMap { it.data }
    val initialLoss = meanSquaredError(server.globalModel, allData)

    // Run federated averaging
    val trainedServer = federatedAveraging(
        clients = clients,
        server = server,
        rounds = 20,
        learningRate = 0.01,
        localEpochs = 5
    )

    val finalLoss = meanSquaredError(trainedServer.globalModel, allData)

    // Assertions
    assert(initialLoss > finalLoss) { "Training did not reduce loss: $initialLoss -> $finalLoss" }

    // Verify that learned parameters are close to true parameters
    val learnedBias = trainedServer.globalModel.weights[0]
    val learnedSlope = trainedServer.globalModel.weights[1]
    assert(abs(learnedBias - 2.0) < 0.2) { "Bias not close to true value: $learnedBias" }
    assert(abs(learnedSlope - 3.0) < 0.2) { "Slope not close to true value: $learnedSlope" }

    // Edge case: zero clients
    val emptyClients = emptyList<Client>()
    val serverAfterEmpty = federatedAveraging(
        clients = emptyClients,
        server = trainedServer,
        rounds = 5,
        learningRate = 0.01,
        localEpochs = 3
    )
    assert(serverAfterEmpty.globalModel == trainedServer.globalModel) { "Server changed with zero clients" }

    // Edge case: client with empty data
    val emptyDataClient = Client(99, emptyList())
    val serverWithEmptyData = federatedAveraging(
        clients = listOf(emptyDataClient),
        server = server,
        rounds = 3,
        learningRate = 0.01,
        localEpochs = 2
    )
    // Model should remain unchanged because gradient is zero
    assert(serverWithEmptyData.globalModel == server.globalModel) { "Model changed with empty client data" }

    // Demo output (allowed as part of driver)
    println("Initial MSE: $initialLoss")
    println("Final MSE: $finalLoss")
    println("Learned Model: bias=${learnedBias}, slope=${learnedSlope}")
}