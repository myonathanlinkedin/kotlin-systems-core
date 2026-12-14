import kotlin.math.*

fun main() {
    val bank0 = Bank(id = 0, rows = 4, columns = 4, cacheSize = 2, powerState = PowerState.ACTIVE)
    val bank1 = Bank(id = 1, rows = 4, columns = 4, cacheSize = 2, powerState = PowerState.ACTIVE)
    val layer0 = Layer(id = 0, banks = listOf(bank0, bank1))
    val dram = DRAM(layers = listOf(layer0))
    val engine = DRAMEngine(dram)

    val addr1 = DRAMAddress(layer = 0, bank = 0, row = 0, column = 0)
    val addr2 = DRAMAddress(layer = 0, bank = 0, row = 0, column = 1)
    val addr3 = DRAMAddress(layer = 0, bank = 0, row = 0, column = 2)

    engine.write(addr1, 42)
    check(engine.read(addr1) == 42) { "Read after write failed for addr1" }

    engine.write(addr2, 84)
    check(engine.read(addr2) == 84) { "Read after write failed for addr2" }

    engine.write(addr3, 168)
    check(engine.read(addr3) == 168) { "Read after write failed for addr3" }

    check(bank0.cacheLines.size == 2) { "Cache size exceeded limit" }

    val evictedData = engine.read(addr1)
    check(evictedData == 42) { "Evicted data mismatch for addr1" }

    engine.powerDownBank(layerId = 0, bankId = 0)
    check(bank0.powerState == PowerState.POWER_DOWN) { "Power down state incorrect" }

    try {
        engine.read(addr1)
        check(false) { "Read succeeded on powered down bank" }
    } catch (e: IllegalStateException) {
        check(e.message?.contains("powered down") == true) { "Unexpected exception message" }
    }

    engine.powerUpBank(layerId = 0, bankId = 0)
    check(bank0.powerState == PowerState.ACTIVE) { "Power up state incorrect" }
    check(engine.read(addr1) == 42) { "Read after power up failed" }

    engine.prechargeBank(layerId = 0, bankId = 0)
    check(bank0.powerState == PowerState.PRECHARGE) { "Precharge state incorrect" }
    check(engine.read(addr2) == 84) { "Read after precharge failed" }

    try {
        engine.getBank(DRAMAddress(layer = 1, bank = 0, row = 0, column = 0))
        check(false) { "Non-existent layer accessed without exception" }
    } catch (e: IllegalArgumentException) {
        check(e.message?.contains("Layer") == true) { "Unexpected exception message for layer" }
    }

    try {
        engine.getBank(DRAMAddress(layer = 0, bank = 2, row = 0, column = 0))
        check(false) { "Non-existent bank accessed without exception" }
    } catch (e: IllegalArgumentException) {
        check(e.message?.contains("Bank") == true) { "Unexpected exception message for bank" }
    }

    println("All tests passed.")
}
