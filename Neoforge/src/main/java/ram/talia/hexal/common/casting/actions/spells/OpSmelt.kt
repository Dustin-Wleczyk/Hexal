package ram.talia.hexal.common.casting.actions.spells

import at.petrak.hexcasting.api.casting.ParticleSpray
import at.petrak.hexcasting.api.casting.RenderedSpell
import at.petrak.hexcasting.api.casting.castables.SpellAction
import at.petrak.hexcasting.api.casting.eval.CastingEnvironment
import at.petrak.hexcasting.api.casting.iota.EntityIota
import at.petrak.hexcasting.api.casting.iota.Iota
import at.petrak.hexcasting.api.casting.iota.Vec3Iota
import at.petrak.hexcasting.api.casting.mishaps.MishapInvalidIota
import at.petrak.hexcasting.forge.casting.SpellPermissions
import net.minecraft.core.BlockPos
import net.minecraft.world.entity.item.ItemEntity
import net.minecraft.world.item.BlockItem
import net.minecraft.world.item.Item
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.crafting.RecipeType
import net.minecraft.world.item.crafting.SingleRecipeInput
import net.minecraft.world.phys.Vec3
import ram.talia.hexal.MoteConfig
import ram.talia.hexal.api.caster
import ram.talia.hexal.api.casting.iota.MoteIota

object OpSmelt : SpellAction {
    override val argc = 1

    override fun execute(args: List<Iota>, env: CastingEnvironment): SpellAction.Result {
        val target = when (val value = args[0]) {
            is Vec3Iota -> BlockTarget(BlockPos.containing(value.vec3).also(env::assertPosInRangeForEditing))
            is EntityIota -> (value.getEntity(env.world) as? ItemEntity)
                ?.takeUnless { it.isRemoved || it.item.isEmpty }
                ?.also(env::assertEntityInRange)?.let(::EntityTarget)
            is MoteIota -> value.selfOrNull()?.let(::MoteTarget)
            else -> null
        } ?: throw MishapInvalidIota.ofType(args[0], 0, "blockitementityitem")
        val cost = boundedProduct(MoteConfig.smeltCost, target.count)
        val particles = target.position?.let { listOf(ParticleSpray.burst(it, 1.0)) } ?: emptyList()
        return SpellAction.Result(target, cost, particles)
    }

    private sealed interface Target : RenderedSpell {
        val count: Long
        val position: Vec3?
    }

    private data class BlockTarget(val pos: BlockPos) : Target {
        override val count = 1L
        override val position get() = Vec3.atCenterOf(pos)

        override fun cast(env: CastingEnvironment) {
            val world = env.world
            val state = world.getBlockState(pos)
            if (!env.canEditBlockAt(pos) || !SpellPermissions.isBreakingAllowed(world, pos, state, env.caster)) return
            val result = smelt(state.block.asItem(), env) ?: return
            val block = result.item as? BlockItem
            if (block != null && !SpellPermissions.isPlacingAllowed(world, pos, result, env.caster)) return
            val drops = drop(env, position, result, result.count - if (block == null) 0 else 1) ?: return
            val changed = if (block != null) {
                world.setBlockAndUpdate(pos, block.block.defaultBlockState())
            } else {
                world.destroyBlock(pos, false, env.caster)
            }
            if (!changed) drops.forEach(ItemEntity::discard)
        }
    }

    private data class EntityTarget(val entity: ItemEntity) : Target {
        private val input = entity.item.copy()
        override val count = input.count.toLong()
        override val position get() = entity.position()

        override fun cast(env: CastingEnvironment) {
            if (entity.isRemoved || !env.isEntityInRange(entity)) return
            if (!ItemStack.matches(entity.item, input)) return
            val result = smelt(input.item, env) ?: return
            if (drop(env, position, result, input.count * result.count) == null) return
            entity.discard()
        }
    }

    private data class MoteTarget(val mote: MoteIota) : Target {
        override val count = mote.count
        override val position: Vec3? = null

        override fun cast(env: CastingEnvironment) {
            val live = mote.selfOrNull() ?: return
            if (live.count != count) return
            val result = smelt(live.item, env) ?: return
            live.templateOff(result, boundedProduct(count, result.count.toLong()))
        }
    }

    private fun smelt(item: Item, env: CastingEnvironment): ItemStack? {
        val stack = item.defaultInstance
        if (stack.isEmpty) return null
        val input = SingleRecipeInput(stack)
        return env.world.recipeAccess().getRecipeFor(RecipeType.SMELTING, input, env.world)
            .orElse(null)?.value()?.assemble(input)?.takeUnless { it.isEmpty }
    }

    private fun boundedProduct(left: Long, right: Long): Long =
        if (right != 0L && left > Long.MAX_VALUE / right) Long.MAX_VALUE else left * right

    private fun drop(env: CastingEnvironment, pos: Vec3, result: ItemStack, amount: Int): List<ItemEntity>? {
        val spawned = mutableListOf<ItemEntity>()
        var remaining = amount
        while (remaining > 0) {
            val count = minOf(remaining, result.maxStackSize)
            val entity = ItemEntity(env.world, pos.x, pos.y, pos.z, result.copyWithCount(count))
            if (!env.world.addFreshEntity(entity)) {
                spawned.forEach(ItemEntity::discard)
                return null
            }
            spawned.add(entity)
            remaining -= count
        }
        return spawned
    }
}
