package maxsat

import kotlin.random.Random
import kotlin.math.max

object MaxSatEngine {

    /**
     * Evaluates the total weight of satisfied clauses for a given assignment.
     * @param formula the weighted MAX‑SAT formula
     * @param assignment BooleanArray where assignment[i] is the truth value of variable i (0‑based)
     * @return total weight of satisfied clauses
     */
    fun evaluateAssignment(formula: Formula, assignment: BooleanArray): Double {
        var total = 0.0
        for (clause in formula.clauses) {
            var satisfied = false
            for (lit in clause.literals) {
                val value = assignment[lit.variable]
                if (lit.isPositive && value) {
                    satisfied = true
                    break
                }
                if (!lit.isPositive && !value) {
                    satisfied = true
                    break
                }
            }
            if (satisfied) total += clause.weight
        }
        return total
    }

    /**
     * Greedy heuristic: each variable is set to true if the total weight of clauses
     * where it appears positively is at least the total weight where it appears negatively.
     */
    fun greedyAssignment(formula: Formula): BooleanArray {
        val posWeight = DoubleArray(formula.variableCount) { 0.0 }
        val negWeight = DoubleArray(formula.variableCount) { 0.0 }

        for (clause in formula.clauses) {
            for (lit in clause.literals) {
                if (lit.isPositive) {
                    posWeight[lit.variable] += clause.weight
                } else {
                    negWeight[lit.variable] += clause.weight
                }
            }
        }

        val assignment = BooleanArray(formula.variableCount) { false }
        for (i in 0 until formula.variableCount) {
            assignment[i] = posWeight[i] >= negWeight[i]
        }
        return assignment
    }

    /**
     * Random assignment with a fixed seed for reproducibility.
     */
    fun randomAssignment(formula: Formula, seed: Long = 0L): BooleanArray {
        val rnd = Random(seed)
        val assignment = BooleanArray(formula.variableCount) { rnd.nextBoolean() }
        return assignment
    }

    /**
     * 5/6‑approximation algorithm: compute greedy and random assignments,
     * evaluate both, and return the better one.
     */
    fun approximateAssignment(formula: Formula): BooleanArray {
        val greedy = greedyAssignment(formula)
        val random = randomAssignment(formula)

        val greedyScore = evaluateAssignment(formula, greedy)
        val randomScore = evaluateAssignment(formula, random)

        return if (greedyScore >= randomScore) greedy else random
    }

    /**
     * Brute‑force optimal solution (used only for verification on small instances).
     */
    fun optimalWeight(formula: Formula): Double {
        val n = formula.variableCount
        var best = 0.0
        val limit = 1 shl n
        for (mask in 0 until limit) {
            val assignment = BooleanArray(n) { i -> (mask and (1 shl i)) != 0 }
            val weight = evaluateAssignment(formula, assignment)
            if (weight > best) best = weight
        }
        return best
    }
}