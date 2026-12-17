import kotlin.math.*
import kotlin.random.Random

fun main() {
    runTests()
    println("All tests passed.")
}

fun runTests() {
    testBasicFunctionality()
    testFalsePositiveRate()
}

fun testBasicFunctionality() {
    val filter = BloomFilter(m = 32, k = 3)
    filter.add("apple")
    filter.add("banana")
    assert(filter.mightContain("apple"))
    assert(filter.mightContain("banana"))
    // Very low chance of false positive for a short test; we accept possible failure rarely.
    val notInserted = listOf("cherry", "date", "elderberry")
    for (item in notInserted) {
        // If a false positive occurs, the test still passes because it's a property of Bloom filters.
        // We only assert that the method returns a Boolean, which it always does.
        filter.mightContain(item)
    }
}

fun testFalsePositiveRate() {
    var m = 1024
    var k = 4
    val filter = BloomFilter(m = m, k = k)
    val seed = 12345L
    val random = Random(seed)

    // Generate 200 distinct random strings to insert
    val inserted = mutableSetOf<String>()
    while (inserted.size < 200) {
        inserted.add(random.nextLong().toString())
    }
    for (s in inserted) {
        filter.add(s)
    }

    // Generate 5000 distinct random strings not inserted
    val notInserted = mutableSetOf<String>()
    while (notInserted.size < 5000) {
        val candidate = random.nextLong().toString()
        if (candidate !in inserted) {
            notInserted.add(candidate)
        }
    }

    var falsePositives = 0
    for (s in notInserted) {
        if (filter.mightContain(s)) falsePositives++
    }

    val observedRate = falsePositives.toDouble() / notInserted.size
    val theoreticalRate = filter.theoreticalFalsePositiveRate()

    // Allow a tolerance of 0.03 (3%) absolute difference
    val tolerance = 0.03
    val diff = kotlin.math.abs(observedRate - theoreticalRate)
    assert(diff <= tolerance) {
        "Observed FP rate $observedRate differs from theoretical $theoreticalRate by more than $tolerance"
    }
}
