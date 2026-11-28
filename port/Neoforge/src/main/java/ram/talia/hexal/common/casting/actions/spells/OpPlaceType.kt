package ram.talia.hexal.common.casting.actions.spells

import at.petrak.hexcasting.api.casting.ParticleSpray
import at.petrak.hexcasting.api.casting.RenderedSpell
import at.petrak.hexcasting.api.casting.castables.SpellAction
import at.petrak.hexcasting.api.casting.eval.CastingEnvironment
import at.petrak.hexcasting.api.casting.getBlockPos
import at.petrak.hexcasting.api.casting.iota.Iota
import at.petrak.hexcasting.api.casting.mishaps.MishapBadBlock
import at.petrak.hexcasting.api.casting.mishaps.MishapInvalidIota
import at.petrak.hexcasting.forge.casting.SpellPermissions
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.server.level.ServerPlayer
import net.minecraft.world.item.BlockItem
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items
import net.minecraft.world.item.context.BlockPlaceContext
import net.minecraft.world.item.context.UseOnContext
import net.minecraft.world.phys.BlockHitResult
import net.minecraft.world.phys.Vec3
import ram.talia.hexal.MoteConfig
import ram.talia.hexal.api.casting.iota.MoteIota
import ram.talia.moreiotas.api.casting.iota.ItemStackIota
import ram.talia.moreiotas.api.casting.iota.ItemTypeIota

object OpPlaceType : SpellAction {
    override val argc = 2

    override fun execute(args: List<Iota>, env: CastingEnvironment): SpellAction.Result {
        val target = args[0]
        val block = when (target) {
            is ItemTypeIota -> target.block
            is ItemStackIota -> (target.itemStack.item as? BlockItem)?.block
            is MoteIota -> (target.selfOrNull()?.record?.item as? BlockItem)?.block
            else -> null
        } ?: throw MishapInvalidIota.ofType(target, 1, "type.block.able")

        val pos = args.getBlockPos(1, argc)
        env.assertPosInRangeForEditing(pos)
        val sample = block.asItem().defaultInstance.takeUnless { it.isEmpty } ?: Items.COBBLESTONE.defaultInstance
        if (!env.world.getBlockState(pos).canBeReplaced(context(env, pos, sample))) {
            throw MishapBadBlock.of(pos, "replaceable")
        }
        return SpellAction.Result(
            Place(pos, target),
            MoteConfig.placeTypeCost,
            listOf(ParticleSpray.cloud(Vec3.atCenterOf(pos), 1.0)),
        )
    }

    private data class Place(val pos: BlockPos, val target: Iota) : RenderedSpell {
        override fun cast(env: CastingEnvironment) {
            val matches: (ItemStack) -> Boolean = when (target) {
                is ItemTypeIota -> { stack -> (stack.item as? BlockItem)?.block == target.block }
                is ItemStackIota -> { stack -> ItemStack.isSameItemSameComponents(stack, target.itemStack) }
                else -> { _ -> false }
            }
            val source = when (target) {
                is MoteIota -> target.selfOrNull()?.record?.toStack()
                else -> env.queryForMatchingStack(matches)
            } ?: return
            if (source.isEmpty || source.item !is BlockItem) return

            val stack = source.copyWithCount(1)
            val caster = env.castingEntity as? ServerPlayer
            if (!SpellPermissions.isPlacingAllowed(env.world, pos, stack, caster)) return
            val placement = context(env, pos, stack)
            if (!env.world.getBlockState(pos).canBeReplaced(placement)) return
            if (target !is MoteIota && !env.withdrawItem(matches, 1, false)) return

            if (stack.useOn(placement).consumesAction()) {
                if (target is MoteIota) target.removeItems(1)
                else env.withdrawItem(matches, 1, true)
            }
        }
    }

    private fun context(env: CastingEnvironment, pos: BlockPos, stack: ItemStack): BlockPlaceContext {
        val caster = env.castingEntity as? ServerPlayer
        val hit = BlockHitResult(Vec3.atCenterOf(pos), caster?.direction ?: Direction.NORTH, pos, false)
        return BlockPlaceContext(UseOnContext(env.world, caster, env.castingHand, stack, hit))
    }
}
