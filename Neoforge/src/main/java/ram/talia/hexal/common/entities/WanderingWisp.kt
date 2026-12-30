package ram.talia.hexal.common.entities

import at.petrak.hexcasting.api.casting.iota.Iota
import at.petrak.hexcasting.api.misc.MediaConstants
import net.minecraft.world.entity.EntityType
import net.minecraft.network.syncher.EntityDataSerializers
import net.minecraft.network.syncher.SynchedEntityData
import net.minecraft.world.level.Level
import net.minecraft.world.level.storage.ValueInput
import net.minecraft.world.level.storage.ValueOutput
import net.minecraft.world.phys.Vec3
import ram.talia.hexal.HexalNative
import ram.talia.hexal.api.linkable.ILinkable
import kotlin.math.abs

class WanderingWisp(type: EntityType<out WanderingWisp>, world: Level) : BaseWisp(type, world) {
    constructor(world: Level, position: Vec3) : this(HexalNative.WANDERING_WISP.get(), world) {
        setPos(position)
        startTick = world.gameTime
    }

    private var acceleration = Vec3.ZERO
    var startTick: Long
        get() = entityData.get(START_TICK)
        set(value) = entityData.set(START_TICK, value)

    override fun defineSynchedData(builder: SynchedEntityData.Builder) {
        super.defineSynchedData(builder)
        builder.define(START_TICK, 0L)
    }

    override var media: Long
        get() {
            val age = (level().gameTime - startTick).coerceIn(0L, MAX_TICKS_ALIVE)
            return MIN_MEDIA + (MAX_MEDIA - MIN_MEDIA) * age / MAX_TICKS_ALIVE
        }
        set(_) {} // This variant derives media from age, with no externally funded reservoir.

    override fun maxSqrLinkRange() = 16.0
    override fun receiveIota(sender: ILinkable, iota: Iota) = Unit

    override fun tick() {
        super.tick()
        if (level().isClientSide()) return
        if (level().gameTime > startTick + MAX_TICKS_ALIVE) {
            discard()
            return
        }
        val velocity = deltaMovement
        val collisions = level().getEntityCollisions(this, boundingBox.expandTowards(velocity))
        val step = collideBoundingBox(this, velocity, boundingBox, level(), collisions)
        setPos(position().add(step))
        val x = if (abs(step.x - velocity.x) > 0.0001) -1 else 1
        val y = if (abs(step.y - velocity.y) > 0.0001) -1 else 1
        val z = if (abs(step.z - velocity.z) > 0.0001) -1 else 1
        val bounce = Vec3(velocity.x * x, velocity.y * y, velocity.z * z)
        acceleration = Vec3(acceleration.x * x, acceleration.y * y, acceleration.z * z)
        deltaMovement = clamp(bounce.add(acceleration), 0.05)
        acceleration = clamp(acceleration.add(noise(), noise(), noise()), 0.0125)
    }

    private fun noise() = random.nextDouble() * 0.01 - 0.005

    private fun clamp(value: Vec3, max: Double) =
        Vec3(value.x.coerceIn(-max, max), value.y.coerceIn(-max, max), value.z.coerceIn(-max, max))

    override fun readAdditionalSaveData(input: ValueInput) {
        super.readAdditionalSaveData(input)
        startTick = input.getLongOr("start_tick", 0)
        acceleration = input.read("acceleration", Vec3.CODEC).orElse(Vec3.ZERO)
    }

    override fun addAdditionalSaveData(output: ValueOutput) {
        super.addAdditionalSaveData(output)
        output.putLong("start_tick", startTick)
        output.store("acceleration", Vec3.CODEC, acceleration)
    }

    companion object {
        private val START_TICK = SynchedEntityData.defineId(WanderingWisp::class.java, EntityDataSerializers.LONG)
        const val MAX_TICKS_ALIVE = 300L
        const val MIN_MEDIA = 2L * MediaConstants.SHARD_UNIT
        const val MAX_MEDIA = 5L * MediaConstants.SHARD_UNIT
    }
}
