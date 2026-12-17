import kotlin.math.*

data class BloomFilter(val m: Int, val k: Int) {
    val bitArray = BooleanArray(m)
    var insertedCount = 0

    fun add(element: String) {
        val indices = computeIndices(element)
        for (idx in indices) {
            bitArray[idx] = true
        }
        insertedCount++
    }

    fun mightContain(element: String): Boolean {
        val indices = computeIndices(element)
        for (idx in indices) {
            if (!bitArray[idx]) return false
        }
        return true
    }

    fun theoreticalFalsePositiveRate(): Double {
        if (insertedCount == 0) return 0.0
        val exponent = -k.toDouble() * insertedCount.toDouble() / m.toDouble()
        val base = 1.0 - exp(exponent)
        return base.pow(k.toDouble())
    }

    private fun computeIndices(element: String): IntArray {
        val hash1 = element.hashCode().toLong()
        var hash2 = (element.hashCode().toLong() * 0x5bd1e995L + 1) and 0xffffffffL
        if (hash2 == 0L) hash2 = 1L // avoid zero step
        val result = IntArray(k)
        for (i in 0 until k) {
            val combined = (hash1 + i * hash2) % m
            val idx = ((combined + m) % m).toInt()
            result[i] = idx
        }
        return result
    }
}
