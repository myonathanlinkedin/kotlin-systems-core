import kotlin.math.*

fun interpolationSearch(arr: IntArray, key: Int): SearchResult {
    var low = 0
    var high = arr.size - 1
    var comparisons = 0

    while (low <= high && key >= arr[low] && key <= arr[high]) {
        // Guard against division by zero when all elements are equal
        if (arr[low] == arr[high]) {
            comparisons++
            if (arr[low] == key) {
                return SearchResult(low, comparisons)
            } else {
                break
            }
        }

        // Predict position using interpolation formula
        val pos = low + ((key - arr[low]).toLong() * (high - low) / (arr[high] - arr[low])).toInt()
        comparisons++

        // Ensure predicted position stays within current bounds
        val safePos = when {
            pos < low -> low
            pos > high -> high
            else -> pos
        }

        comparisons++
        when {
            arr[safePos] == key -> return SearchResult(safePos, comparisons)
            arr[safePos] < key -> low = safePos + 1
            else -> high = safePos - 1
        }
    }
    return SearchResult(-1, comparisons)
}
