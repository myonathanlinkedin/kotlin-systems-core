package federated

import kotlin.math.*

data class Model(val weights: List<Double>) // weights[0] = bias, weights[1] = slope

data class Sample(val x: Double, val y: Double)

data class Client(val id: Int, val data: List<Sample>)

data class Server(val globalModel: Model)