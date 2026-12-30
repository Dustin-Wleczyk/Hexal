package ram.talia.hexal.common.casting.actions.spells.motes

import at.petrak.hexcasting.api.casting.ParticleSpray
import at.petrak.hexcasting.api.casting.RenderedSpell
import at.petrak.hexcasting.api.casting.castables.SpellAction
import at.petrak.hexcasting.api.casting.eval.CastingEnvironment
import at.petrak.hexcasting.api.casting.getBlockPos
import at.petrak.hexcasting.api.casting.getEntity
import at.petrak.hexcasting.api.casting.getVec3
import at.petrak.hexcasting.api.casting.iota.EntityIota
import at.petrak.hexcasting.api.casting.iota.Iota
import at.petrak.hexcasting.api.casting.mishaps.MishapInvalidIota
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.server.level.ServerPlayer
import net.minecraft.world.entity.Entity
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.context.UseOnContext
import net.minecraft.world.phys.BlockHitResult
import net.minecraft.world.phys.Vec3
import net.neoforged.neoforge.common.util.FakePlayerFactory
import ram.talia.hexal.MoteConfig
import ram.talia.hexal.api.canUseStorage
import ram.talia.hexal.api.caster
import ram.talia.hexal.api.casting.castables.VarargSpellAction
import ram.talia.hexal.api.casting.iota.MoteIota
import ram.talia.hexal.api.getMote

object OpUseMoteOn : VarargSpellAction {
    override fun argc(stack: List<Iota>) = if (stack.firstOrNull() is EntityIota || stack.isEmpty()) 2 else 3

    override fun execute(args: List<Iota>, argc: Int, env: CastingEnvironment): SpellAction.Result {
        val mote = args.getMote(0, argc) ?: throw MishapInvalidIota.of(args[0], argc - 1, "mote_empty")
        val record = mote.record ?: throw MishapInvalidIota.of(args[0], argc - 1, "mote_empty")
        if (record.count != 1L && !record.components.isEmpty) {
            throw MishapInvalidIota.of(args[0], argc - 1, "mote_with_nbt_not_size_one")
        }

        val target: RenderedSpell
        val position: Vec3
        if (argc == 2) {
            val entity = args.getEntity(env.world, 1, argc)
            env.assertEntityInRange(entity)
            target = EntityTargetSpell(entity, mote)
            position = Vec3.atCenterOf(entity.onPos)
        } else {
            val block = args.getBlockPos(1, argc)
            val direction = args.getVec3(2, argc)
            env.assertPosInRange(block)
            target = BlockTargetSpell(block, Direction.getApproximateNearest(direction.x, direction.y, direction.z), mote)
            position = Vec3.atCenterOf(block)
        }
        return SpellAction.Result(target, MoteConfig.useItemOnCost, listOf(ParticleSpray.burst(position, 1.0)))
    }
}

private data class EntityTargetSpell(val entity: Entity, val mote: MoteIota) : RenderedSpell {
    override fun cast(env: CastingEnvironment) {
        if (!env.isEntityInRange(entity)) return
        useMoteInHand(env, mote) { player, _ -> entity.interact(player, env.castingHand, Vec3(0.0, entity.bbHeight.toDouble() / 2, 0.0)) }
    }
}

private data class BlockTargetSpell(val pos: BlockPos, val direction: Direction, val mote: MoteIota) : RenderedSpell {
    override fun cast(env: CastingEnvironment) {
        if (!env.canUseStorage(pos)) return
        useMoteInHand(env, mote) { player, stack ->
            val hit = BlockHitResult(Vec3.atCenterOf(pos), direction, pos, false)
            stack.useOn(UseOnContext(env.world, player, env.castingHand, stack, hit))
        }
    }
}

private inline fun useMoteInHand(env: CastingEnvironment, mote: MoteIota,
                                action: (ServerPlayer, ItemStack) -> Unit) {
    val record = mote.record ?: return
    val player = env.caster ?: FakePlayerFactory.getMinecraft(env.world)
    val hand = env.castingHand
    val original = player.getItemInHand(hand)
    val template = record.toStack()
    player.setItemInHand(hand, template)
    val result: ItemStack
    try {
        action(player, template)
        result = player.getItemInHand(hand)
    } finally {
        player.setItemInHand(hand, original)
    }

    if (result.isEmpty) {
        mote.removeItems(1)
    } else if (record.count == 1L) {
        mote.templateOff(result, result.count.toLong())
    } else if (!record.typeMatches(result)) {
        mote.removeItems(1)
        val position = player.position()
        env.world.addFreshEntity(net.minecraft.world.entity.item.ItemEntity(env.world, position.x, position.y, position.z, result))
    }
}
