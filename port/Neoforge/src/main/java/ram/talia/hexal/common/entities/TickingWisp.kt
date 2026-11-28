package ram.talia.hexal.common.entities

import at.petrak.hexcasting.api.casting.iota.EntityIota
import at.petrak.hexcasting.api.casting.iota.Iota
import net.minecraft.world.entity.EntityType
import net.minecraft.world.level.Level
import net.minecraft.world.level.storage.ValueInput
import net.minecraft.world.level.storage.ValueOutput
import net.minecraft.world.phys.Vec3
import ram.talia.hexal.MoteConfig
import ram.talia.hexal.api.casting.wisp.WispCastingManager
import kotlin.math.min

class TickingWisp(type: EntityType<out TickingWisp>, world: Level) : BaseCastingWisp(type, world) {
    private var stack: List<Iota>? = null
    private var moveTarget: Vec3? = null
    var currentMoveMultiplier = 1f
    var maximumMoveMultiplier = 1f

    override val castPriority = -5
    override val upkeep get() = MoteConfig.wispTickingUpkeep
    override val castingRadius = 8.0

    companion object { const val BASE_MAX_SPEED_PER_TICK = 0.3 }

    override fun storedStack() = stack.orEmpty()

    override fun step() {
        schedule(stack ?: listOf(EntityIota(this)))
        val target = getTargetMovePos() ?: return
        val offset = target.subtract(position())
        val squared = offset.lengthSqr()
        val step = currentMoveMultiplier * BASE_MAX_SPEED_PER_TICK * squared / (squared + 0.2)
        val desired = offset.normalize().scale(min(step, offset.length()))
        val collisions = level().getEntityCollisions(this, boundingBox.expandTowards(desired))
        val allowed = collideBoundingBox(this, desired, boundingBox, level(), collisions)
        setPos(position().add(allowed))
    }

    fun getTargetMovePos(): Vec3? = if (reachedTargetPos()) null else moveTarget

    fun setTargetMovePos(pos: Vec3) {
        moveTarget = pos
    }

    fun clearTargetMovePos() {
        moveTarget = null
    }

    fun reachedTargetPos(): Boolean {
        val target = moveTarget ?: return true
        if (target.distanceToSqr(position()) >= 0.01) return false
        setPos(target)
        clearTargetMovePos()
        return true
    }

    override fun castCallback(result: WispCastingManager.Result) {
        if (!result.cancelled) {
            stack = result.stack
            ravenmind = result.ravenmind
        }
        super.castCallback(result)
    }

    override fun readAdditionalSaveData(input: ValueInput) {
        super.readAdditionalSaveData(input)
        stack = input.read("stack", IOTAS).orElse(null)
        moveTarget = input.read("target_move_pos", Vec3.CODEC).orElse(null)
        currentMoveMultiplier = input.getFloatOr("current_move_multiplier", 1f)
        maximumMoveMultiplier = input.getFloatOr("maximum_move_multiplier", 1f)
    }

    override fun addAdditionalSaveData(output: ValueOutput) {
        super.addAdditionalSaveData(output)
        stack?.let { output.store("stack", IOTAS, it) }
        moveTarget?.let { output.store("target_move_pos", Vec3.CODEC, it) }
        output.putFloat("current_move_multiplier", currentMoveMultiplier)
        output.putFloat("maximum_move_multiplier", maximumMoveMultiplier)
    }
}
