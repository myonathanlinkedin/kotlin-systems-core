package main

fun main() {
    // Unit test 1: simple non‑overlapping objects
    val objects1 = listOf(
        ObjectSpec(id = 1, memory = 2, dma = 3),
        ObjectSpec(id = 2, memory = 3, dma = 2),
        ObjectSpec(id = 3, memory = 5, dma = 5)
    )
    val allocator = Allocator()
    val result1 = allocator.computeParetoFrontier(objects1, capacity = 5, bandwidth = 5)

    // Expected Pareto frontier:
    // - {} -> (0,0)
    // - {1} -> (2,3)
    // - {2} -> (3,2)
    // - {1,2} -> (5,5)
    check(result1.size == 4) { "Test1: Expected 4 allocations, got ${result1.size}" }
    val expectedSets1 = setOf(
        emptySet<Int>(),
        setOf(1),
        setOf(2),
        setOf(1, 2)
    )
    for (alloc in result1) {
        check(alloc.allocatedIds in expectedSets1) {
            "Test1: Unexpected allocation ${alloc.allocatedIds}"
        }
        check(alloc.totalMemory <= 5 && alloc.totalDma <= 5) {
            "Test1: Allocation exceeds constraints: $alloc"
        }
    }

    // Unit test 2: dominance pruning
    val objects2 = listOf(
        ObjectSpec(id = 1, memory = 4, dma = 1),
        ObjectSpec(id = 2, memory = 1, dma = 4),
        ObjectSpec(id = 3, memory = 2, dma = 2)
    )
    val result2 = allocator.computeParetoFrontier(objects2, capacity = 5, bandwidth = 5)

    // Manually enumerated feasible allocations:
    // {} -> (0,0)
    // {1} -> (4,1)
    // {2} -> (1,4)
    // {3} -> (2,2)
    // {1,3} -> (6,3) exceeds capacity
    // {2,3} -> (3,6) exceeds bandwidth
    // {1,2} -> (5,5)
    // {1,2,3} -> (7,7) exceeds both
    // Pareto optimal among feasible: {}, {3}, {1}, {2}, {1,2}
    check(result2.size == 5) { "Test2: Expected 5 allocations, got ${result2.size}" }
    val expectedSets2 = setOf(
        emptySet<Int>(),
        setOf(3),
        setOf(1),
        setOf(2),
        setOf(1, 2)
    )
    for (alloc in result2) {
        check(alloc.allocatedIds in expectedSets2) {
            "Test2: Unexpected allocation ${alloc.allocatedIds}"
        }
        check(alloc.totalMemory <= 5 && alloc.totalDma <= 5) {
            "Test2: Allocation exceeds constraints: $alloc"
        }
    }

    // Unit test 3: edge case – zero capacity and bandwidth
    val objects3 = listOf(
        ObjectSpec(id = 1, memory = 1, dma = 1)
    )
    val result3 = allocator.computeParetoFrontier(objects3, capacity = 0, bandwidth = 0)
    check(result3.size == 1) { "Test3: Expected only empty allocation, got ${result3.size}" }
    val onlyAlloc3 = result3[0]
    check(onlyAlloc3.allocatedIds.isEmpty()) { "Test3: Expected empty set, got ${onlyAlloc3.allocatedIds}" }
    check(onlyAlloc3.totalMemory == 0 && onlyAlloc3.totalDma == 0) {
        "Test3: Expected zero resources, got ${onlyAlloc3.totalMemory}, ${onlyAlloc3.totalDma}"
    }

    // Unit test 4: larger random set (deterministic)
    val objects4 = listOf(
        ObjectSpec(id = 1, memory = 3, dma = 1),
        ObjectSpec(id = 2, memory = 2, dma = 2),
        ObjectSpec(id = 3, memory = 1, dma = 3),
        ObjectSpec(id = 4, memory = 4, dma = 4)
    )
    val result4 = allocator.computeParetoFrontier(objects4, capacity = 6, bandwidth = 6)
    // Verify that every allocation respects constraints and is non‑dominated
    for (alloc in result4) {
        check(alloc.totalMemory <= 6 && alloc.totalDma <= 6) {
            "Test4: Allocation exceeds constraints: $alloc"
        }
        // Ensure no other allocation in the result dominates this one
        for (other in result4) {
            if (other === alloc) continue
            val dominates = other.totalMemory <= alloc.totalMemory &&
                    other.totalDma <= alloc.totalDma &&
                    (other.totalMemory < alloc.totalMemory || other.totalDma < alloc.totalDma)
            check(!dominates) {
                "Test4: Allocation $alloc is dominated by $other"
            }
        }
    }

    // Demo output
    println("All unit tests passed. Sample Pareto frontier for test4:")
    for (alloc in result4) {
        println("Objects ${alloc.allocatedIds} -> Memory=${alloc.totalMemory}, DMA=${alloc.totalDma}")
    }
}