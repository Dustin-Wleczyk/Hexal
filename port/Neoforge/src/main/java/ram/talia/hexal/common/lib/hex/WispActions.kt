package ram.talia.hexal.common.lib.hex

import at.petrak.hexcasting.api.casting.ActionRegistryEntry
import at.petrak.hexcasting.api.casting.castables.Action
import at.petrak.hexcasting.api.casting.math.HexDir
import at.petrak.hexcasting.api.casting.math.HexPattern
import at.petrak.hexcasting.common.casting.actions.selectors.OpGetEntityAt
import at.petrak.hexcasting.common.casting.actions.selectors.OpGetEntitiesBy
import net.neoforged.neoforge.registries.DeferredRegister
import ram.talia.hexal.common.entities.BaseWisp
import ram.talia.hexal.common.casting.actions.spells.great.OpConsumeWisp
import ram.talia.hexal.common.casting.actions.spells.great.OpSeonWispSet
import ram.talia.hexal.common.casting.actions.spells.wisp.*
import ram.talia.hexal.common.entities.WispTrigger
import ram.talia.hexal.common.casting.actions.spells.link.OpTransferAllowed
import ram.talia.hexal.common.casting.actions.spells.link.OpTransferAllowedOthers

object WispActions {
    fun register(actions: DeferredRegister<ActionRegistryEntry>) {
        fun register(id: String, pattern: HexPattern, action: Action) {
            actions.register(id) { -> ActionRegistryEntry(pattern, action) }
        }
        register("wisp/summon/projectile", HexPattern.fromAngleString("aqaeqeeeee", HexDir.NORTH_WEST), OpSummonWisp(false))
        register("wisp/summon/ticking", HexPattern.fromAngleString("aqaweewaqawee", HexDir.NORTH_WEST), OpSummonWisp(true))
        register("wisp/self", HexPattern.fromAngleString("dedwqqwdedwqqaw", HexDir.NORTH_EAST), OpWispSelf)
        register("wisp/media", HexPattern.fromAngleString("aqaweewaqaweedw", HexDir.NORTH_WEST), OpWispMedia)
        register("wisp/hex", HexPattern.fromAngleString("aweewaqaweewaawww", HexDir.SOUTH_EAST), OpWispHex)
        register("wisp/owner", HexPattern.fromAngleString("dwqqwdedwqqwddwww", HexDir.SOUTH_WEST), OpWispOwner)
        register("wisp/move/target/set", HexPattern.fromAngleString("awqwawqaw", HexDir.WEST), OpMoveTargetSet)
        register("wisp/move/target/get", HexPattern.fromAngleString("ewdwewdew", HexDir.EAST), OpMoveTargetGet)
        register("wisp/move/speed/set", HexPattern.fromAngleString("aeawqqqae", HexDir.WEST), OpMoveSpeedSet)
        register("wisp/move/speed/get", HexPattern.fromAngleString("eeewdqdee", HexDir.EAST), OpMoveSpeedGet)
        register("wisp/transfer/allow", HexPattern.fromAngleString("qqqqqewwqeeeee", HexDir.NORTH_WEST), OpTransferAllowed(true))
        register("wisp/transfer/disallow", HexPattern.fromAngleString("qqqqqeqdeddweqqqqq", HexDir.NORTH_WEST), OpTransferAllowed(false))
        register("wisp/transfer/others/allow", HexPattern.fromAngleString("eeeeeqwweqqqqq", HexDir.SOUTH_WEST), OpTransferAllowedOthers(true))
        register("wisp/transfer/others/disallow", HexPattern.fromAngleString("eeeeeqeaqaawqeeeee", HexDir.SOUTH_WEST), OpTransferAllowedOthers(false))
        register("get_entity/wisp", HexPattern.fromAngleString("qqwdedwqqdaqaaww", HexDir.SOUTH_EAST), OpGetEntityAt { it is BaseWisp })
        register("zone_entity/wisp", HexPattern.fromAngleString("qqwdedwqqwdeddww", HexDir.SOUTH_EAST), OpGetEntitiesBy({ it is BaseWisp }, false))
        register("zone_entity/not_wisp", HexPattern.fromAngleString("eewaqaweewaqaaww", HexDir.NORTH_EAST), OpGetEntitiesBy({ it is BaseWisp }, true))
        register("wisp/trigger/tick", HexPattern.fromAngleString("aqawded", HexDir.NORTH_WEST), OpWispSetTrigger(WispTrigger.Kind.TICK))
        register("wisp/trigger/comm", HexPattern.fromAngleString("aqqqqqwdeddw", HexDir.EAST), OpWispSetTrigger(WispTrigger.Kind.COMM))
        register("wisp/consume", HexPattern.fromAngleString("wawqwawwwewwwewwwawqwawwwewwwewdeaweewaqaweewaawwww", HexDir.NORTH_WEST), OpConsumeWisp)
        register("wisp/seon/set", HexPattern.fromAngleString("aqweewqaeaqweewqaqwww", HexDir.SOUTH_WEST), OpSeonWispSet)
        register("wisp/seon/get", HexPattern.fromAngleString("daqweewqaeaqweewqaqwwww", HexDir.EAST), OpSeonWispGet)
        register("wisp/trigger/move", HexPattern.fromAngleString("eqwawqwaqww", HexDir.EAST), OpWispSetTrigger(WispTrigger.Kind.MOVE))
    }
}
