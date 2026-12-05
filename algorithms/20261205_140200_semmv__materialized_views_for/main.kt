package main

import core.SemanticEngine
import core.TripleFact
import core.Pattern
import kotlin.system.exitProcess

fun testExactMatchView() {
    val engine = SemanticEngine()
    val f1 = TripleFact("Alice", "knows", "Bob")
    val f2 = TripleFact("Bob", "knows", "Charlie")
    engine.addFact(f1)
    engine.addFact(f2)

    val view = engine.registerView(Pattern("Alice", "knows", "Bob"))
    check(view.results.size == 1) { "Exact match view should contain one fact" }
    check(view.results.contains(f1)) { "Exact match view missing expected fact" }

    // Add a non‑matching fact, view must stay unchanged
    val f3 = TripleFact("Alice", "likes", "Bob")
    engine.addFact(f3)
    check(view.results.size == 1) { "Exact match view changed after unrelated addition" }
}

fun testWildcardView() {
    val engine = SemanticEngine()
    val f1 = TripleFact("Alice", "knows", "Bob")
    val f2 = TripleFact("Bob", "knows", "Charlie")
    val f3 = TripleFact("Alice", "likes", "Dave")
    engine.addFact(f1)
    engine.addFact(f2)
    engine.addFact(f3)

    // Pattern with wildcard predicate
    val view = engine.registerView(Pattern("Alice", null, null))
    check(view.results.size == 2) { "Wildcard view should have two facts for subject Alice" }
    check(view.results.containsAll(listOf(f1, f3))) { "Wildcard view missing expected facts" }

    // Incremental addition that matches the view
    val f4 = TripleFact("Alice", "hates", "Eve")
    engine.addFact(f4)
    check(view.results.size == 3) { "Wildcard view not updated after matching addition" }
    check(view.results.contains(f4)) { "Wildcard view missing newly added fact" }

    // Removal
    engine.removeFact(f1)
    check(view.results.size == 2) { "Wildcard view not updated after removal" }
    check(!view.results.contains(f1)) { "Wildcard view still contains removed fact" }
}

fun testMultipleViews() {
    val engine = SemanticEngine()
    val f1 = TripleFact("A", "p", "1")
    val f2 = TripleFact("B", "p", "2")
    val f3 = TripleFact("A", "q", "3")
    engine.addFact(f1)
    engine.addFact(f2)
    engine.addFact(f3)

    val viewAllP = engine.registerView(Pattern(null, "p", null))
    val viewSubjectA = engine.registerView(Pattern("A", null, null))

    check(viewAllP.results.size == 2) { "View for predicate p should have two facts" }
    check(viewSubjectA.results.size == 2) { "View for subject A should have two facts" }

    // Add a fact that matches both views
    val f4 = TripleFact("A", "p", "4")
    engine.addFact(f4)
    check(viewAllP.results.size == 3) { "Predicate view not updated correctly" }
    check(viewSubjectA.results.size == 3) { "Subject view not updated correctly" }

    // Remove a fact that matches only one view
    engine.removeFact(f2)
    check(viewAllP.results.size == 2) { "Predicate view not updated after removal" }
    check(viewSubjectA.results.size == 3) { "Subject view incorrectly changed after unrelated removal" }
}

fun testIdempotentOperations() {
    val engine = SemanticEngine()
    val f = TripleFact("X", "rel", "Y")
    engine.addFact(f)
    engine.addFact(f) // duplicate addition should be ignored
    check(engine.baseFacts.size == 1) { "Duplicate fact added to base set" }

    val view = engine.registerView(Pattern(null, null, null))
    check(view.results.size == 1) { "View should contain only one instance of the fact" }

    engine.removeFact(f)
    engine.removeFact(f) // duplicate removal should be ignored
    check(engine.baseFacts.isEmpty()) { "Fact not removed correctly" }
    check(view.results.isEmpty()) { "View not cleared after fact removal" }
}

fun runAllTests() {
    testExactMatchView()
    testWildcardView()
    testMultipleViews()
    testIdempotentOperations()
    println("All tests passed.")
}

fun main() {
    runAllTests()
    // Exit cleanly
    exitProcess(0)
}