package maxsat

import kotlin.random.Random
import kotlin.math.roundToInt

fun main() {
    // Simple deterministic edge‑case tests
    runEdgeCaseTests()
    // Randomized stress tests (small formulas, brute‑force verification)
    runRandomStressTests()
    println("All tests passed.")
}

fun runEdgeCaseTests() {
    // 1. Empty formula
    val emptyFormula = Formula(emptyList(), 0)
    val emptyAssign = MaxSatEngine.approximateAssignment(emptyFormula)
    assert(emptyAssign.isEmpty())
    assert(MaxSatEngine.evaluateAssignment(emptyFormula, emptyAssign) == 0.0)

    // 2. Single variable, single positive clause
    val clausePos = Clause(listOf(Literal(0, true)), 5.0)
    val formulaPos = Formula(listOf(clausePos), 1)
    val assignPos = MaxSatEngine.approximateAssignment(formulaPos)
    assert(assignPos[0]) // should be true
    assert(MaxSatEngine.evaluateAssignment(formulaPos, assignPos) == 5.0)

    // 3. Single variable, single negative clause
    val clauseNeg = Clause(listOf(Literal(0, false)), 3.0)
    val formulaNeg = Formula(listOf(clauseNeg), 1)
    val assignNeg = MaxSatEngine.approximateAssignment(formulaNeg)
    assert(!assignNeg[0]) // should be false
    assert(MaxSatEngine.evaluateAssignment(formulaNeg, assignNeg) == 3.0)

    // 4. Two variables, mixed clauses
    val clauses = listOf(
        Clause(listOf(Literal(0, true), Literal(1, false)), 4.0),
        Clause(listOf(Literal(0, false)), 2.0),
        Clause(listOf(Literal(1, true)), 1.0)
    )
    val formulaMixed = Formula(clauses, 2)
    val assignMixed = MaxSatEngine.approximateAssignment(formulaMixed)
    val weightMixed = MaxSatEngine.evaluateAssignment(formulaMixed, assignMixed)
    val optimalMixed = MaxSatEngine.optimalWeight(formulaMixed)
    assert(weightMixed >= (5.0 / 6.0) * optimalMixed - 1e-9)
}

fun runRandomStressTests() {
    val rnd = Random(42L)
    repeat(200) { testIdx ->
        var varCount = rnd.nextInt(1, 9) // up to 8 variables for brute‑force tractability
        var clauseCount = rnd.nextInt(1, 13) // up to 12 clauses
        val clauses = mutableListOf<Clause>()
        repeat(clauseCount) {
            val litCount = rnd.nextInt(1, 4) // 1 to 3 literals per clause
            val literals = mutableSetOf<Literal>()
            while (literals.size < litCount) {
                val v = rnd.nextInt(0, varCount)
                val sign = rnd.nextBoolean()
                literals.add(Literal(v, sign))
            }
            val weight = (rnd.nextInt(1, 11)).toDouble() // weight 1..10
            clauses.add(Clause(literals.toList(), weight))
        }
        val formula = Formula(clauses, varCount)

        val approxAssign = MaxSatEngine.approximateAssignment(formula)
        val approxWeight = MaxSatEngine.evaluateAssignment(formula, approxAssign)
        val optimalWeight = MaxSatEngine.optimalWeight(formula)

        // Allow a tiny epsilon for floating‑point rounding
        var ratio = approxWeight / optimalWeight
        assert(ratio + 1e-9 >= 5.0 / 6.0) {
            "Test $testIdx failed: ratio=${ratio.roundToInt()}, varCount=$varCount, clauseCount=$clauseCount, approx=$approxWeight, optimal=$optimalWeight"
        }
    }
}