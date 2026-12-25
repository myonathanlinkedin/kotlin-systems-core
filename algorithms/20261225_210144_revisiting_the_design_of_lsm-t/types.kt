package lsm

import java.util.TreeMap

data class Record(val key: Int, val value: String?, val timestamp: Long)

data class SSTable(val id: Int, val filePath: String)

data class EngineConfig(
    val memTableThreshold: Int = 4,
    val maxSSTables: Int = 3,
    val dataDir: String = "lsm_data"
)