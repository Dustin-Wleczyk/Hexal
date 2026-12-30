package ram.talia.hexal.common.casting.actions.spells.link

import at.petrak.hexcasting.api.casting.castables.ConstMediaAction
import at.petrak.hexcasting.api.casting.eval.CastingEnvironment
import at.petrak.hexcasting.api.casting.eval.env.PlayerBasedCastEnv
import at.petrak.hexcasting.api.casting.getPositiveIntUnder
import at.petrak.hexcasting.api.casting.iota.Iota
import ram.talia.hexal.api.casting.mishaps.MishapNoLinked
import ram.talia.hexal.api.casting.mishaps.MishapNonPlayer
import ram.talia.hexal.api.caster
import ram.talia.hexal.api.linkable.PlayerLinkstore

object OpOpenTransmit : ConstMediaAction {
    override val argc = 1

    override fun execute(args: List<Iota>, env: CastingEnvironment): List<Iota> {
        if (env !is PlayerBasedCastEnv) throw MishapNonPlayer()
        val player = PlayerLinkstore(env.caster ?: throw MishapNonPlayer())
        if (player.numLinked() == 0) throw MishapNoLinked(player)
        player.openTransmission(args.getPositiveIntUnder(0, player.numLinked(), argc))
        return emptyList()
    }
}
