package ram.talia.hexal.common.lib.hex

import at.petrak.hexcasting.api.casting.ActionRegistryEntry
import at.petrak.hexcasting.api.casting.castables.Action
import at.petrak.hexcasting.api.casting.math.HexDir
import at.petrak.hexcasting.api.casting.math.HexPattern
import net.neoforged.neoforge.registries.DeferredRegister
import ram.talia.hexal.common.casting.actions.spells.motes.*

object MoteActions {
    fun register(actions: DeferredRegister<ActionRegistryEntry>) {
        fun register(id: String, pattern: HexPattern, action: Action) {
            actions.register(id) { -> ActionRegistryEntry(pattern, action) }
        }
        register("mote/storage/bind", HexPattern.fromAngleString("qaqwqaqwqaq", HexDir.NORTH_WEST), OpBindStorage(false))
        register("mote/storage/bind/temp", HexPattern.fromAngleString("edewedewede", HexDir.NORTH_EAST), OpBindStorage(true))
        register("mote/contained_type/get", HexPattern.fromAngleString("dwqqqqqwddww", HexDir.NORTH_EAST), OpGetContainedItemTypes)
        register("mote/contained/get", HexPattern.fromAngleString("aweeeeewaaww", HexDir.SOUTH_EAST), OpGetContainedMotes)
        register("mote/storage/remaining_capacity/get", HexPattern.fromAngleString("awedqdewa", HexDir.SOUTH_EAST), OpGetStorageRemainingCapacity)
        register("mote/storage/contains", HexPattern.fromAngleString("dwqaeaqwd", HexDir.NORTH_EAST), OpStorageContains)
        register("mote/make", HexPattern.fromAngleString("eaqa", HexDir.WEST), OpMakeMote)
        register("mote/return", HexPattern.fromAngleString("qded", HexDir.EAST), OpReturnMote)
        register("mote/combinable", HexPattern.fromAngleString("dedqeaqa", HexDir.SOUTH_WEST), OpMotesCombinable)
        register("mote/split", HexPattern.fromAngleString("eaqaaw", HexDir.EAST), OpSplitMote)
        register("mote/storage/get", HexPattern.fromAngleString("qqqqqaw", HexDir.SOUTH_WEST), OpGetMoteStorage)
        register("mote/storage/set", HexPattern.fromAngleString("eeeeedw", HexDir.SOUTH_EAST), OpSetMoteStorage)
        register("mote/craft", HexPattern.fromAngleString("wwawdedwawdewwdwaqawdwwedwawdedwaww", HexDir.SOUTH_EAST), OpCraftMote)
        register("mote/craft/preview", HexPattern.fromAngleString("wwdwaqawdwaqwwawdedwawwqawdwaqawdww", HexDir.NORTH_EAST), OpCraftMotePreview)
        register("mote/trade/get", HexPattern.fromAngleString("awdedwaawwqded", HexDir.SOUTH_EAST), OpGetItemTrades)
        register("mote/trade", HexPattern.fromAngleString("awdedwaeqded", HexDir.NORTH_WEST), OpTradeMote)
        register("mote/use_on", HexPattern.fromAngleString("qqqwqqqqaa", HexDir.EAST), OpUseMoteOn)
        register("mote/villager/level/get", HexPattern.fromAngleString("qqwdedwqqaww", HexDir.NORTH_WEST), OpGetVillagerLevel)
    }
}
