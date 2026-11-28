package ram.talia.hexal.common.casting.actions.spells.wisp

import at.petrak.hexcasting.api.casting.ParticleSpray
import at.petrak.hexcasting.api.casting.RenderedSpell
import at.petrak.hexcasting.api.casting.castables.SpellAction
import at.petrak.hexcasting.api.casting.eval.CastingEnvironment
import at.petrak.hexcasting.api.casting.eval.vm.CastingImage
import at.petrak.hexcasting.api.casting.getList
import at.petrak.hexcasting.api.casting.getPositiveDouble
import at.petrak.hexcasting.api.casting.getVec3
import at.petrak.hexcasting.api.casting.iota.Iota
import at.petrak.hexcasting.api.misc.MediaConstants
import at.petrak.hexcasting.common.lib.hex.HexImageComponents
import net.minecraft.server.level.ServerPlayer
import net.minecraft.world.entity.EntitySpawnReason
import net.minecraft.world.phys.Vec3
import ram.talia.hexal.HexalNative
import ram.talia.hexal.MoteConfig
import ram.talia.hexal.api.casting.eval.env.WispCastEnv
import ram.talia.hexal.api.casting.mishaps.MishapExcessiveReproduction
import ram.talia.hexal.api.casting.mishaps.MishapNeedsCaster

class OpSummonWisp(private val ticking: Boolean) : SpellAction {
    override val argc = if (ticking) 3 else 4

    override fun execute(args: List<Iota>, env: CastingEnvironment): SpellAction.Result =
        executeWithImage(args, env, CastingImage())

    override fun executeWithImage(args: List<Iota>, env: CastingEnvironment, image: CastingImage): SpellAction.Result {
        val caster = env.castingEntity as? ServerPlayer ?: throw MishapNeedsCaster()
        if (env is WispCastEnv && env.wisp.summonedChildThisCast) throw MishapExcessiveReproduction(env.wisp)
        val program = args.getList(0, argc).toList()
        val pos = args.getVec3(1, argc)
        env.assertVecInRange(pos)
        val velocity = if (ticking) Vec3.ZERO else args.getVec3(2, argc)
        val fuel = (args.getPositiveDouble(argc - 1, argc) * MediaConstants.DUST_UNIT).toLong()
        val price = if (ticking) MoteConfig.wispSummonTicking else
            maxOf((MoteConfig.wispSummonProjectile * velocity.lengthSqr()).toLong(), MoteConfig.wispSummonProjectileMin)
        val cost = price + fuel.coerceAtMost(Long.MAX_VALUE - price)
        val ravenmind = image.getComponent(HexImageComponents.RAVENMIND.get())
        return SpellAction.Result(Spell(caster, ticking, program, pos, velocity, fuel, ravenmind), cost,
            listOf(ParticleSpray.burst(pos, 1.5), ParticleSpray.cloud(pos, 0.5)))
    }

    private data class Spell(
        val caster: ServerPlayer, val ticking: Boolean, val program: List<Iota>, val pos: Vec3,
        val velocity: Vec3, val fuel: Long, val ravenmind: Iota?
    ) : RenderedSpell {
        override fun cast(env: CastingEnvironment) {
            val entity = (if (ticking) HexalNative.TICKING_WISP.get().create(env.world, EntitySpawnReason.MOB_SUMMONED)
                else HexalNative.PROJECTILE_WISP.get().create(env.world, EntitySpawnReason.MOB_SUMMONED)) ?: return
            entity.setPos(pos)
            entity.deltaMovement = velocity
            entity.initialize(caster, fuel, env.pigment, program, ravenmind)
            if (env.world.addFreshEntity(entity) && env is WispCastEnv) env.wisp.summonedChildThisCast = true
            // The upstream debugger adapter remains outside the active source set pending compatible Core.
        }
    }
}
