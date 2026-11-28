package ram.talia.hexal.common.entities

import at.petrak.hexcasting.api.casting.iota.EntityIota
import at.petrak.hexcasting.api.casting.iota.Vec3Iota
import net.minecraft.world.entity.EntityType
import net.minecraft.world.entity.projectile.ProjectileUtil
import net.minecraft.world.level.ClipContext
import net.minecraft.world.level.Level
import net.minecraft.world.level.gameevent.GameEvent
import net.minecraft.world.phys.BlockHitResult
import net.minecraft.world.phys.EntityHitResult
import net.minecraft.world.phys.HitResult
import net.minecraft.world.phys.Vec3
import ram.talia.hexal.MoteConfig
import ram.talia.hexal.api.casting.wisp.WispCastingManager

class ProjectileWisp(type: EntityType<out ProjectileWisp>, world: Level) : BaseCastingWisp(type, world) {
    override val castPriority = 0
    override val upkeep get() = MoteConfig.wispProjectileUpkeep
    override val castingRadius = 4.0

    override fun step() {
        if (!isNoGravity) deltaMovement = deltaMovement.add(0.0, -0.05, 0.0)
        val start = position()
        val end = start.add(deltaMovement)
        val block = level().clip(ClipContext(start, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this))
        val clipped = if (block.type == HitResult.Type.MISS) end else block.location
        val entity = ProjectileUtil.getEntityHitResult(level(), this, start, clipped,
            boundingBox.expandTowards(deltaMovement).inflate(1.0), {
                !it.isSpectator && it.isAlive && it.isPickable && caster?.isPassengerOfSameVehicle(it) != true && it != caster
            }, 0.3f)
        val hit: HitResult = entity ?: block
        setPos(if (hit.type == HitResult.Type.MISS) end else hit.location)
        when (hit.type) {
            HitResult.Type.ENTITY -> schedule(listOf(EntityIota(this), EntityIota((hit as EntityHitResult).entity)))
            HitResult.Type.BLOCK -> schedule(listOf(EntityIota(this), Vec3Iota(Vec3.atCenterOf((hit as BlockHitResult).blockPos))))
            else -> return
        }
        gameEvent(GameEvent.PROJECTILE_LAND, caster)
    }

    override fun castCallback(result: WispCastingManager.Result) {
        super.castCallback(result)
        discard()
    }
}
