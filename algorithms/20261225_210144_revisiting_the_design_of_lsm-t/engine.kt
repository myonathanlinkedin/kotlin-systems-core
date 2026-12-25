package lsm

import java.io.File
import java.util.TreeMap

class LSMEngine(config: EngineConfig) {
    val memTableThreshold: Int = config.memTableThreshold
    val maxSSTables: Int = config.maxSSTables
    val dataDir: String = config.dataDir

    val memTable: TreeMap<Int, Record> = TreeMap()
    val sstables: MutableList<SSTable> = mutableListOf()
    val walFile: File = File("$dataDir/wal.log")

    init {
        val dir = File(dataDir)
        if (!dir.exists()) {
            dir.mkdirs()
        }
        recoverFromLog()
        loadSSTables()
    }

    fun put(key: Int, value: String) {
        val rec = Record(key, value, System.currentTimeMillis())
        appendWAL(rec)
        memTable[key] = rec
        if (memTable.size >= memTableThreshold) {
            flushMemTable()
        }
    }

    fun delete(key: Int) {
        val rec = Record(key, null, System.currentTimeMillis())
        appendWAL(rec)
        memTable[key] = rec
        if (memTable.size >= memTableThreshold) {
            flushMemTable()
        }
    }

    operator fun get(key: Int): String? {
        val memRec = memTable[key]
        if (memRec != null) {
            return memRec.value
        }
        for (sstable in sstables.asReversed()) {
            val rec = readRecordFromSSTable(sstable, key)
            if (rec != null) {
                return rec.value
            }
        }
        return null
    }

    fun close() {
        // No resources to close in this simple implementation
    }

    fun flushMemTable() {
        if (memTable.isEmpty()) {
            return
        }
        val newId = (sstables.maxByOrNull { it.id }?.id ?: 0) + 1
        val file = File("$dataDir/sstable_$newId.dat")
        val sb = StringBuilder()
        for (entry in memTable.entries) {
            val r = entry.value
            sb.append("${r.key},${r.value ?: "null"},${r.timestamp}\n")
        }
        file.writeText(sb.toString())
        sstables.add(SSTable(newId, file.absolutePath))
        memTable.clear()
        walFile.writeText("")
        if (sstables.size > maxSSTables) {
            compact()
        }
    }

    fun compact() {
        if (sstables.isEmpty()) {
            return
        }
        val merged = TreeMap<Int, Record>()
        for (sstable in sstables) {
            val file = File(sstable.filePath)
            if (!file.exists()) continue
            for (line in file.readLines()) {
                val parts = line.split(',')
                if (parts.size < 3) continue
                val k = parts[0].toInt()
                val vStr = parts[1]
                val v = if (vStr == "null") null else vStr
                val ts = parts[2].toLong()
                val existing = merged[k]
                if (existing == null || ts > existing.timestamp) {
                    merged[k] = Record(k, v, ts)
                }
            }
        }
        val newId = (sstables.maxByOrNull { it.id }?.id ?: 0) + 1
        val newFile = File("$dataDir/sstable_$newId.dat")
        val sb = StringBuilder()
        for (entry in merged.entries) {
            val r = entry.value
            sb.append("${r.key},${r.value ?: "null"},${r.timestamp}\n")
        }
        newFile.writeText(sb.toString())
        for (sstable in sstables) {
            File(sstable.filePath).delete()
        }
        sstables.clear()
        sstables.add(SSTable(newId, newFile.absolutePath))
    }

    fun appendWAL(rec: Record) {
        walFile.appendText("${rec.key},${rec.value ?: "null"},${rec.timestamp}\n")
    }

    fun recoverFromLog() {
        if (!walFile.exists()) return
        for (line in walFile.readLines()) {
            val rec = parseRecord(line)
            memTable[rec.key] = rec
        }
    }

    fun parseRecord(line: String): Record {
        val parts = line.split(',')
        val k = parts[0].toInt()
        val vStr = parts[1]
        val v = if (vStr == "null") null else vStr
        val ts = parts[2].toLong()
        return Record(k, v, ts)
    }

    fun loadSSTables() {
        val dir = File(dataDir)
        val files = dir.listFiles { _, name -> name.startsWith("sstable_") && name.endsWith(".dat") } ?: arrayOf()
        for (file in files) {
            val idPart = file.name.removePrefix("sstable_").removeSuffix(".dat")
            val id = idPart.toIntOrNull() ?: continue
            sstables.add(SSTable(id, file.absolutePath))
        }
        sstables.sortBy { it.id }
    }

    fun readRecordFromSSTable(sstable: SSTable, key: Int): Record? {
        val file = File(sstable.filePath)
        if (!file.exists()) return null
        for (line in file.readLines()) {
            val parts = line.split(',')
            if (parts.size < 3) continue
            val k = parts[0].toInt()
            if (k == key) {
                val vStr = parts[1]
                val v = if (vStr == "null") null else vStr
                val ts = parts[2].toLong()
                return Record(k, v, ts)
            }
        }
        return null
    }
}