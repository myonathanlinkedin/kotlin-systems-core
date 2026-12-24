package federated

import kotlin.math.*

fun localTrain(client: Client, initial: Model, epochs: Int, lr: Double): Model {
    var model = Model(initial.weights.toMutableList())
    if (client.data.isEmpty() || epochs <= 0) {
        return model
    }
    repeat(epochs) {
        var gradA = 0.0
        var gradB = 0.0
        for (pt in client.data) {
            val x = pt.x
            val y = pt.y
            val pred = model.weights[0] * x + model.weights[1]
            val error = pred - y
            gradA += (2.0 / client.data.size) * error * x
            gradB += (2.0 / client.data.size) * error
        }
        val newA = model.weights[0] - lr * gradA
        val newB = model.weights[1] - lr * gradB
        model = Model(listOf(newA, newB))
    }
    return model
}

fun aggregate(models: List<Pair<Model, Double>>): Model {
    if (models.isEmpty()) {
        return Model(listOf(0.0, 0.0))
    }
    val dim = models[0].first.weights.size
    val weightedSum = MutableList(dim) { 0.0 }
    var totalWeight = 0.0
    for ((model, w) in models) {
        check(model.weights.size == dim)
        for (i in 0 until dim) {
            weightedSum[i] += model.weights[i] * w
        }
        totalWeight += w
    }
    check(totalWeight != 0.0)
    val avgWeights = weightedSum.map { it / totalWeight }
    return Model(avgWeights)
}

fun approxEquals(m1: Model, m2: Model, eps: Double = 1e-6): Boolean {
    if (m1.weights.size != m2.weights.size) return false
    for (i in m1.weights.indices) {
        if (abs(m1.weights[i] - m2.weights[i]) > eps) return false
    }
    return true
}