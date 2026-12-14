import kotlin.math.*

class DRAMEngine(val dram: DRAM) {
    val memory: MutableMap<DRAMAddress, Int> = mutableMapOf()

    fun read(address: DRAMAddress): Int {
        val bank = getBank(address)
        if (bank.powerState == PowerState.POWER_DOWN) {
            throw IllegalStateException("Bank ${bank.id} is powered down")
        }
        val cached = bank.cacheLines.find { it.address == address }
        if (cached != null) {
            moveToLRU(bank, cached)
            return cached.data
        } else {
            var data = memory.getOrDefault(address, 0)
            insertIntoCache(bank, CacheLine(address, data, false))
            return data
        }
    }

    fun write(address: DRAMAddress, data: Int) {
        val bank = getBank(address)
        if (bank.powerState == PowerState.POWER_DOWN) {
            throw IllegalStateException("Bank ${bank.id} is powered down")
        }
        memory[address] = data
        val cached = bank.cacheLines.find { it.address == address }
        if (cached != null) {
            cached.data = data
            cached.dirty = true
            moveToLRU(bank, cached)
        } else {
            insertIntoCache(bank, CacheLine(address, data, true))
        }
    }

    fun powerDownBank(layerId: Int, bankId: Int) {
        val bank = getBank(DRAMAddress(layerId, bankId, 0, 0))
        bank.powerState = PowerState.POWER_DOWN
        bank.cacheLines.clear()
        bank.lruOrder.clear()
    }

    fun powerUpBank(layerId: Int, bankId: Int) {
        val bank = getBank(DRAMAddress(layerId, bankId, 0, 0))
        bank.powerState = PowerState.ACTIVE
    }

    fun prechargeBank(layerId: Int, bankId: Int) {
        val bank = getBank(DRAMAddress(layerId, bankId, 0, 0))
        bank.powerState = PowerState.PRECHARGE
    }

    fun getBank(address: DRAMAddress): Bank {
        val layer = dram.layers.find { it.id == address.layer }
            ?: throw IllegalArgumentException("Layer ${address.layer} not found")
        val bank = layer.banks.find { it.id == address.bank }
            ?: throw IllegalArgumentException("Bank ${address.bank} not found in layer ${address.layer}")
        return bank
    }

    fun moveToLRU(bank: Bank, line: CacheLine) {
        bank.lruOrder.remove(line)
        bank.lruOrder.add(line)
    }

    fun insertIntoCache(bank: Bank, line: CacheLine) {
        if (bank.cacheLines.size >= bank.cacheSize) {
            val lru = bank.lruOrder.removeAt(0)
            bank.cacheLines.remove(lru)
        }
        bank.cacheLines.add(line)
        bank.lruOrder.add(line)
    }
}
