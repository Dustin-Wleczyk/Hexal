package ram.talia.hexal.common.casting.actions.spells

import at.petrak.hexcasting.api.casting.ParticleSpray
import at.petrak.hexcasting.api.casting.RenderedSpell
import at.petrak.hexcasting.api.casting.castables.SpellAction
import at.petrak.hexcasting.api.casting.eval.CastingEnvironment
import at.petrak.hexcasting.api.casting.getVec3
import at.petrak.hexcasting.api.casting.iota.Iota
import at.petrak.hexcasting.api.mod.HexConfig
import at.petrak.hexcasting.api.utils.isCorrectTierForDrops
import at.petrak.hexcasting.forge.casting.SpellPermissions
import net.minecraft.core.BlockPos
import net.minecraft.core.particles.BlockParticleOption
import net.minecraft.core.particles.ParticleTypes
import net.minecraft.core.registries.Registries
import net.minecraft.tags.BlockTags
import net.minecraft.world.entity.item.FallingBlockEntity
import net.minecraft.world.item.Items
import net.minecraft.world.item.ToolMaterial
import net.minecraft.world.item.enchantment.Enchantments
import net.minecraft.world.level.block.Block
import net.minecraft.world.level.block.FallingBlock
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.phys.Vec3
import ram.talia.hexal.MoteConfig
import ram.talia.hexal.api.caster

object OpFallingBlock : SpellAction {
    override val argc = 1

    override fun execute(args: List<Iota>, env: CastingEnvironment): SpellAction.Result {
        val target = args.getVec3(0, argc)
        env.assertVecInRange(target)
        val pos = BlockPos.containing(target)
        return SpellAction.Result(Spell(pos), MoteConfig.fallingBlockCost,
            listOf(ParticleSpray.burst(Vec3.atCenterOf(pos), 1.0)))
    }

    private data class Spell(val pos: BlockPos) : RenderedSpell {
        override fun cast(env: CastingEnvironment) {
            val world = env.world
            val state = world.getBlockState(pos)
            if (!env.canEditBlockAt(pos) || !SpellPermissions.isBreakingAllowed(world, pos, state, env.caster)) return

            val support = world.getBlockState(pos.below())
            if (!FallingBlock.isFree(support) && support.canOcclude() && !support.`is`(BlockTags.SLABS)) return

            val tier = HexConfig.server().opBreakHarvestLevel()
            if (state.isAir || state.getDestroySpeed(world, pos) < 0 || world.getBlockEntity(pos) != null
                || !isCorrectTierForDrops(tier, state) || !dropsItself(env, pos, state, tier)) return

            FallingBlockEntity.fall(world, pos, state).time = 1
            val center = Vec3.atCenterOf(pos)
            world.sendParticles(BlockParticleOption(ParticleTypes.FALLING_DUST, state),
                center.x, center.y, center.z, 10, 0.45, 0.45, 0.45, 5.0)
        }
    }

    private val tools = mapOf(
        ToolMaterial.WOOD to listOf(Items.WOODEN_PICKAXE, Items.WOODEN_AXE, Items.WOODEN_HOE, Items.WOODEN_SHOVEL),
        ToolMaterial.STONE to listOf(Items.STONE_PICKAXE, Items.STONE_AXE, Items.STONE_HOE, Items.STONE_SHOVEL),
        ToolMaterial.IRON to listOf(Items.IRON_PICKAXE, Items.IRON_AXE, Items.IRON_HOE, Items.IRON_SHOVEL),
        ToolMaterial.DIAMOND to listOf(Items.DIAMOND_PICKAXE, Items.DIAMOND_AXE, Items.DIAMOND_HOE, Items.DIAMOND_SHOVEL),
        ToolMaterial.NETHERITE to listOf(Items.NETHERITE_PICKAXE, Items.NETHERITE_AXE, Items.NETHERITE_HOE, Items.NETHERITE_SHOVEL),
    )

    private fun dropsItself(env: CastingEnvironment, pos: BlockPos, state: BlockState, tier: ToolMaterial): Boolean {
        val tool = tools.getValue(tier).asSequence().map { it.defaultInstance }
            .firstOrNull { !state.requiresCorrectToolForDrops() || it.isCorrectToolForDrops(state) } ?: return false
        val silkTouch = env.world.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.SILK_TOUCH)
        tool.enchant(silkTouch, 1)
        val item = state.block.asItem()
        return Block.getDrops(state, env.world, pos, null, env.caster, tool).any { it.item === item }
    }
}
