package ram.talia.hexal.common.casting.actions.spells.gates

import at.petrak.hexcasting.api.casting.asActionResult
import at.petrak.hexcasting.api.casting.castables.ConstMediaAction
import at.petrak.hexcasting.api.casting.eval.CastingEnvironment
import at.petrak.hexcasting.api.casting.getEntity
import at.petrak.hexcasting.api.casting.iota.Iota
import ram.talia.hexal.api.getGate
import ram.talia.hexal.api.gates.GateSavedData

object OpGetMarkedGate : ConstMediaAction {
    override val argc = 2

    override fun execute(args: List<Iota>, env: CastingEnvironment): List<Iota> {
        val gate = args.getGate(0, argc)
        val entity = args.getEntity(env.world, 1, argc)
        return GateSavedData.get(env.world).contains(gate.gateIndex, entity).asActionResult
    }
}
