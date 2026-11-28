package ram.talia.hexal.common.lib.hex

import at.petrak.hexcasting.api.casting.ActionRegistryEntry
import at.petrak.hexcasting.api.casting.castables.Action
import at.petrak.hexcasting.api.casting.math.HexDir
import at.petrak.hexcasting.api.casting.math.HexPattern
import net.neoforged.neoforge.registries.DeferredRegister
import ram.talia.hexal.common.casting.actions.spells.gates.*

object GateActions {
    fun register(actions: DeferredRegister<ActionRegistryEntry>) {
        fun register(id: String, pattern: HexPattern, action: Action) {
            actions.register(id) { -> ActionRegistryEntry(pattern, action) }
        }
        register("gate/mark", HexPattern.fromAngleString("qaqeede", HexDir.WEST), OpMarkGate)
        register("gate/unmark", HexPattern.fromAngleString("edeqqaq", HexDir.EAST), OpUnmarkGate)
        register("gate/mark/get", HexPattern.fromAngleString("edwwdeeede", HexDir.EAST), OpGetMarkedGate)
        register("gate/close", HexPattern.fromAngleString("qqqwwqqqwqqawdedw", HexDir.WEST), OpCloseGate)
        register("gate/closeable", HexPattern.fromAngleString("qqqwwqqqwqaqdde", HexDir.WEST), OpCloseable)
        register("gate/make", HexPattern.fromAngleString("qwqwqwqwqwqqeaeaeaeaeae", HexDir.WEST), OpMakeGate)
    }
}
