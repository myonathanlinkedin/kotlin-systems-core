import kotlin.math.*

data class PDEConfig(
    val length: Int,          // number of spatial points
    val timeSteps: Int,       // number of temporal steps
    val alpha: Double,        // diffusion coefficient
    val dx: Double,           // spatial step size
    val dt: Double,           // temporal step size
    val blockSize: Int        // size of streaming block (must be >= 1)
)

// Simple wrapper for a grid stored in "flash" (persistent storage)
data class FlashGrid(val data: DoubleArray) {
    init {
        require(data.isNotEmpty()) { "Flash grid must contain at least one element." }
    }

    // Read a slice [start, end) into a new DoubleArray
    fun readSlice(start: Int, end: Int): DoubleArray {
        require(start >= 0 && end <= data.size && start <= end) { "Invalid slice indices." }
        return data.copyOfRange(start, end)
    }

    // Write a slice starting at `start` with values from `src`
    fun writeSlice(start: Int, src: DoubleArray) {
        require(start >= 0 && start + src.size <= data.size) { "Invalid write slice indices." }
        src.copyInto(destination = data, destinationOffset = start)
    }
}
