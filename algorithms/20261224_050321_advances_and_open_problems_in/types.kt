package federated

import kotlin.math.*

data class Model(val weights: List<Double>) {
    init {
        check(weights.isNotEmpty())
    }

    fun plus(other: Model): Model {
        check(weights.size == other.weights.size)
        val newWeights = weights.mapIndexed { i, w -> w + other.weights[i] }
        return Model(newWeights)
    }

    fun times(scalar: Double): Model {
        val newWeights = weights.map { it * scalar }
        return Model(newWeights)
    }

    fun divide(scalar: Double): Model {
        check(scalar != 0.0)
        val newWeights = weights.map { it / scalar }
        return Model(newWeights)
    }
}

data class DataPoint(val x: Double, val y: Double)

data class Client(val id: Int, val data: List<DataPoint>, val weight: Double)