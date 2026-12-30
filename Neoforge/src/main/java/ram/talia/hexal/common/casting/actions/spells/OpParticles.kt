package ram.talia.hexal.common.casting.actions.spells

import at.petrak.hexcasting.api.casting.RenderedSpell
import at.petrak.hexcasting.api.casting.castables.SpellAction
import at.petrak.hexcasting.api.casting.eval.CastingEnvironment
import at.petrak.hexcasting.api.casting.iota.Iota
import at.petrak.hexcasting.api.casting.iota.ListIota
import at.petrak.hexcasting.api.casting.iota.Vec3Iota
import at.petrak.hexcasting.api.casting.mishaps.MishapBadLocation
import at.petrak.hexcasting.api.casting.mishaps.MishapInvalidIota
import net.minecraft.world.phys.Vec3
import ram.talia.hexal.MoteConfig
import ram.talia.hexal.common.network.MsgSpellParticlesS2C

object OpParticles : SpellAction {
    override val argc = 1

    override fun execute(args: List<Iota>, env: CastingEnvironment): SpellAction.Result {
        val input = args[0]
        val points = when (input) {
            is Vec3Iota -> listOf(input.vec3)
            is ListIota -> input.list.map { (it as? Vec3Iota)?.vec3
                ?: throw MishapInvalidIota.ofType(input, 0, "veclist") }
            else -> throw MishapInvalidIota.ofType(input, 0, "veclist")
        }

        points.forEach(env::assertVecInRange)
        for (i in points.indices) {
            for (j in i + 1 until points.size) {
                if (points[i].distanceToSqr(points[j]) > 32.0 * 32.0) throw MishapBadLocation(points[j])
            }
        }

        return SpellAction.Result(Spell(points, input is Vec3Iota), MoteConfig.particlesCost * points.size, emptyList())
    }

    private data class Spell(val points: List<Vec3>, val single: Boolean) : RenderedSpell {
        override fun cast(env: CastingEnvironment) {
            val origin = points.firstOrNull() ?: return
            val message = MsgSpellParticlesS2C(points, single, env.pigment)
            message.sendNear(env.world, origin)
        }
    }
}
