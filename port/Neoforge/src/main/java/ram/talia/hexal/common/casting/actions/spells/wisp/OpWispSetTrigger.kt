package ram.talia.hexal.common.casting.actions.spells.wisp

import at.petrak.hexcasting.api.casting.castables.ConstMediaAction
import at.petrak.hexcasting.api.casting.eval.CastingEnvironment
import at.petrak.hexcasting.api.casting.getLong
import at.petrak.hexcasting.api.casting.iota.Iota
import ram.talia.hexal.api.casting.eval.env.WispCastEnv
import ram.talia.hexal.api.casting.mishaps.MishapNoWisp
import ram.talia.hexal.common.entities.WispTrigger

class OpWispSetTrigger(private val kind: WispTrigger.Kind) : ConstMediaAction {
    override val argc = if (kind == WispTrigger.Kind.TICK) 1 else 0

    override fun execute(args: List<Iota>, env: CastingEnvironment): List<Iota> {
        val wisp = (env as? WispCastEnv)?.wisp ?: throw MishapNoWisp()
        val tick = if (argc == 1) env.world.gameTime + args.getLong(0, argc) else 0
        wisp.setTrigger(WispTrigger(kind, tick))
        return emptyList()
    }
}
