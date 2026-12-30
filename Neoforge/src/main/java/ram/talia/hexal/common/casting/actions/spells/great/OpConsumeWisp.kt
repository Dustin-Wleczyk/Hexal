package ram.talia.hexal.common.casting.actions.spells.great

import at.petrak.hexcasting.api.casting.ParticleSpray
import at.petrak.hexcasting.api.casting.RenderedSpell
import at.petrak.hexcasting.api.casting.castables.SpellAction
import at.petrak.hexcasting.api.casting.eval.CastingEnvironment
import at.petrak.hexcasting.api.casting.eval.CastingEnvironmentComponent
import at.petrak.hexcasting.api.casting.getEntity
import at.petrak.hexcasting.api.casting.iota.Iota
import at.petrak.hexcasting.api.casting.mishaps.MishapInvalidIota
import net.minecraft.server.level.ServerPlayer
import ram.talia.hexal.MoteConfig
import ram.talia.hexal.api.casting.eval.env.WispCastEnv
import ram.talia.hexal.api.linkable.PlayerLinkstore
import ram.talia.hexal.common.entities.BaseCastingWisp
import ram.talia.hexal.common.entities.BaseWisp
import kotlin.math.ln

object OpConsumeWisp : SpellAction {
    override val argc = 1

    override fun execute(args: List<Iota>, env: CastingEnvironment): SpellAction.Result {
        val target = args.getEntity(env.world, 0, argc) as? BaseWisp
            ?: throw MishapInvalidIota.ofType(args[0], 0, "consumable_entity")
        env.assertEntityInRange(target)
        val consumer = (env as? WispCastEnv)?.wisp
        val owner = (env.castingEntity as? ServerPlayer)?.let(::PlayerLinkstore)
        val resists = target is BaseCastingWisp && target.caster != env.castingEntity &&
            (consumer == null || !target.whiteListContains(consumer)) &&
            (owner == null || !target.whiteListContains(owner))
        val cost = when {
            resists -> (MoteConfig.consumeWispOthersCostPerMedia * target.media).toLong()
            consumer == target -> 0
            else -> MoteConfig.consumeWispOwnCost
        }
        return SpellAction.Result(Consume(target), cost,
            listOf(ParticleSpray.burst(target.position(), 1.0, (ln(10.0) * 14 * ln(target.media / 10.0 + 1)).toInt())))
    }

    private data class Consume(val target: BaseWisp) : RenderedSpell {
        override fun cast(env: CastingEnvironment) {
            if (target.isRemoved) return
            val available = target.media.coerceAtLeast(0)
            val recovered = available - available / 20 - if (available % 20 == 0L) 0 else 1
            if (env is WispCastEnv) {
                if (env.wisp != target) env.wisp.media += recovered.coerceAtMost(Long.MAX_VALUE - env.wisp.media)
            } else {
                val hook = env.getExtension(ExtractMediaHook.KEY)
                if (hook == null) env.addExtension(ExtractMediaHook(recovered))
                else hook.consumedMedia += recovered.coerceAtMost(Long.MAX_VALUE - hook.consumedMedia)
            }
            target.discard()
        }
    }

    private class ExtractMediaHook(var consumedMedia: Long) : CastingEnvironmentComponent.ExtractMedia.Pre {
        override fun onExtractMedia(cost: Long, simulate: Boolean): Long {
            val amount = minOf(cost, consumedMedia)
            if (!simulate) consumedMedia -= amount
            return cost - amount
        }

        override fun getKey() = KEY

        companion object {
            val KEY = object : CastingEnvironmentComponent.Key<ExtractMediaHook> {}
        }
    }
}
