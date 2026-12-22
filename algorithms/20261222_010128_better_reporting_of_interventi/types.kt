import kotlin.math.*

data class InterventionTemplate(
    val id: String,
    val rawTemplate: String
) {
    fun render(values: Map<String, String>): String {
        return renderTemplate(rawTemplate, values)
    }

    fun replicate(newId: String): InterventionTemplate {
        return InterventionTemplate(newId, rawTemplate)
    }
}
