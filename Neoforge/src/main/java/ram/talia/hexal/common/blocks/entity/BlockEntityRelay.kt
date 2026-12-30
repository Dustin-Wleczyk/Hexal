package ram.talia.hexal.common.blocks.entity

import at.petrak.hexcasting.api.casting.iota.Iota
import at.petrak.hexcasting.api.casting.iota.Vec3Iota
import at.petrak.hexcasting.api.pigment.FrozenPigment
import at.petrak.hexcasting.common.lib.HexItems
import com.geckolib.animatable.GeoBlockEntity
import com.geckolib.animatable.manager.AnimatableManager
import com.geckolib.animation.AnimationController
import com.geckolib.animation.RawAnimation
import com.geckolib.util.GeckoLibUtil
import net.minecraft.core.BlockPos
import net.minecraft.core.HolderLookup
import net.minecraft.nbt.CompoundTag
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket
import net.minecraft.server.level.ServerLevel
import net.minecraft.world.item.DyeColor
import net.minecraft.world.item.ItemStack
import net.minecraft.world.level.block.Block
import net.minecraft.world.level.block.entity.BlockEntity
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.level.storage.ValueInput
import net.minecraft.world.level.storage.ValueOutput
import net.minecraft.world.phys.Vec3
import ram.talia.hexal.HexalNative
import ram.talia.hexal.api.linkable.ILinkable
import ram.talia.hexal.api.linkable.LinkableReference
import ram.talia.hexal.api.linkable.ServerLinkableHolder
import java.util.UUID

