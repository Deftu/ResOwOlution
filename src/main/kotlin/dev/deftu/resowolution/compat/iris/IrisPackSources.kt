package dev.deftu.resowolution.compat.iris

//? if >=1.21 {
import net.irisshaders.iris.shaderpack.include.AbsolutePackPath
import net.irisshaders.iris.shaderpack.include.FileNode
import net.irisshaders.iris.shaderpack.include.IncludeGraph

object IrisPackSources {
    private const val INCLUDE = "#include"

    @JvmStatic
    fun read(graph: IncludeGraph): PackSources {
        val nodes = graph.nodes
        val includes = nodes.mapValues { (path, node) -> includes(path, node) }
        val included = includes.values.flatMapTo(HashSet()) { it }
        val programs = HashMap<String, MutableSet<String>>()
        for (path in nodes.keys) {
            if (path in included) continue
            val used = HashSet<AbsolutePackPath>()
            collectIncludes(includes, path, used)
            programs.getOrPut(programName(path), ::HashSet) += used.map { it.pathString }
        }

        return PackSources(programs, nodes.entries.associate { (path, node) -> path.pathString to node.lines })
    }

    private fun programName(path: AbsolutePackPath) = path.pathString.removePrefix("/").substringBeforeLast('.')

    // FileNode.getIncludes returns a different type since Iris 1.12, so calling it would break on one side or the other.
    private fun includes(path: AbsolutePackPath, node: FileNode): List<AbsolutePackPath> {
        val directory = path.parent().orElse(null) ?: return emptyList()
        return node.lines.mapNotNull { line ->
            val trimmed = line.trim()
            if (!trimmed.startsWith(INCLUDE)) return@mapNotNull null
            directory.resolve(trimmed.removePrefix(INCLUDE).trim().removeSurrounding("\""))
        }
    }

    private fun collectIncludes(includes: Map<AbsolutePackPath, List<AbsolutePackPath>>, path: AbsolutePackPath, used: MutableSet<AbsolutePackPath>) {
        for (include in includes[path] ?: return) {
            if (used.add(include)) collectIncludes(includes, include, used)
        }
    }
}
//?}
