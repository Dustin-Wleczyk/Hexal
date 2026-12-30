package ram.talia.hexal.api.linkable

import at.petrak.hexcasting.api.casting.iota.Iota
import at.petrak.hexcasting.api.casting.iota.IotaType
import at.petrak.hexcasting.api.casting.iota.NullIota
import net.minecraft.nbt.CompoundTag
import net.minecraft.nbt.NbtOps
import ram.talia.hexal.api.HexalAPI

class ServerLinkableHolder(
    private val owner: ILinkable,
    private val read: () -> CompoundTag,
    private val write: (CompoundTag) -> Unit,
) {
    fun references(): List<LinkableReference> = read().read(LINKED, REFERENCES).orElse(emptyList())
    fun getLinked(index: Int): ILinkable? = references().getOrNull(index)?.resolve(owner.linkLevel)
    fun getLinkedIndex(other: ILinkable): Int = references().indexOf(other.reference)

    fun link(other: ILinkable) {
        val target = other.reference
        if (owner.reference == target || !owner.isInRange(other) || target in references()) return
        update {
            it.store(LINKED, REFERENCES, references() + target)
            it.store(RENDER_LINKED, REFERENCES, renderReferences() + target)
        }
        other.holder.update {
            val backlinks = other.holder.references()
            if (owner.reference !in backlinks) it.store(LINKED, REFERENCES, backlinks + owner.reference)
        }
    }

    fun unlink(other: ILinkable) {
        removeReference(other.reference)
        other.holder.removeReference(owner.reference)
    }

    fun removeReference(reference: LinkableReference) {
        if (reference !in references()) return
        update {
            if (it.read(TRANSMITTING_TO, LinkableReference.CODEC).orElse(null) == reference) it.remove(TRANSMITTING_TO)
            it.store(LINKED, REFERENCES, references() - reference)
            it.store(RENDER_LINKED, REFERENCES, renderReferences() - reference)
        }
    }

    fun checkLinks() {
        for (reference in references()) {
            val other = reference.resolve(owner.linkLevel)
            if (other != null && !owner.isInRange(other)) {
                unlink(other)
            } else if (other == null) {
                // An unloaded chunk or logged-out player may return. A loaded non-relay has been removed.
                if (reference is LinkableReference.Relay && owner.linkLevel.hasChunkAt(reference.position)) {
                    removeReference(reference)
                } else if (reference is LinkableReference.Player) {
                    val player = owner.linkLevel.server.playerList.getPlayer(reference.uuid) ?: continue
                    if (player.level() != owner.linkLevel) unlink(PlayerLinkstore(player))
                }
            }
        }
    }

    fun receivingTarget(): ILinkable? {
        val target = read().read(TRANSMITTING_TO, LinkableReference.CODEC).orElse(null) ?: return null
        if (target !in references()) {
            closeTransmission()
            return null
        }
        return target.resolve(owner.linkLevel)?.takeIf(owner::isInRange)
    }

    fun openTransmission(index: Int) {
        val recipient = getLinked(index)
        if (recipient == null) closeTransmission()
        else update { it.store(TRANSMITTING_TO, LinkableReference.CODEC, recipient.reference) }
    }

    fun closeTransmission() = update { it.remove(TRANSMITTING_TO) }

    fun receiveIota(iota: Iota) {
        if (numRemainingIota() >= MAX_RECEIVED_IOTAS) return
        IotaType.TYPED_CODEC.encodeStart(ops(), iota).resultOrPartial { HexalAPI.LOGGER.warn(it) }
            .ifPresent { tag ->
                update {
                    val queue = it.getListOrEmpty(RECEIVED)
                    queue.add(tag)
                    it.put(RECEIVED, queue)
                }
            }
    }

    fun nextReceivedIota(): Iota {
        val data = read()
        val queue = data.getListOrEmpty(RECEIVED)
        if (queue.isEmpty()) return NullIota()
        val tag = queue.removeAt(0)
        data.put(RECEIVED, queue)
        write(data)
        return IotaType.TYPED_CODEC.parse(ops(), tag).resultOrPartial { HexalAPI.LOGGER.warn(it) }
            .orElseGet(::NullIota)
    }

    fun allReceivedIotas(): List<Iota> = read().getListOrEmpty(RECEIVED).mapNotNull {
        IotaType.TYPED_CODEC.parse(ops(), it).result().orElse(null)
    }

    fun numRemainingIota(): Int = read().getListOrEmpty(RECEIVED).size
    fun clearReceivedIotas() = update { it.remove(RECEIVED) }

    private fun renderReferences(): List<LinkableReference> = read().read(RENDER_LINKED, REFERENCES).orElse(emptyList())
    private fun ops() = owner.linkLevel.registryAccess().createSerializationContext(NbtOps.INSTANCE)

    private inline fun update(change: (CompoundTag) -> Unit) {
        val data = read()
        change(data)
        write(data)
    }

    companion object {
        private const val LINKED = "linked"
        private const val RENDER_LINKED = "render_linked"
        private const val RECEIVED = "received"
        private const val TRANSMITTING_TO = "transmitting_to"
        private const val MAX_RECEIVED_IOTAS = 64
        private val REFERENCES = LinkableReference.CODEC.listOf()
    }
}
