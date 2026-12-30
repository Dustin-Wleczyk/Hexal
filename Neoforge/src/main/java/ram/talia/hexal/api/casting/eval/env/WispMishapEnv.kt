package ram.talia.hexal.api.casting.eval.env

import at.petrak.hexcasting.api.casting.eval.MishapEnvironment
import net.minecraft.server.level.ServerLevel
import net.minecraft.world.phys.Vec3
import ram.talia.hexal.common.entities.BaseCastingWisp

class WispMishapEnv(wisp: BaseCastingWisp, level: ServerLevel) : MishapEnvironment(level, wisp.caster) {
    // A failed cast destroys the wisp rather than applying player-body penalties.
    override fun yeetHeldItemsTowards(pos: Vec3) = Unit
    override fun dropHeldItems() = Unit
    override fun drown() = Unit
    override fun damage(healthProportion: Float) = Unit
    override fun removeXp(amount: Int) = Unit
    override fun blind(ticks: Int) = Unit
    override fun nauseate(ticks: Int) = Unit
}
