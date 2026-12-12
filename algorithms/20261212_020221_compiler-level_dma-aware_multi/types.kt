package main

data class ObjectSpec(
    val id: Int,
    val memory: Int,   // required SPM memory units
    val dma: Int       // required DMA transfer size units
)

data class AllocationResult(
    val allocatedIds: Set<Int>,
    val totalMemory: Int,
    val totalDma: Int
)