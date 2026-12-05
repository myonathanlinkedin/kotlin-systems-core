package core

import kotlin.math.*

data class TripleFact(val subject: String, val predicate: String, val obj: String)

data class Pattern(val subject: String?, val predicate: String?, val obj: String?) {
    fun matches(fact: TripleFact): Boolean {
        if (subject != null && subject != fact.subject) return false
        if (predicate != null && predicate != fact.predicate) return false
        if (obj != null && obj != fact.obj) return false
        return true
    }
}

data class MaterializedView(val pattern: Pattern, val results: MutableSet<TripleFact> = mutableSetOf())

class SemanticEngine {
    val baseFacts: MutableSet<TripleFact> = mutableSetOf()
    val views: MutableList<MaterializedView> = mutableListOf()

    fun addFact(fact: TripleFact) {
        // Idempotent addition
        if (baseFacts.add(fact)) {
            // Update all views that match this fact
            for (view in views) {
                if (view.pattern.matches(fact)) {
                    view.results.add(fact)
                }
            }
        }
    }

    fun removeFact(fact: TripleFact) {
        if (baseFacts.remove(fact)) {
            for (view in views) {
                if (view.pattern.matches(fact)) {
                    view.results.remove(fact)
                }
            }
        }
    }

    fun registerView(pattern: Pattern): MaterializedView {
        val view = MaterializedView(pattern)
        // Compute initial result set
        for (fact in baseFacts) {
            if (pattern.matches(fact)) {
                view.results.add(fact)
            }
        }
        views.add(view)
        return view
    }

    fun queryView(view: MaterializedView): Set<TripleFact> = view.results.toSet()
}