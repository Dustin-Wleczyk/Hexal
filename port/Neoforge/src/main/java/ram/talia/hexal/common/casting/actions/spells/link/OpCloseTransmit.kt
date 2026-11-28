package ram.talia.hexal.common.casting.actions.spells.link

import at.petrak.hexcasting.api.casting.castables.ConstMediaAction
import at.petrak.hexcasting.api.casting.eval.CastingEnvironment
import at.petrak.hexcasting.api.casting.iota.Iota
import ram.talia.hexal.api.caster
import ram.talia.hexal.api.linkable.PlayerLinkstore

object OpCloseTransmit : ConstMediaAction {
    override val argc = 0

    override fun execute(args: List<Iota>, env: CastingEnvironment): List<Iota> {
        env.caster?.let { PlayerLinkstore(it).closeTransmission() }
        return emptyList()
    }
}
