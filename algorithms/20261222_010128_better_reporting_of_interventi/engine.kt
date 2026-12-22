import kotlin.math.*

val placeholderRegex = "\\{\\{(\\w+)\\}\\}".toRegex()

fun extractPlaceholders(template: String): Set<String> {
    return placeholderRegex.findAll(template).map { it.groupValues[1] }.toSet()
}

fun renderTemplate(template: String, values: Map<String, String>): String {
    val required = extractPlaceholders(template)
    val missing = required.filter { it !in values.keys }
    check(missing.isEmpty()) { "Missing values for placeholders: ${missing.joinToString(", ")}" }
    return placeholderRegex.replace(template) { matchResult ->
        val key = matchResult.groupValues[1]
        // values[key] is guaranteed to exist because of the check above
        values[key]!!
    }
}
