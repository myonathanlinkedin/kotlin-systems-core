import kotlin.math.*

fun main() {
    // Test Simplex Solver
    val obj = doubleArrayOf(3.0, 5.0)
    val cons = listOf(
        Constraint(doubleArrayOf(1.0, 0.0), 4.0),
        Constraint(doubleArrayOf(0.0, 2.0), 12.0),
        Constraint(doubleArrayOf(3.0, 2.0), 18.0)
    )
    val problem = Problem(obj, cons, true)
    val simplex = SimplexSolver()
    val (optVal, optSol) = simplex.solve(problem)
    check(abs(optVal - 36.0) < 1e-6) { "Simplex optimal value incorrect" }
    check(abs(optSol[0] - 4.0) < 1e-6) { "Simplex solution x1 incorrect" }
    check(abs(optSol[1] - 6.0) < 1e-6) { "Simplex solution x2 incorrect" }

    // Production Planning Case Study
    val prodObj = doubleArrayOf(20.0, 30.0) // profit per unit for A and B
    val prodCons = listOf(
        Constraint(doubleArrayOf(2.0, 3.0), 100.0), // Resource R1
        Constraint(doubleArrayOf(1.0, 2.0), 80.0),  // Resource R2
        Constraint(doubleArrayOf(1.0, 0.0), 40.0),  // Demand A
        Constraint(doubleArrayOf(0.0, 1.0), 30.0)   // Demand B
    )
    val prodProblem = Problem(prodObj, prodCons, true)
    val ilp = ILPSolver()
    val (prodVal, prodSol) = ilp.solve(prodProblem)
    check(abs(prodVal - 1000.0) < 1e-6) { "ILP optimal value incorrect" }
    check(prodSol[0] == 20.0) { "ILP solution x1 incorrect" }
    check(prodSol[1] == 20.0) { "ILP solution x2 incorrect" }

    println("All tests passed.")
}
