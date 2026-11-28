package ram.talia.hexal.common.casting.actions.spells.great

import at.petrak.hexcasting.api.casting.ParticleSpray
import at.petrak.hexcasting.api.casting.RenderedSpell
import at.petrak.hexcasting.api.casting.castables.SpellAction
import at.petrak.hexcasting.api.casting.eval.CastingEnvironment
import at.petrak.hexcasting.api.casting.eval.vm.CastingImage
import at.petrak.hexcasting.api.casting.getBlockPos
import at.petrak.hexcasting.api.casting.iota.Iota
import net.minecraft.core.BlockPos
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.world.level.block.entity.BlockEntity
import net.minecraft.world.level.block.entity.BlockEntityType
import net.minecraft.world.phys.Vec3
import ram.talia.hexal.HexalNative
import ram.talia.hexal.MoteConfig

object OpTick : SpellAction {
    override val argc = 1

    override fun execute(args: List<Iota>, env: CastingEnvironment): SpellAction.Result =
        executeWithImage(args, env, CastingImage())

    override fun executeWithImage(args: List<Iota>, env: CastingEnvironment, image: CastingImage): SpellAction.Result {
        val pos = args.getBlockPos(0, argc)
        val center = Vec3.atCenterOf(pos)
        env.assertVecInRange(center)
        val timesTicked = image.getComponent(HexalNative.TIMES_TICKED.get())?.get(pos.toShortString()) ?: 0
        val cost = MoteConfig.tickConstantCost + MoteConfig.tickCostPerTicked * timesTicked
        return SpellAction.Result(Spell(pos, timesTicked), cost, listOf(ParticleSpray.cloud(center, 1.0, 5)))
    }

    private data class Spell(val pos: BlockPos, val timesTicked: Int) : RenderedSpell {
        override fun cast(env: CastingEnvironment) {
            val world = env.world
            val state = world.getBlockState(pos)
            if (!MoteConfig.isAccelerateAllowed(BuiltInRegistries.BLOCK.getKey(state.block))) return

            val entity = world.getBlockEntity(pos)
            if (entity != null) {
                @Suppress("UNCHECKED_CAST")
                val ticker = entity.blockState.getTicker(world, entity.type as BlockEntityType<BlockEntity>)
                ticker?.tick(world, pos, entity.blockState, entity)
            } else if (state.isRandomlyTicking && world.random.nextInt(MoteConfig.tickRandomTickIProb) == 0) {
                state.randomTick(world, pos, world.random)
            }
        }

        override fun cast(env: CastingEnvironment, image: CastingImage): CastingImage {
            val type = HexalNative.TIMES_TICKED.get()
            val counts = image.getComponent(type).orEmpty()
            val next = if (timesTicked == Int.MAX_VALUE) timesTicked else timesTicked + 1
            cast(env)
            return image.withComponent(type, counts + (pos.toShortString() to next))
        }
    }
}
