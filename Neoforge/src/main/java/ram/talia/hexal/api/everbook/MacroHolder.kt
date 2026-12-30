package ram.talia.hexal.api.everbook

import at.petrak.hexcasting.api.casting.iota.Iota
import at.petrak.hexcasting.api.casting.iota.IotaType
import at.petrak.hexcasting.api.casting.iota.ListIota
import at.petrak.hexcasting.api.casting.iota.PatternIota
import at.petrak.hexcasting.api.casting.math.HexPattern
import at.petrak.hexcasting.api.casting.math.HexSignature
import net.minecraft.server.level.ServerLevel

/** Resolves a macro using only the current book, with a bounded expansion and cycle detection. */
class MacroHolder(val everbook: Everbook) {
    private val selected = linkedSetOf<HexSignature>()
    private val compiled = mutableMapOf<HexSignature, List<Iota>?>()

    fun getMacro(key: HexPattern, level: ServerLevel): List<Iota>? =
        if (key.signature in selected) resolve(key.signature, linkedSetOf()) else null

    fun isMacro(key: HexPattern): Boolean = key.signature in selected

    fun setMacro(key: HexPattern) {
        selected.add(key.signature)
        recalcMacros()
    }

    fun deleteMacro(key: HexPattern) {
        selected.remove(key.signature)
        recalcMacros()
    }

    fun recalcMacros() = compiled.clear()
    internal fun keys(): List<HexSignature> = selected.sortedBy(HexSignature::toAnglesString)
    internal fun restore(keys: List<HexSignature>) {
        selected.clear()
        selected.addAll(keys)
        recalcMacros()
    }

    private fun resolve(key: HexSignature, path: MutableSet<HexSignature>): List<Iota>? {
        if (compiled.containsKey(key)) return compiled[key]
        if (path.size >= IotaType.MAX_SERIALIZATION_DEPTH || !path.add(key)) return null
        val result = try {
            expand(everbook.find(key) as? ListIota, path)
        } finally {
            path.remove(key)
        }
        compiled[key] = result
        return result
    }

    private fun expand(list: ListIota?, path: MutableSet<HexSignature>): List<Iota>? {
        if (list == null) return null
        val output = mutableListOf<Iota>()
        var size = 0
        for (instruction in list.list) {
            val signature = (instruction as? PatternIota)?.pattern?.signature
            val expanded = if (signature != null && signature in selected) {
                resolve(signature, path) ?: return null
            } else listOf(instruction)
            size += expanded.sumOf(Iota::size)
            if (size >= IotaType.MAX_SERIALIZATION_TOTAL) return null
            output.addAll(expanded)
        }
        return output.toList()
    }
}
