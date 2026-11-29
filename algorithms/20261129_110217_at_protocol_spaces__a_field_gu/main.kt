package main

import core.SpaceTree
import kotlin.system.exitProcess

fun runTests() {
    val tree = SpaceTree()

    // Test adding root-level spaces
    check(tree.addSpace("home"))
    check(tree.addSpace("about"))
    check(!tree.addSpace("home")) // duplicate

    // Test adding nested spaces
    check(tree.addSpace("home/room1"))
    check(tree.addSpace("home/room2"))
    check(tree.addSpace("home/room1/subroom"))
    check(!tree.addSpace("home/room3/subroom")) // parent missing

    // Test findSpace
    check(tree.findSpace("home")?.name == "home")
    check(tree.findSpace("home/room1")?.name == "room1")
    check(tree.findSpace("home/room1/subroom")?.name == "subroom")
    check(tree.findSpace("nonexistent") == null)

    // Test listChildren
    val rootChildren = tree.listChildren("")
    check(rootChildren == listOf("about", "home"))
    val homeChildren = tree.listChildren("home")
    check(homeChildren == listOf("room1", "room2"))
    val room1Children = tree.listChildren("home/room1")
    check(room1Children == listOf("subroom"))
    check(tree.listChildren("nonexistent").isEmpty())

    // Test getDepth
    check(tree.getDepth("") == 0)
    check(tree.getDepth("home") == 1)
    check(tree.getDepth("home/room1") == 2)
    check(tree.getDepth("home/room1/subroom") == 3)
    check(tree.getDepth("unknown") == null)

    // Test removal of leaf
    check(tree.removeSpace("home/room2"))
    check(tree.findSpace("home/room2") == null)
    check(tree.listChildren("home") == listOf("room1"))

    // Test removal of subtree
    check(tree.removeSpace("home/room1"))
    check(tree.findSpace("home/room1") == null)
    check(tree.findSpace("home/room1/subroom") == null)
    check(tree.listChildren("home").isEmpty())

    // Edge cases
    check(!tree.addSpace("")) // empty path not allowed
    check(!tree.removeSpace("")) // cannot remove root
    check(tree.addSpace("/leading/slash"))
    check(tree.findSpace("leading/slash")?.name == "slash")
    check(tree.addSpace("trailing/slash/"))
    check(tree.findSpace("trailing/slash")?.name == "slash")
    check(tree.addSpace("multiple///slashes"))
    check(tree.findSpace("multiple/slashes")?.name == "slashes")
}

fun main() {
    runTests()
    println("All tests passed")
    exitProcess(0)
}