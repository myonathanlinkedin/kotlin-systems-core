import kotlin.math.*

fun main() {
    // Test 1: Simple substitution
    val tmpl1 = InterventionTemplate(
        id = "tmpl1",
        rawTemplate = "Apply {{action}} to {{target}}."
    )
    val result1 = tmpl1.render(mapOf("action" to "patch", "target" to "server"))
    check(result1 == "Apply patch to server.") { "Test 1 failed: $result1" }

    // Test 2: Repeated placeholders
    val tmpl2 = InterventionTemplate(
        id = "tmpl2",
        rawTemplate = "{{greeting}}, {{name}}! {{greeting}} again."
    )
    val result2 = tmpl2.render(mapOf("greeting" to "Hello", "name" to "Alice"))
    check(result2 == "Hello, Alice! Hello again.") { "Test 2 failed: $result2" }

    // Test 3: Missing placeholder should throw
    val tmpl3 = InterventionTemplate(
        id = "tmpl3",
        rawTemplate = "Start {{step}} then finish."
    )
    var caught = false
    try {
        tmpl3.render(mapOf("stage" to "initial"))
    } catch (e: IllegalArgumentException) {
        caught = true
        check(e.message?.contains("Missing values for placeholders: step") == true) {
            "Test 3 failed: unexpected message ${e.message}"
        }
    }
    check(caught) { "Test 3 failed: exception not thrown for missing placeholder" }

    // Test 4: Extra values are ignored
    val tmpl4 = InterventionTemplate(
        id = "tmpl4",
        rawTemplate = "Only {{needed}} matters."
    )
    val result4 = tmpl4.render(mapOf("needed" to "this", "unused" to "that"))
    check(result4 == "Only this matters.") { "Test 4 failed: $result4" }

    // Test 5: Empty template
    val tmpl5 = InterventionTemplate(
        id = "tmpl5",
        rawTemplate = ""
    )
    val result5 = tmpl5.render(emptyMap())
    check(result5.isEmpty()) { "Test 5 failed: expected empty string" }

    // Test 6: Replication creates independent copy with new id
    val tmpl6Original = InterventionTemplate(
        id = "original",
        rawTemplate = "Do {{task}}."
    )
    val tmpl6Copy = tmpl6Original.replicate("copy")
    check(tmpl6Copy.id == "copy") { "Test 6 failed: id not changed" }
    check(tmpl6Copy.rawTemplate == tmpl6Original.rawTemplate) { "Test 6 failed: template content altered" }
    val result6 = tmpl6Copy.render(mapOf("task" to "run"))
    check(result6 == "Do run.") { "Test 6 failed: rendering on copy failed" }

    // Test 7: Placeholder extraction utility
    val placeholders = extractPlaceholders("{{a}} plus {{b}} equals {{c}}")
    check(placeholders == setOf("a", "b", "c")) { "Test 7 failed: $placeholders" }

    // All tests passed
    println("All tests passed successfully.")
}
