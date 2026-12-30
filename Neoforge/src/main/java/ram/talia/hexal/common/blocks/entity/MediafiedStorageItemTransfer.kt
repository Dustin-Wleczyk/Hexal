package ram.talia.hexal.common.blocks.entity

import net.neoforged.neoforge.transfer.ResourceHandler
import net.neoforged.neoforge.transfer.item.ItemResource
import net.neoforged.neoforge.transfer.transaction.SnapshotJournal
import net.neoforged.neoforge.transfer.transaction.TransactionContext
import ram.talia.hexal.MoteConfig
import ram.talia.hexal.api.mediafieditems.ItemRecord
import kotlin.math.min

/** A view of existing record IDs. The IDs themselves never move between resources. */
class MediafiedStorageItemTransfer internal constructor(
    private val storage: BlockEntityMediafiedStorage,
) : ResourceHandler<ItemResource> {
    private val slots = mutableListOf<Int?>()
    private var layout = Long.MIN_VALUE

    private data class Snapshot(
        val inventory: BlockEntityMediafiedStorage.InventorySnapshot,
        val slots: List<Int?>,
    )

    private val journal = object : SnapshotJournal<Snapshot>() {
        override fun createSnapshot() = Snapshot(storage.snapshotInventory(), slots.toList())

        override fun revertToSnapshot(snapshot: Snapshot) {
            storage.restoreInventory(snapshot.inventory)
            slots.clear()
            slots.addAll(snapshot.slots)
            layout = storage.inventoryLayout
        }

        override fun onRootCommit(originalState: Snapshot) {
            storage.commitInventory(originalState.inventory.records.isEmpty())
        }
    }

    private fun refreshSlots() {
        if (layout == storage.inventoryLayout) return
        val unassigned = storage.storedItems.keys.toMutableSet()
        for (index in slots.indices) {
            val id = slots[index]
            if (id == null || !unassigned.remove(id)) slots[index] = null
        }
        val remaining = unassigned.iterator()
        for (index in slots.indices) {
            if (!remaining.hasNext()) break
            if (slots[index] == null) slots[index] = remaining.next()
        }
        remaining.forEachRemaining { slots.add(it) }
        layout = storage.inventoryLayout
    }

    override fun size(): Int {
        refreshSlots()
        return maxOf(slots.size, MoteConfig.maxRecordsInMediafiedStorage)
    }

    private fun record(index: Int): ItemRecord? {
        refreshSlots()
        if (storage.isRemoved) return null
        return slots.getOrNull(index)?.let(storage.storedItems::get)
    }

    override fun getResource(index: Int): ItemResource =
        record(index)?.let { ItemResource.of(it.holder, it.components) } ?: ItemResource.EMPTY

    override fun getAmountAsLong(index: Int): Long = record(index)?.count ?: 0L

    override fun getCapacityAsLong(index: Int, resource: ItemResource): Long = when {
        !isValid(index, resource) -> 0L
        record(index) == null && storage.availableInventoryRecords() == 0 -> 0L
        else -> Long.MAX_VALUE
    }

    override fun isValid(index: Int, resource: ItemResource): Boolean =
        index in 0 until size() && !storage.isRemoved && !resource.isEmpty &&
            (getResource(index).let { it.isEmpty || it == resource })

    override fun insert(index: Int, resource: ItemResource, amount: Int, transaction: TransactionContext): Int {
        val capacity = getCapacityAsLong(index, resource)
        val room = capacity - getAmountAsLong(index)
        if (room <= 0 || amount <= 0) return 0
        val moved = min(amount.toLong(), room).toInt()
        val existing = record(index)
        journal.updateSnapshots(transaction)
        if (existing != null) {
            existing.count += moved
        } else {
            while (slots.size <= index) slots.add(null)
            slots[index] = storage.addInventoryRecord(ItemRecord(resource.toStack(moved)))
            layout = storage.inventoryLayout
        }
        return moved
    }

    override fun extract(index: Int, resource: ItemResource, amount: Int, transaction: TransactionContext): Int {
        val existing = record(index) ?: return 0
        if (resource != getResource(index)) return 0
        val moved = min(amount.toLong(), existing.count).toInt()
        if (moved <= 0) return 0
        journal.updateSnapshots(transaction)
        existing.count -= moved
        if (existing.count == 0L) {
            storage.removeInventoryRecord(slots[index]!!)
            slots[index] = null
            layout = storage.inventoryLayout
        }
        return moved
    }
}
