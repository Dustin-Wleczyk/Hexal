package ram.talia.hexal.common.blocks.entity

import at.petrak.hexcasting.api.pigment.FrozenPigment
import at.petrak.hexcasting.common.lib.HexItems
import at.petrak.hexcasting.common.particles.ConjureParticleOptions
import net.minecraft.core.BlockPos
import net.minecraft.server.level.ServerLevel
import net.minecraft.world.item.ItemStack
import net.minecraft.world.level.Level
import net.minecraft.world.level.block.entity.BlockEntity
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.level.storage.ValueInput
import net.minecraft.world.level.storage.ValueOutput
import net.minecraft.world.phys.AABB
import net.minecraft.world.phys.Vec3
import ram.talia.hexal.HexalNative
import ram.talia.hexal.common.entities.WanderingWisp
import java.util.UUID

class BlockEntitySlipway(pos: BlockPos, state: BlockState) : BlockEntity(HexalNative.SLIPWAY_ENTITY.get(), pos, state) {
    var isActive = false
        private set
    var nextSpawnTick = 0L
        private set

    /** Keeps the slipway active while extending its respawn cooldown for a real suppressor. */
    fun suppressUntil(tick: Long) {
        isActive = true
        nextSpawnTick = maxOf(nextSpawnTick, tick)
        setChanged()
    }

    fun tick(world: Level) {
        val center = Vec3.atCenterOf(worldPosition)
        if (world is ServerLevel) {
            if (!isActive) {
                if (world.hasNearbyAlivePlayer(worldPosition.x.toDouble(), worldPosition.y.toDouble(),
                        worldPosition.z.toDouble(), ACTIVE_RANGE)) {
                    isActive = true
                    setChanged()
                }
                return
            }
            if (world.gameTime < nextSpawnTick ||
                world.getEntitiesOfClass(WanderingWisp::class.java, AABB.ofSize(center, 64.0, 64.0, 64.0)).size >= 20) return
            val wisp = WanderingWisp(world, center)
            wisp.setPigment(randomPigment(world.random.nextInt(HexItems.DYE_PIGMENTS.size)))
            if (world.addFreshEntity(wisp)) {
                nextSpawnTick = world.gameTime + (80 + 10 * world.random.nextGaussian()).toLong().coerceAtLeast(1)
                setChanged()
            }
        } else {
            repeat(HexItems.DYE_PIGMENTS.size) {
                val position = center.add(0.5 * world.random.nextGaussian(), 0.5 * world.random.nextGaussian(),
                    0.5 * world.random.nextGaussian())
                val pigment = randomPigment(world.random.nextInt(HexItems.DYE_PIGMENTS.size))
                world.addParticle(ConjureParticleOptions(pigment.colorProvider.getColor(world.gameTime.toFloat(), position)),
                    position.x, position.y, position.z,
                    0.0125 * (world.random.nextDouble() - 0.5), 0.0125 * (world.random.nextDouble() - 0.5),
                    0.0125 * (world.random.nextDouble() - 0.5))
            }
        }
    }

    override fun loadAdditional(input: ValueInput) {
        super.loadAdditional(input)
        isActive = input.getBooleanOr(TAG_IS_ACTIVE, false)
        nextSpawnTick = input.getLongOr(TAG_NEXT_SPAWN_TICK, 0L)
    }

    override fun saveAdditional(output: ValueOutput) {
        super.saveAdditional(output)
        output.putBoolean(TAG_IS_ACTIVE, isActive)
        output.putLong(TAG_NEXT_SPAWN_TICK, nextSpawnTick)
    }

    companion object {
        const val TAG_IS_ACTIVE = "is_active"
        const val TAG_NEXT_SPAWN_TICK = "last_spawned_tick"
        private const val ACTIVE_RANGE = 5.0

        private fun randomPigment(index: Int) =
            FrozenPigment(ItemStack(HexItems.DYE_PIGMENTS.values.elementAt(index).get()), UUID(0, 0))
    }
}
