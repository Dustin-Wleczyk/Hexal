package ram.talia.hexal.common.casting.actions.everbook

import at.petrak.hexcasting.api.HexRegistries
import at.petrak.hexcasting.api.casting.ActionRegistryEntry
import at.petrak.hexcasting.api.casting.castables.Action
import at.petrak.hexcasting.api.casting.eval.CastingEnvironment
import at.petrak.hexcasting.api.casting.iota.Iota
import at.petrak.hexcasting.api.casting.iota.IotaType
import at.petrak.hexcasting.api.casting.math.HexDir
import at.petrak.hexcasting.api.casting.math.HexPattern
import at.petrak.hexcasting.api.casting.mishaps.MishapBadCaster
import at.petrak.hexcasting.api.casting.mishaps.MishapOthersName
import at.petrak.hexcasting.common.lib.hex.HexIotaTypes
import net.minecraft.server.level.ServerPlayer
import net.minecraft.tags.TagKey
import net.neoforged.neoforge.registries.DeferredRegister
import ram.talia.hexal.api.HexalAPI
import ram.talia.hexal.api.casting.mishaps.MishapIllegalInterworldIota

object EverbookActions {
    private val illegal = TagKey.create(HexRegistries.IOTA_TYPE, HexalAPI.modLoc("illegal_interworld"))

    fun register(actions: DeferredRegister<ActionRegistryEntry>) {
        fun register(path: String, signature: String, orientation: HexDir, action: Action) {
            actions.register("everbook/" + path) { -> ActionRegistryEntry(HexPattern.fromAngleString(signature, orientation), action) }
        }
        register("read", "eweeewedqdeddw", HexDir.NORTH_EAST, OpEverbookRead)
        register("write", "qwqqqwqaeaqaaw", HexDir.SOUTH_EAST, OpEverbookWrite)
        register("delete", "qwqqqwqaww", HexDir.SOUTH_EAST, OpEverbookDelete)
        register("toggle_macro", "eweeewedww", HexDir.SOUTH_WEST, OpToggleMacro)
    }

    fun player(env: CastingEnvironment): ServerPlayer = env.castingEntity as? ServerPlayer ?: throw MishapBadCaster()

    fun illegalDescendant(iota: Iota): Iota? {
        val pending = ArrayDeque<Iota>()
        pending.add(iota)
        while (pending.isNotEmpty()) {
            val current = pending.removeFirst()
            val id = HexIotaTypes.REGISTRY.getKey(current.type)
            if (id != null && HexIotaTypes.REGISTRY.get(id).orElseThrow().`is`(illegal)) return current
            current.subIotas()?.forEach(pending::add)
        }
        return null
    }

    fun validate(iota: Iota, player: ServerPlayer) {
        MishapOthersName.getTrueNameMishapFromDatum(player.level(), iota, player)?.let { throw it }
        illegalDescendant(iota)?.let { throw MishapIllegalInterworldIota(it) }
    }

    fun canImport(iota: Iota, player: ServerPlayer): Boolean =
        !IotaType.isTooLargeToSerialize(listOf(iota)) &&
            MishapOthersName.getTrueNameMishapFromDatum(player.level(), iota, player) == null &&
            illegalDescendant(iota) == null
}
