package ram.talia.hexal.common.casting.actions.spells.motes

import at.petrak.hexcasting.api.casting.castables.ConstMediaAction
import at.petrak.hexcasting.api.casting.eval.CastingEnvironment
import at.petrak.hexcasting.api.casting.getEntity
import at.petrak.hexcasting.api.casting.getPositiveIntUnder
import at.petrak.hexcasting.api.casting.iota.DoubleIota
import at.petrak.hexcasting.api.casting.iota.Iota
import at.petrak.hexcasting.api.casting.iota.ListIota
import at.petrak.hexcasting.api.casting.iota.NullIota
import at.petrak.hexcasting.api.casting.mishaps.MishapBadEntity
import at.petrak.hexcasting.api.casting.mishaps.MishapInvalidIota
import net.minecraft.server.level.ServerPlayer
import net.minecraft.stats.Stats
import net.minecraft.world.entity.npc.villager.Villager
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.trading.MerchantOffer
import ram.talia.hexal.MoteConfig
import ram.talia.hexal.api.boundStorage
import ram.talia.hexal.api.caster
import ram.talia.hexal.api.casting.castables.VarargConstMediaAction
import ram.talia.hexal.api.casting.iota.MoteIota
import ram.talia.hexal.api.casting.mishaps.MishapBadTrade
import ram.talia.hexal.api.casting.mishaps.MishapNoBoundStorage
import ram.talia.hexal.api.casting.mishaps.MishapStorageFull
import ram.talia.hexal.api.mediafieditems.ItemRecord
import ram.talia.hexal.api.mediafieditems.MediafiedItemManager
import ram.talia.hexal.mixin.VillagerPrices
import ram.talia.moreiotas.api.casting.iota.ItemTypeIota
import java.util.UUID

object OpGetItemTrades : ConstMediaAction {
    override val argc = 1

    override fun execute(args: List<Iota>, env: CastingEnvironment): List<Iota> {
        val villager = villager(args, env, argc)
        return villager.withPrices(env.caster) {
            listOf(ListIota(villager.offers.map { offer ->
                val costs = listOf(offer.costA, offer.costB).filterNot(ItemStack::isEmpty).map(::tradeItem)
                ListIota(listOf(ListIota(costs), tradeItem(offer.result)))
            }))
        }
    }

    private fun tradeItem(stack: ItemStack) = ListIota(listOf(ItemTypeIota(stack.item), DoubleIota(stack.count.toDouble())))
}

object OpTradeMote : VarargConstMediaAction {
    override val mediaCost get() = MoteConfig.tradeItemCost

    override fun argc(stack: List<Iota>) = if (stack.size >= 2 && stack[0] is DoubleIota) 3 else 2

    override fun execute(args: List<Iota>, argc: Int, storage: UUID?, env: CastingEnvironment): List<Iota> {
        val villager = villager(args, env, argc)
        val caster = env.caster ?: throw MishapBadTrade("not_enough_payment", args[1])
        val destinationId = env.boundStorage(storage)
        val destination = MediafiedItemManager.getStorage(destinationId)?.get()
            ?: throw MishapNoBoundStorage("storage_unloaded")
        if (destination.isFull()) throw MishapStorageFull(destinationId)

        val input = args[1]
        if (input is NullIota) return listOf(ListIota(emptyList()))
        val entries = if (input is ListIota) input.list else listOf(input)
        if (entries.size !in 1..2 || entries.any { it !is MoteIota }) {
            throw MishapInvalidIota.of(input, argc - 2, "villager_trade")
        }
        val motes = entries.map { it as MoteIota }
        if (motes.getOrNull(1)?.itemIndex == motes[0].itemIndex) {
            throw MishapInvalidIota.of(input, argc - 2, "mote_duplicated")
        }

        val offers = villager.offers
        if (offers.isEmpty()) return listOf(ListIota(emptyList()))
        val requested = if (argc == 3) offers[args.getPositiveIntUnder(2, offers.size, argc)] else null
        if (villager.tradingPlayer != null && villager.tradingPlayer !== caster) {
            throw MishapBadTrade("out_of_stock", input)
        }

        return villager.withPrices(caster) {
            val payment = motes.map { mote ->
                mote.record?.let { record -> record.toStack(record.count.coerceAtMost(Int.MAX_VALUE.toLong()).toInt()) }
                    ?: ItemStack.EMPTY
            }
            val first = payment[0]
            val second = payment.getOrElse(1) { ItemStack.EMPTY }
            val offer = requested ?: offers.firstOrNull {
                !it.isOutOfStock && (it.satisfiedBy(first, second) || it.satisfiedBy(second, first))
            } ?: return@withPrices listOf(NullIota())
            if (offer.isOutOfStock) throw MishapBadTrade("out_of_stock", input)
            val swapped = !offer.satisfiedBy(first, second)
            if (swapped && !offer.satisfiedBy(second, first)) throw MishapBadTrade("not_enough_payment", input)

            executeTrade(villager, caster, offer, if (swapped) motes.reversed() else motes, destinationId)
        }
    }

    private fun executeTrade(villager: Villager, caster: ServerPlayer, offer: MerchantOffer,
                             payment: List<MoteIota>, storage: UUID): List<Iota> {
        val costA = offer.costA.count
        val costB = offer.costB.count
        val buyerA = payment[0]
        val buyerB = payment.getOrNull(1)
        val product = ItemRecord(offer.result)
        val times = minOf(
            buyerA.count / costA,
            if (costB == 0) Long.MAX_VALUE else (buyerB?.count ?: 0L) / costB,
            (offer.maxUses - offer.uses).toLong()
        )
        if (times <= 0 || product.count <= 0) return listOf(NullIota())

        product.count *= times
        val result = MoteIota.makeIfStorageLoaded(product, storage) ?: return listOf(NullIota())
        buyerA.removeItems(costA * times)
        if (costB > 0) buyerB?.removeItems(costB * times)
        repeat(times.toInt()) {
            villager.notifyTrade(offer)
            caster.awardStat(Stats.TRADED_WITH_VILLAGER)
        }
        return listOf(result)
    }
}

private fun villager(args: List<Iota>, env: CastingEnvironment, count: Int): Villager {
    val entity = args.getEntity(env.world, 0, count)
    if (entity !is Villager) throw MishapBadEntity.of(entity, "villager")
    env.assertEntityInRange(entity)
    return entity
}

private inline fun <T> Villager.withPrices(caster: ServerPlayer?, action: () -> T): T {
    if (caster == null || tradingPlayer != null) return action()
    (this as VillagerPrices).`hexal$updateSpecialPrices`(caster)
    tradingPlayer = caster
    try {
        return action()
    } finally {
        tradingPlayer = null
    }
}
