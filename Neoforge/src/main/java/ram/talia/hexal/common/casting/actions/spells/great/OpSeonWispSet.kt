package ram.talia.hexal.common.casting.actions.spells.great

import at.petrak.hexcasting.api.casting.ParticleSpray
import at.petrak.hexcasting.api.casting.RenderedSpell
import at.petrak.hexcasting.api.casting.castables.SpellAction
import at.petrak.hexcasting.api.casting.eval.CastingEnvironment
import at.petrak.hexcasting.api.casting.getEntity
import at.petrak.hexcasting.api.casting.iota.Iota
import at.petrak.hexcasting.api.casting.mishaps.MishapInvalidIota
import net.minecraft.server.level.ServerPlayer
import ram.talia.hexal.MoteConfig
import ram.talia.hexal.api.casting.mishaps.MishapOthersWisp
import ram.talia.hexal.api.casting.wisp.SeonBinding
import ram.talia.hexal.common.entities.BaseCastingWisp

object OpSeonWispSet : SpellAction {
    override val argc = 1

    override fun execute(args: List<Iota>, env: CastingEnvironment): SpellAction.Result {
        val wisp = args.getEntity(env.world, 0, argc) as? BaseCastingWisp
            ?: throw MishapInvalidIota.ofType(args[0], 0, "wisp")
        val caster = env.castingEntity as? ServerPlayer ?: throw MishapOthersWisp(wisp.caster)
        if (wisp.caster != caster) throw MishapOthersWisp(wisp.caster)

        return SpellAction.Result(Bind(wisp), MoteConfig.seonWispSetCost,
            listOf(ParticleSpray.burst(wisp.position(), 1.0)))
    }

    private data class Bind(val wisp: BaseCastingWisp) : RenderedSpell {
        override fun cast(env: CastingEnvironment) {
            (env.castingEntity as? ServerPlayer)?.let { SeonBinding.bind(it, wisp) }
        }
    }
}
