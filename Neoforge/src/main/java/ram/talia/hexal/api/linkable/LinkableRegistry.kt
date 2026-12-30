package ram.talia.hexal.api.linkable

import at.petrak.hexcasting.api.casting.eval.CastingEnvironment
import at.petrak.hexcasting.api.casting.iota.EntityIota
import at.petrak.hexcasting.api.casting.iota.Iota
import at.petrak.hexcasting.api.casting.iota.Vec3Iota
import net.minecraft.core.BlockPos
import net.minecraft.server.level.ServerLevel
import net.minecraft.server.level.ServerPlayer
import ram.talia.hexal.api.casting.mishaps.MishapNeedsCaster
import ram.talia.hexal.api.casting.eval.env.WispCastEnv
import ram.talia.hexal.common.entities.BaseWisp

object LinkableRegistry {
    fun linkableFromCastingEnvironment(env: CastingEnvironment): ILinkable =
        (env as? WispCastEnv)?.wisp ?:
        (env.castingEntity as? ServerPlayer)?.let(::PlayerLinkstore) ?: throw MishapNeedsCaster()

    fun linkableFromIota(iota: Iota, level: ServerLevel): ILinkable? = when (iota) {
        is EntityIota -> when (val entity = iota.getEntity(level)) {
            is BaseWisp -> entity
            is ServerPlayer -> PlayerLinkstore(entity)
            else -> null
        }
        is Vec3Iota -> LinkableReference.Relay(BlockPos.containing(iota.vec3)).resolve(level)
        else -> null
    }
}
