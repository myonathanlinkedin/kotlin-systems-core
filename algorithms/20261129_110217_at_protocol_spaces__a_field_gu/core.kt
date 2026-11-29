package core

import kotlin.math.*

data class SpaceNode(
    var name: String,
    val children: MutableMap<String, SpaceNode> = mutableMapOf()
) {
    fun isRoot(): Boolean = name.isEmpty()
}

class SpaceTree {
    private val root = SpaceNode(name = "")

    private fun normalizePath(path: String): List<String> {
        return path.split('/')
            .filter { it.isNotEmpty() }
    }

    fun addSpace(path: String): Boolean {
        val parts = normalizePath(path)
        if (parts.isEmpty()) return false // cannot add root
        var current = root
        for (i in 0 until parts.size) {
            val part = parts[i]
            if (i == parts.size - 1) {
                // final segment: attempt to insert
                if (current.children.containsKey(part)) {
                    return false // already exists
                }
                current.children[part] = SpaceNode(name = part)
                return true
            } else {
                // traverse intermediate segment
                val next = current.children[part] ?: return false // parent missing
                current = next
            }
        }
        return false
    }

    fun removeSpace(path: String): Boolean {
        val parts = normalizePath(path)
        if (parts.isEmpty()) return false // cannot remove root
        var current = root
        var parent: SpaceNode? = null
        var keyInParent: String? = null
        for (part in parts) {
            val next = current.children[part] ?: return false
            parent = current
            keyInParent = part
            current = next
        }
        // remove from parent map
        parent?.children?.remove(keyInParent!!)
        return true
    }

    fun findSpace(path: String): SpaceNode? {
        val parts = normalizePath(path)
        var current = root
        for (part in parts) {
            val next = current.children[part] ?: return null
            current = next
        }
        return if (parts.isEmpty()) root else current
    }

    fun listChildren(path: String): List<String> {
        val node = findSpace(path) ?: return emptyList()
        return node.children.keys.sorted()
    }

    fun getDepth(path: String): Int? {
        val parts = normalizePath(path)
        var current = root
        var depth = 0
        for (part in parts) {
            val next = current.children[part] ?: return null
            current = next
            depth += 1
        }
        return depth
    }
}