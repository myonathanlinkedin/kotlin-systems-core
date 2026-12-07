package federated

import kotlin.math.*

fun predict(model: Model, x: Double): Double {
    return model.weights[0] + model.weights[1] * x
}

fun computeGradient(model: Model, samples: List<Sample>): List<Double> {
    if (samples.isEmpty()) return listOf(0.0, 0.0)
    val n = samples.size.toDouble()
    var gradBias = 0.0
    var gradSlope = 0.0
    for (sample in samples) {
        val pred = predict(model, sample.x)
        val error = pred - sample.y
        gradBias += error * 1.0
        gradSlope += error * sample.x
    }
    // Gradient of MSE: (2/N) * sum(error * feature)
    val factor = 2.0 / n
    gradBias *= factor
    gradSlope *= factor
    return listOf(gradBias, gradSlope)
}

fun updateModel(model: Model, gradient: List<Double>, learningRate: Double): Model {
    val newWeights = model.weights.mapIndexed { idx, w -> w - learningRate * gradient[idx] }
    return Model(newWeights)
}

fun localTrain(client: Client, initModel: Model, learningRate: Double, epochs: Int): Model {
    var current = initModel
    repeat(epochs) {
        val grad = computeGradient(current, client.data)
        current = updateModel(current, grad, learningRate)
    }
    return current
}

fun aggregateModels(models: List<Model>, clientSampleCounts: List<Int>): Model {
    if (models.isEmpty()) return Model(listOf(0.0, 0.0))
    val totalSamples = clientSampleCounts.sum()
    if (totalSamples == 0) return models[0] // all empty, return first
    val weightSums = DoubleArray(models[0].weights.size) { 0.0 }
    for (i in models.indices) {
        val weight = clientSampleCounts[i].toDouble() / totalSamples
        for (j in models[i].weights.indices) {
            weightSums[j] += models[i].weights[j] * weight
        }
    }
    return Model(weightSums.toList())
}

fun federatedAveraging(
    clients: List<Client>,
    server: Server,
    rounds: Int,
    learningRate: Double,
    localEpochs: Int
): Server {
    var currentServer = server
    repeat(rounds) {
        val localModels = mutableListOf<Model>()
        val sampleCounts = mutableListOf<Int>()
        for (client in clients) {
            val local = localTrain(client, currentServer.globalModel, learningRate, localEpochs)
            localModels.add(local)
            sampleCounts.add(client.data.size)
        }
        val aggregated = aggregateModels(localModels, sampleCounts)
        currentServer = Server(aggregated)
    }
    return currentServer
}

fun meanSquaredError(model: Model, data: List<Sample>): Double {
    if (data.isEmpty()) return 0.0
    var sumSq = 0.0
    for (sample in data) {
        val err = predict(model, sample.x) - sample.y
        sumSq += err * err
    }
    return sumSq / data.size
}