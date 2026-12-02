import kotlin.math.*

data class Constraint(
    val coefficients: DoubleArray,
    val rhs: Double,
    val type: ConstraintType = ConstraintType.LEQ
)

enum class ConstraintType { LEQ, GEQ, EQ }

data class Problem(
    val objective: DoubleArray,
    val constraints: List<Constraint>,
    val isMaximize: Boolean = true
)

class SimplexSolver {
    private val epsilon = 1e-9

    fun solve(problem: Problem): Pair<Double, DoubleArray> {
        val n = problem.objective.size
        val m = problem.constraints.size
        val tableauRows = m + 1
        val tableauCols = n + m + 1
        val tableau = Array(tableauRows) { DoubleArray(tableauCols) }

        // Fill constraint rows
        for (i in 0 until m) {
            val coeffs = problem.constraints[i].coefficients
            for (j in 0 until n) tableau[i][j] = coeffs[j]
            // Slack variable
            tableau[i][n + i] = 1.0
            tableau[i][tableauCols - 1] = problem.constraints[i].rhs
        }

        // Objective row
        for (j in 0 until n) {
            tableau[m][j] = if (problem.isMaximize) -problem.objective[j] else problem.objective[j]
        }

        val basis = IntArray(m) { n + it }

        while (true) {
            // Find entering variable
            var entering = -1
            var mostNegative = 0.0
            for (j in 0 until n + m) {
                val coeff = tableau[m][j]
                if (coeff < mostNegative - epsilon) {
                    mostNegative = coeff
                    entering = j
                }
            }
            if (entering == -1) break // optimal

            // Find leaving variable
            var leaving = -1
            var minRatio = Double.POSITIVE_INFINITY
            for (i in 0 until m) {
                val coeff = tableau[i][entering]
                if (coeff > epsilon) {
                    val ratio = tableau[i][tableauCols - 1] / coeff
                    if (ratio < minRatio - epsilon) {
                        minRatio = ratio
                        leaving = i
                    }
                }
            }
            if (leaving == -1) throw IllegalStateException("Unbounded solution")

            // Pivot
            pivot(tableau, basis, leaving, entering)
        }

        val solution = DoubleArray(n)
        for (i in 0 until m) {
            if (basis[i] < n) {
                solution[basis[i]] = tableau[i][tableauCols - 1]
            }
        }
        val optimalValue = if (problem.isMaximize) tableau[m][tableauCols - 1] else -tableau[m][tableauCols - 1]
        return Pair(optimalValue, solution)
    }

    private fun pivot(
        tableau: Array<DoubleArray>,
        basis: IntArray,
        pivotRow: Int,
        pivotCol: Int
    ) {
        val m = tableau.size - 1
        val n = tableau[0].size - 1
        val pivotElement = tableau[pivotRow][pivotCol]
        for (j in 0 until n) tableau[pivotRow][j] /= pivotElement
        tableau[pivotRow][n] /= pivotElement

        for (i in 0 until m) {
            if (i != pivotRow) {
                val factor = tableau[i][pivotCol]
                for (j in 0 until n) tableau[i][j] -= factor * tableau[pivotRow][j]
                tableau[i][n] -= factor * tableau[pivotRow][n]
            }
        }
        basis[pivotRow] = pivotCol
    }
}

class ILPSolver {
    private val simplex = SimplexSolver()
    private var bestValue = Double.NEGATIVE_INFINITY
    private var bestSolution: DoubleArray? = null
    private val epsilon = 1e-9

    fun solve(problem: Problem): Pair<Double, DoubleArray> {
        bestValue = Double.NEGATIVE_INFINITY
        bestSolution = null
        branch(problem.constraints, problem.objective, problem.isMaximize)
        if (bestSolution == null) throw IllegalStateException("No feasible integer solution found")
        return Pair(bestValue, bestSolution!!)
    }

    private fun branch(
        constraints: List<Constraint>,
        objective: DoubleArray,
        isMaximize: Boolean
    ) {
        val lpProblem = Problem(objective, constraints, isMaximize)
        val (value, solution) = try {
            simplex.solve(lpProblem)
        } catch (e: IllegalStateException) {
            return // infeasible or unbounded
        }

        if (value <= bestValue + epsilon) return // prune

        // Check integrality
        var fractionalIndex = -1
        for (i in solution.indices) {
            if (abs(solution[i] - solution[i].roundToInt()) > epsilon) {
                fractionalIndex = i
                break
            }
        }

        if (fractionalIndex == -1) {
            // Integer solution found
            if (value > bestValue + epsilon) {
                bestValue = value
                bestSolution = solution
            }
            return
        }

        val floorVal = floor(solution[fractionalIndex]).toInt()
        val ceilVal = ceil(solution[fractionalIndex]).toInt()

        // Branch: var <= floor
        val coeffFloor = DoubleArray(solution.size) { 0.0 }
        coeffFloor[fractionalIndex] = 1.0
        val consFloor = Constraint(coeffFloor, floorVal.toDouble(), ConstraintType.LEQ)
        val newConstraintsFloor = constraints + consFloor
        branch(newConstraintsFloor, objective, isMaximize)

        // Branch: var >= ceil
        val coeffCeil = DoubleArray(solution.size) { 0.0 }
        coeffCeil[fractionalIndex] = -1.0
        val consCeil = Constraint(coeffCeil, -ceilVal.toDouble(), ConstraintType.LEQ)
        val newConstraintsCeil = constraints + consCeil
        branch(newConstraintsCeil, objective, isMaximize)
    }
}
