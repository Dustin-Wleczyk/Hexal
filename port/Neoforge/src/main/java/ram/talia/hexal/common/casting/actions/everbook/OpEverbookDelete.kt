package ram.talia.hexal.common.casting.actions.everbook

import at.petrak.hexcasting.api.casting.castables.ConstMediaAction
import at.petrak.hexcasting.api.casting.eval.CastingEnvironment
import at.petrak.hexcasting.api.casting.getPattern
import at.petrak.hexcasting.api.casting.iota.Iota
import ram.talia.hexal.common.network.MsgSetEverbookS2C
import ram.talia.hexal.api.everbook.EverbookSavedData

object OpEverbookDelete : ConstMediaAction {
    override val argc = 1

    override fun execute(args: List<Iota>, env: CastingEnvironment): List<Iota> {
        val key = args.getPattern(0, argc)

        val player = EverbookActions.player(env)
        val updated = EverbookSavedData.get(env.world).edit(player.uuid) { it.removeIota(key) }
        MsgSetEverbookS2C.send(player, updated)

        return listOf()
    }
}
