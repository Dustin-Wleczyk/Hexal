package ram.talia.hexal.common.lib.hex

import at.petrak.hexcasting.api.casting.ActionRegistryEntry
import at.petrak.hexcasting.api.casting.castables.Action
import at.petrak.hexcasting.api.casting.math.HexDir
import at.petrak.hexcasting.api.casting.math.HexPattern
import net.neoforged.neoforge.registries.DeferredRegister
import ram.talia.hexal.common.casting.actions.spells.link.*

object LinkActions {
    @JvmField
    val CLOSE_TRANSMISSION: HexPattern = HexPattern.fromAngleString("ewaqawe", HexDir.EAST)

    fun register(actions: DeferredRegister<ActionRegistryEntry>) {
        fun register(id: String, pattern: HexPattern, action: Action) {
            actions.register(id) { -> ActionRegistryEntry(pattern, action) }
        }
        register("link", HexPattern.fromAngleString("eaqaaeqqqqqaweaqaaw", HexDir.EAST), OpLink)
        register("link/others", HexPattern.fromAngleString("eqqqqqawqeeeeedww", HexDir.EAST), OpLinkOthers)
        register("link/unlink", HexPattern.fromAngleString("qdeddqeeeeedwqdeddw", HexDir.WEST), OpUnlink)
        register("link/unlink/others", HexPattern.fromAngleString("qeeeeedweqqqqqaww", HexDir.WEST), OpUnlinkOthers)
        register("link/get", HexPattern.fromAngleString("eqqqqqaww", HexDir.EAST), OpGetLinked)
        register("link/get_index", HexPattern.fromAngleString("aeqqqqqawwd", HexDir.SOUTH_WEST), OpGetLinkedIndex)
        register("link/num", HexPattern.fromAngleString("qeeeeedww", HexDir.WEST), OpNumLinked)
        register("link/comm/send", HexPattern.fromAngleString("qqqqqwdeddw", HexDir.NORTH_WEST), OpSendIota)
        register("link/comm/read", HexPattern.fromAngleString("weeeeew", HexDir.NORTH_EAST), OpReadReceivedIota)
        register("link/comm/num", HexPattern.fromAngleString("aweeeeewaa", HexDir.SOUTH_EAST), OpNumReceivedIota)
        register("link/comm/clear", HexPattern.fromAngleString("aweeeeewa", HexDir.SOUTH_EAST), OpClearReceivedIotas)
        register("link/comm/open_transmit", HexPattern.fromAngleString("qwdedwq", HexDir.WEST), OpOpenTransmit)
        register("link/comm/close_transmit", CLOSE_TRANSMISSION, OpCloseTransmit)
    }
}