class BlockEntityRelay(pos: BlockPos, state: BlockState) :
    BlockEntity(HexalNative.RELAY_ENTITY.get(), pos, state), GeoBlockEntity, ILinkable {

    private var links = CompoundTag()
    private var localPigment = FrozenPigment(ItemStack(HexItems.DYE_PIGMENTS.getValue(DyeColor.PURPLE).get()), UUID(0, 0))
    private var changedPigmentAt = 0L
    private val cache = GeckoLibUtil.createInstanceCache(this)

    override val reference = LinkableReference.Relay(pos.immutable())
    override val linkLevel get() = level as ServerLevel
    override val asActionResult: List<Iota> get() = listOf(Vec3Iota(Vec3.atLowerCornerOf(worldPosition)))
    override val holder = ServerLinkableHolder(this, { links }, { links = it; setChanged() })

    override fun owner() = UUID(0, network().minOf { it.worldPosition.asLong() })

    override fun getPosition() = Vec3.atCenterOf(worldPosition)

    private fun network(): Set<BlockEntityRelay> {
        val members = linkedSetOf(this)
        val pending = ArrayDeque<BlockEntityRelay>()
        pending.add(this)
        while (pending.isNotEmpty()) {
            val relay = pending.removeFirst()
            for (reference in relay.holder.references().filterIsInstance<LinkableReference.Relay>()) {
                val neighbor = reference.resolve(linkLevel) ?: continue
                if (relay.reference in neighbor.holder.references() && members.add(neighbor)) pending.add(neighbor)
            }
        }
        return members
    }

    override fun receiveIota(sender: ILinkable, iota: Iota) {
        val recipients = linkedSetOf<LinkableReference>()
        for (relay in network()) {
            recipients.addAll(relay.holder.references().filterNot { it is LinkableReference.Relay })
        }
        for (reference in recipients) {
            if (reference == sender.reference) continue
            reference.resolve(linkLevel)?.receiveIota(sender, iota)
        }
    }

    private var acceptedMediaAt = Long.MIN_VALUE
    private val acceptedMedia = mutableSetOf<LinkableReference>()

    private data class MediaRoute(val endpoint: ILinkable, val relay: BlockEntityRelay)
    private data class Delivery(val route: MediaRoute, val amount: Long)

    private fun mediaEndpoints(relays: Set<BlockEntityRelay>): List<MediaRoute> =
        relays.flatMap { relay ->
            relay.holder.references().filterNot { it is LinkableReference.Relay }.mapNotNull { ref ->
                ref.resolve(linkLevel)?.takeIf { relay.isInRange(it) && it.currentMediaLevel() >= 0 }
                    ?.let { MediaRoute(it, relay) }
            }
        }

    override fun currentMediaLevel(): Long =
        mediaEndpoints(network()).distinctBy { it.endpoint.reference }.map { it.endpoint.currentMediaLevel() }.average().toLong()

    override fun canAcceptMedia(other: ILinkable, otherMediaLevel: Long): Long {
        val relays = network()
        if (relays.any { it.acceptedMediaAt == linkLevel.gameTime && other.reference in it.acceptedMedia }) return 0
        return transferFor(mediaEndpoints(relays), other, otherMediaLevel).sumOf { it.amount }
    }

    override fun acceptMedia(other: ILinkable, amount: Long) {
        val relays = network()
        val originalMedia = other.currentMediaLevel() + amount
        var remaining = amount
        // Quote and admission run synchronously. Reuse the sender's pre-debit balance.
        for ((route, capacity) in transferFor(mediaEndpoints(relays), other, originalMedia).shuffled()) {
            val delivered = minOf(remaining, capacity)
            route.endpoint.acceptMedia(route.relay, delivered)
            remaining -= delivered
            if (remaining == 0L) break
        }
        if (remaining > 0) other.acceptMedia(this, remaining)
        for (relay in relays) {
            if (relay.acceptedMediaAt != linkLevel.gameTime) relay.acceptedMedia.clear()
            relay.acceptedMediaAt = linkLevel.gameTime
            relay.acceptedMedia.add(other.reference)
        }
    }

    private fun transferFor(routes: List<MediaRoute>, sender: ILinkable, senderMedia: Long): List<Delivery> {
        val groups = routes.groupBy { it.endpoint.reference }
        if (groups.size <= 1 || sender.reference !in groups) return emptyList()
        val targets = groups.filterKeys { it != sender.reference }.values
        val targetAverage = targets.map { it.first().endpoint.currentMediaLevel() }.average()
        var offered = ((senderMedia - targetAverage) * ram.talia.hexal.MoteConfig.wispMediaFlow).toLong()
        if (offered <= 0) return emptyList()
        val average = ((targetAverage * targets.size + senderMedia) / groups.size).toLong()
        return buildList {
            for (routesToTarget in targets) {
                val best = routesToTarget.map { Delivery(it, it.endpoint.canAcceptMedia(it.relay, average)) }
                    .maxBy { it.amount }
                val amount = minOf(offered, best.amount)
                if (amount <= 0) continue
                add(Delivery(best.route, amount))
                offered -= amount
                if (offered == 0L) break
            }
        }
    }

    fun applyPigment(pigment: FrozenPigment) {
        val now = linkLevel.gameTime
        for (relay in network()) relay.updatePigment(pigment, now)
    }

    fun pigment(): FrozenPigment = localPigment

    private fun updatePigment(pigment: FrozenPigment, timestamp: Long) {
        localPigment = pigment
        changedPigmentAt = timestamp
        setChanged()
        linkLevel.sendBlockUpdated(worldPosition, blockState, blockState, Block.UPDATE_CLIENTS)
    }

    override fun link(other: ILinkable) {
        super.link(other)
        if (other is BlockEntityRelay) restoreNetworkPigment()
    }

    fun serverTick() {
        if (linkLevel.gameTime % 20 != 0L) return
        holder.checkLinks()
        restoreNetworkPigment()
    }

    private fun restoreNetworkPigment() {
        val relays = network()
        val newest = relays.maxWith(compareBy<BlockEntityRelay> { it.changedPigmentAt }.thenBy { it.worldPosition.asLong() })
        for (relay in relays) {
            if (relay.changedPigmentAt < newest.changedPigmentAt) {
                relay.updatePigment(newest.localPigment, newest.changedPigmentAt)
            }
        }
    }

    override fun preRemoveSideEffects(pos: BlockPos, state: BlockState) {
        if (level is ServerLevel) {
            for (reference in holder.references()) {
                reference.resolve(linkLevel)?.let(::unlink)
            }
        }
        super.preRemoveSideEffects(pos, state)
    }

    override fun loadAdditional(input: ValueInput) {
        super.loadAdditional(input)
        input.read("linkable_holder", CompoundTag.CODEC).ifPresent { links = it }
        input.read("pigment", FrozenPigment.CODEC).ifPresent { localPigment = it }
        changedPigmentAt = input.getLongOr("pigment_time", 0L)
    }

    override fun saveAdditional(output: ValueOutput) {
        super.saveAdditional(output)
        output.store("linkable_holder", CompoundTag.CODEC, links)
        writePigment(output)
    }

    private fun writePigment(output: ValueOutput) {
        output.store("pigment", FrozenPigment.CODEC, localPigment)
        output.putLong("pigment_time", changedPigmentAt)
    }

    override fun getUpdateTag(registries: HolderLookup.Provider): CompoundTag {
        val output = net.minecraft.world.level.storage.TagValueOutput.createWithContext(
            net.minecraft.util.ProblemReporter.DISCARDING, registries
        )
        writePigment(output)
        return output.buildResult()
    }

    override fun getUpdatePacket() = ClientboundBlockEntityDataPacket.create(this)

    override fun getAnimatableInstanceCache() = cache

    override fun registerControllers(controllers: AnimatableManager.ControllerRegistrar) {
        controllers.add(AnimationController<BlockEntityRelay>("controller", 0) { test ->
            test.setAndContinue(PLACE_AND_IDLE)
        })
    }

    companion object {
        private val PLACE_AND_IDLE = RawAnimation.begin().thenPlay("animation.model.place").thenLoop("animation.model.idle")
    }
}
