package maxsat

data class Literal(val variable: Int, val isPositive: Boolean)

data class Clause(val literals: List<Literal>, val weight: Double)

data class Formula(val clauses: List<Clause>, val variableCount: Int)