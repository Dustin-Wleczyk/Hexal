package ram.talia.hexal.api.casting.wisp

import net.minecraft.core.UUIDUtil
import net.minecraft.server.level.ServerPlayer
import ram.talia.hexal.common.entities.BaseCastingWisp

internal object SeonBinding {
    private const val KEY = "hexal:seon"

    fun get(player: ServerPlayer): BaseCastingWisp? {
        val id = player.persistentData.read(KEY, UUIDUtil.CODEC).orElse(null) ?: return null
        return player.level().getEntity(id)?.let { it as? BaseCastingWisp }
            ?.takeIf { !it.isRemoved && it.owner() == player.uuid }
    }

    fun bind(player: ServerPlayer, wisp: BaseCastingWisp) {
        if (wisp.isRemoved || wisp.caster != player || get(player) != null) return
        player.persistentData.store(KEY, UUIDUtil.CODEC, wisp.uuid)
        wisp.seon = true
    }

    fun isBound(player: ServerPlayer, wisp: BaseCastingWisp): Boolean =
        player.persistentData.read(KEY, UUIDUtil.CODEC).orElse(null) == wisp.uuid

    fun clear(player: ServerPlayer, wisp: BaseCastingWisp) {
        if (isBound(player, wisp)) player.persistentData.remove(KEY)
    }
}
