package ram.talia.hexal.common.lib.hex

import at.petrak.hexcasting.api.casting.ActionRegistryEntry
import at.petrak.hexcasting.api.casting.castables.Action
import at.petrak.hexcasting.api.casting.math.HexDir
import at.petrak.hexcasting.api.casting.math.HexPattern
import net.neoforged.neoforge.registries.DeferredRegister
import ram.talia.hexal.common.casting.actions.OpCurrentTick
import ram.talia.hexal.common.casting.actions.OpFactorial
import ram.talia.hexal.common.casting.actions.OpGetArmour
import ram.talia.hexal.common.casting.actions.OpGetBreath
import ram.talia.hexal.common.casting.actions.OpGetHealth
import ram.talia.hexal.common.casting.actions.OpGetLightLevel
import ram.talia.hexal.common.casting.actions.OpGetToughness
import ram.talia.hexal.common.casting.actions.OpRunningOp
import ram.talia.hexal.common.casting.actions.spells.OpFallingBlock
import ram.talia.hexal.common.casting.actions.spells.OpFreeze
import ram.talia.hexal.common.casting.actions.spells.OpParticles
import ram.talia.hexal.common.casting.actions.spells.OpPlaceType
import ram.talia.hexal.common.casting.actions.spells.OpSmelt
import ram.talia.hexal.common.casting.actions.spells.great.OpTick

object UtilityActions {
    fun register(actions: DeferredRegister<ActionRegistryEntry>) {
        fun register(id: String, angles: String, direction: HexDir, action: Action) {
            actions.register(id) { -> ActionRegistryEntry(HexPattern.fromAngleString(angles, direction), action) }
        }
        register("tick", "wwwdwdwwwawqqeqwqqwqeqwqq", HexDir.SOUTH_EAST, OpTick)
        register("current_tick", "ddwaa", HexDir.NORTH_WEST, OpCurrentTick)
        register("breath", "aqawdwaqawd", HexDir.NORTH_WEST, OpGetBreath)
        register("health", "aqwawqa", HexDir.NORTH_WEST, OpGetHealth)
        register("armour", "wqqqqw", HexDir.NORTH_WEST, OpGetArmour)
        register("toughness", "aeqqqqea", HexDir.EAST, OpGetToughness)
        register("light_level", "qedqde", HexDir.NORTH_EAST, OpGetLightLevel)
        register("falling_block", "wqwawqwqwqwqwqw", HexDir.EAST, OpFallingBlock)
        register("particles", "eqqqqa", HexDir.NORTH_EAST, OpParticles)
        register("freeze", "weeeweedada", HexDir.WEST, OpFreeze)
        register("smelt", "wqqqwqqadad", HexDir.EAST, OpSmelt)
        register("place_type", "eeeeedeeeee", HexDir.WEST, OpPlaceType)
        register("factorial", "wawdedwaw", HexDir.SOUTH_EAST, OpFactorial)
        register("running/sum", "aea", HexDir.WEST, OpRunningOp.SUM)
        register("running/mul", "qaawaaq", HexDir.NORTH_EAST, OpRunningOp.PRODUCT)
    }
}
