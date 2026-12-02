package core

import java.security.MessageDigest
import java.util.LinkedHashMap

// Wrapper for ByteArray to provide proper equals and hashCode
data class ByteArrayWrapper(val bytes: ByteArray) {
    override fun equals(other: Any?): Boolean {
        return other is ByteArrayWrapper && bytes.contentEquals(other.bytes)
    }

    override fun hashCode(): Int = bytes.contentHashCode()
}

// Simple LRU cache for PRF results
class EdgeCache(maxSize: Int) {
    private val map: LinkedHashMap<String, ByteArrayWrapper> = object : LinkedHashMap<String, ByteArrayWrapper>(maxSize, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, ByteArrayWrapper>?): Boolean {
            return size > maxSize
        }
    }

    // Retrieve cached value or compute using PRF
    fun getOrCompute(input: String, key: ByteArray): ByteArrayWrapper {
        val cached = map[input]
        if (cached != null) {
            return cached
        }
        val computed = obliviousPRF(key, input.toByteArray())
        map[input] = computed
        return computed
    }

    // Expose current cache size for testing
    fun currentSize(): Int = map.size
}

// Oblivious PRF simulated via SHA-256(key || input)
fun obliviousPRF(key: ByteArray, input: ByteArray): ByteArrayWrapper {
    val md = MessageDigest.getInstance("SHA-256")
    md.update(key)
    md.update(input)
    return ByteArrayWrapper(md.digest())
}

// Compute the PRF-hashed representation of a set, using the provided cache
fun computeHashedSet(original: Set<String>, key: ByteArray, cache: EdgeCache): Set<ByteArrayWrapper> {
    val result = mutableSetOf<ByteArrayWrapper>()
    for (elem in original) {
        val hashed = cache.getOrCompute(elem, key)
        result.add(hashed)
    }
    return result
}

// Private Set Intersection using edge cache and lightweight oblivious PRF
// Returns the intersection of clientSet and serverSet as original client strings
fun intersect(
    clientSet: Set<String>,
    serverSet: Set<String>,
    clientKey: ByteArray,
    serverKey: ByteArray,
    clientCache: EdgeCache,
    serverCache: EdgeCache
): Set<String> {
    // Each party hashes its own set
    val clientHashed = computeHashedSet(clientSet, clientKey, clientCache)
    val serverHashed = computeHashedSet(serverSet, serverKey, serverCache)

    // Simulate exchange of hashed values and compute intersection on the client side
    // For demonstration we assume both parties use the same key; otherwise intersection would be empty
    // In a real protocol a double PRF would be applied; here we simply intersect the byte arrays
    val serverHashedSet = serverHashed.toMutableSet()
    val intersection = mutableSetOf<String>()
    for (elem in clientSet) {
        val hashed = clientCache.getOrCompute(elem, clientKey)
        if (hashed in serverHashedSet) {
            intersection.add(elem)
        }
    }
    return intersection
}