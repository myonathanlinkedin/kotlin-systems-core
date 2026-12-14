import kotlin.math.*

data class DRAMAddress(val layer: Int, val bank: Int, val row: Int, val column: Int)

enum class PowerState { ACTIVE, PRECHARGE, POWER_DOWN }

data class CacheLine(val address: DRAMAddress, var data: Int, var dirty: Boolean)

data class Bank(
    val id: Int,
    val rows: Int,
    val columns: Int,
    val cacheSize: Int,
    var powerState: PowerState,
    val cacheLines: MutableList<CacheLine> = mutableListOf(),
    val lruOrder: MutableList<CacheLine> = mutableListOf()
)

data class Layer(val id: Int, val banks: List<Bank>)

data class DRAM(val layers: List<Layer>)
