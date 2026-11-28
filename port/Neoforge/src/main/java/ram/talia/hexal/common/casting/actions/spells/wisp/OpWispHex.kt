package ram.talia.hexal.common.casting.actions.spells.wisp

import at.petrak.hexcasting.api.casting.*
import at.petrak.hexcasting.api.casting.castables.ConstMediaAction
import at.petrak.hexcasting.api.casting.eval.CastingEnvironment
import at.petrak.hexcasting.api.casting.iota.Iota
import at.petrak.hexcasting.api.casting.mishaps.MishapInvalidIota
import net.minecraft.server.level.ServerPlayer
import ram.talia.hexal.api.linkable.LinkableRegistry
import ram.talia.hexal.api.casting.mishaps.MishapOthersWisp
import ram.talia.hexal.common.entities.BaseCastingWisp
import ram.talia.hexal.api.linkable.PlayerLinkstore

object OpWispHex : ConstMediaAction {
	override val argc = 1

	override fun execute(args: List<Iota>, env: CastingEnvironment): List<Iota> {
		val wisp = args.getEntity(env.world, 0, argc)

		if (wisp !is BaseCastingWisp)
			throw MishapInvalidIota.ofType(args[0], 0, "wisp")

		val linkThis = LinkableRegistry.linkableFromCastingEnvironment(env)
		if (!(wisp.caster == env.castingEntity ||
				wisp.whiteListContains(linkThis) ||
				(linkThis as? BaseCastingWisp)?.caster?.let { wisp.whiteListContains(PlayerLinkstore(it)) } == true))
			throw MishapOthersWisp(wisp.caster)

		return wisp.program.asActionResult
	}
}
