package com.example.core.dsa

/**
 * Undirected adjacency-list graph for non-sensitive public-source OSINT indicator linking.
 * Add edge: O(1). BFS shortest path: O(V + E).
 */
class OsintGraph {
    private val nodes: HashMap<String, OsintNode> = HashMap()
    private val adjacency: HashMap<String, MutableList<OsintEdge>> = HashMap()

    fun load(nodeList: List<OsintNode>, edgeList: List<OsintEdge>) {
        nodes.clear()
        adjacency.clear()
        nodeList.forEach { addNode(it) }
        edgeList.forEach { addEdge(it) }
    }

    fun addNode(node: OsintNode) {
        nodes[node.id] = node
        adjacency.getOrPut(node.id) { mutableListOf() }
    }

    fun addEdge(edge: OsintEdge) {
        if (!nodes.containsKey(edge.fromId) || !nodes.containsKey(edge.toId)) return
        val forwardList = adjacency.getOrPut(edge.fromId) { mutableListOf() }
        if (forwardList.none { it.toId == edge.toId && it.relation == edge.relation }) {
            forwardList.add(edge)
        }
        val reverseList = adjacency.getOrPut(edge.toId) { mutableListOf() }
        val revEdge = OsintEdge(edge.toId, edge.fromId, edge.relation, edge.sourceType)
        if (reverseList.none { it.toId == revEdge.toId && it.relation == revEdge.relation }) {
            reverseList.add(revEdge)
        }
    }

    fun getNodes(): List<OsintNode> = nodes.values.toList()

    fun getUniqueEdges(): List<OsintEdge> {
        val seen = HashSet<String>()
        val result = mutableListOf<OsintEdge>()
        adjacency.values.flatten().forEach { edge ->
            val key = if (edge.fromId < edge.toId) {
                "${edge.fromId}|${edge.toId}|${edge.relation}"
            } else {
                "${edge.toId}|${edge.fromId}|${edge.relation}"
            }
            if (seen.add(key)) {
                result.add(edge)
            }
        }
        return result
    }

    fun getNeighbors(nodeId: String): List<OsintEdge> = adjacency[nodeId].orEmpty().toList()

    /**
     * Breadth-first search (BFS) shortest path between two public OSINT nodes.
     * Complexity: O(V + E) time, O(V) space.
     */
    fun findShortestPath(startId: String, targetId: String): List<String> {
        if (!nodes.containsKey(startId) || !nodes.containsKey(targetId)) return emptyList()
        if (startId == targetId) return listOf(startId)

        val queue: ArrayDeque<String> = ArrayDeque()
        val visited = HashSet<String>()
        val parent = HashMap<String, String>()

        queue.addLast(startId)
        visited.add(startId)

        while (queue.isNotEmpty()) {
            val current = queue.removeFirst()
            for (edge in adjacency[current].orEmpty()) {
                if (visited.add(edge.toId)) {
                    parent[edge.toId] = current
                    if (edge.toId == targetId) {
                        val path = mutableListOf<String>()
                        var step: String? = targetId
                        while (step != null) {
                            path.add(step)
                            step = parent[step]
                        }
                        return path.reversed()
                    }
                    queue.addLast(edge.toId)
                }
            }
        }
        return emptyList()
    }

    fun clear() {
        nodes.clear()
        adjacency.clear()
    }
}
