package ram.talia.hexal.api

import at.petrak.hexcasting.api.casting.eval.CastingEnvironment
import at.petrak.hexcasting.api.casting.iota.DoubleIota
import at.petrak.hexcasting.api.casting.iota.EntityIota
import at.petrak.hexcasting.api.casting.iota.Iota
import at.petrak.hexcasting.api.casting.iota.ListIota
import at.petrak.hexcasting.api.casting.iota.NullIota
import at.petrak.hexcasting.api.casting.mishaps.MishapInvalidIota
import at.petrak.hexcasting.api.casting.mishaps.MishapNotEnoughArgs
import com.mojang.datafixers.util.Either
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.server.level.ServerLevel
import net.minecraft.server.level.ServerPlayer
import net.minecraft.world.entity.decoration.ItemFrame
import net.minecraft.world.entity.item.ItemEntity
import net.minecraft.world.item.Item
import net.minecraft.world.item.ItemStack
import net.minecraft.world.phys.BlockHitResult
import net.minecraft.world.phys.Vec3
import net.neoforged.neoforge.common.NeoForge
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent
import ram.talia.hexal.api.casting.iota.MoteIota
import ram.talia.hexal.api.casting.mishaps.MishapNoBoundStorage
import ram.talia.hexal.api.mediafieditems.ItemRecord
import ram.talia.hexal.api.mediafieditems.MediafiedItemManager
import ram.talia.moreiotas.api.casting.iota.ItemTypeIota
import kotlin.math.abs
import kotlin.math.roundToLong
import java.util.UUID

val CastingEnvironment.caster: ServerPlayer? get() = castingEntity as? ServerPlayer

fun CastingEnvironment.boundStorage(temporary: UUID?): UUID =
    temporary ?: caster?.let(MediafiedItemManager::getBoundStorage) ?: throw MishapNoBoundStorage()

fun CastingEnvironment.canUseStorage(pos: BlockPos): Boolean {
    if (!canEditBlockAt(pos)) return false
    val player = caster ?: return true
    val hit = BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false)
    val event = NeoForge.EVENT_BUS.post(PlayerInteractEvent.RightClickBlock(player, castingHand, pos, hit))
    return !event.isCanceled && event.useBlock != net.minecraft.util.TriState.FALSE
}

private fun List<Iota>.argument(idx: Int): Iota = getOrElse(idx) { throw MishapNotEnoughArgs(idx + 1, size) }

fun List<Iota>.getMote(idx: Int, argc: Int): MoteIota? = when (val value = argument(idx)) {
    is MoteIota -> value.selfOrNull()
    is NullIota -> null
    else -> throw MishapInvalidIota.ofType(value, argc - idx - 1, "mote")
}

fun List<Iota>.getMoteOrItemType(idx: Int, argc: Int): Either<MoteIota, Item>? = when (val value = argument(idx)) {
    is MoteIota -> value.selfOrNull()?.let { Either.left(it) }
    is ItemTypeIota -> Either.right(value.item)
    is NullIota -> null
    else -> throw MishapInvalidIota.of(value, argc - idx - 1, "moteitemtype")
}

fun List<Iota>.getItemEntityOrItemFrame(world: ServerLevel, idx: Int, argc: Int): Either<ItemEntity, ItemFrame> {
    val value = argument(idx)
    return when (val entity = (value as? EntityIota)?.getEntity(world)) {
        is ItemEntity -> Either.left(entity)
        is ItemFrame -> Either.right(entity)
        else -> throw MishapInvalidIota.of(value, argc - idx - 1, "entity.itemitemframe")
    }
}

fun List<Iota>.getStrictlyPositiveLong(idx: Int, argc: Int): Long {
    val value = argument(idx)
    if (value is DoubleIota && value.double.isFinite()) {
        val rounded = value.double.roundToLong()
        if (rounded > 0 && abs(value.double - rounded) <= DoubleIota.TOLERANCE) return rounded
    }
    throw MishapInvalidIota.of(value, argc - idx - 1, "int.strictly_positive")
}

fun ItemStack.asActionResult(storage: UUID): List<Iota> =
    listOf(MoteIota.makeIfStorageLoaded(this, storage) ?: NullIota())

val Map<MediafiedItemManager.Index, ItemRecord>.asActionResult: List<Iota>
    get() = listOf(ListIota(keys.map { MoteIota(it) }))
