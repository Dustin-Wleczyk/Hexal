package ram.talia.hexal.common.casting.actions.spells

import at.petrak.hexcasting.api.casting.ParticleSpray
import at.petrak.hexcasting.api.casting.RenderedSpell
import at.petrak.hexcasting.api.casting.castables.SpellAction
import at.petrak.hexcasting.api.casting.eval.CastingEnvironment
import at.petrak.hexcasting.api.casting.getBlockPos
import at.petrak.hexcasting.api.casting.iota.Iota
import at.petrak.hexcasting.forge.casting.SpellPermissions
import net.minecraft.core.BlockPos
import net.minecraft.world.level.block.Blocks
import net.minecraft.world.level.block.LiquidBlock
import net.minecraft.world.level.material.Fluids
import net.minecraft.world.phys.Vec3
import ram.talia.hexal.MoteConfig
import ram.talia.hexal.api.caster
import ram.talia.hexal.common.recipe.FreezeRecipe

object OpFreeze : SpellAction {
    override val argc = 1

    override fun execute(args: List<Iota>, env: CastingEnvironment): SpellAction.Result {
        val pos = args.getBlockPos(0, argc)
        val center = Vec3.atCenterOf(pos)
        env.assertVecInRange(center)
        return SpellAction.Result(Spell(pos), MoteConfig.freezeCost, listOf(ParticleSpray.burst(center, 1.0)))
    }

    private data class Spell(val pos: BlockPos) : RenderedSpell {
        override fun cast(env: CastingEnvironment) {
            val world = env.world
            val state = world.getBlockState(pos)
            if (!env.canEditBlockAt(pos) || !SpellPermissions.isBreakingAllowed(world, pos, state, env.caster)) return

            val frozenFluid = if (state.block is LiquidBlock) {
                when (state.fluidState.type) {
                    Fluids.WATER -> Blocks.ICE
                    Fluids.LAVA -> Blocks.OBSIDIAN
                    Fluids.FLOWING_LAVA -> Blocks.COBBLESTONE
                    else -> null
                }
            } else null
            val result = frozenFluid?.defaultBlockState()
                ?: world.recipeAccess().recipeMap().byType(FreezeRecipe.TYPE.get())
                    .firstOrNull { it.value().matches(state) }?.value()?.apply(state)
                ?: return
            world.setBlockAndUpdate(pos, result)
        }
    }
}
