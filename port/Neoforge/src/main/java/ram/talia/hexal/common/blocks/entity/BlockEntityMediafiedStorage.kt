package ram.talia.hexal.common.blocks.entity

import at.petrak.hexcasting.api.block.HexBlockEntity
import com.mojang.serialization.Codec
import com.mojang.serialization.Dynamic
import com.mojang.serialization.codecs.RecordCodecBuilder
import net.minecraft.SharedConstants
import net.minecraft.core.BlockPos
import net.minecraft.core.HolderLookup
import net.minecraft.core.UUIDUtil
import net.minecraft.world.level.storage.ValueInput
import net.minecraft.world.level.storage.ValueOutput
import ram.talia.hexal.HexalNative
import net.minecraft.nbt.CompoundTag
import net.minecraft.nbt.NbtOps
import net.minecraft.resources.RegistryOps
import net.minecraft.server.level.ServerLevel
import net.minecraft.util.datafix.DataFixers
import net.minecraft.util.datafix.fixes.References
import net.minecraft.world.entity.item.ItemEntity
import net.minecraft.world.item.Item
import net.minecraft.world.item.ItemStack
import net.minecraft.world.level.block.state.BlockState
import ram.talia.hexal.MoteConfig
import ram.talia.hexal.api.mediafieditems.ItemRecord
import ram.talia.hexal.api.mediafieditems.MediafiedItemManager
import java.util.*
import kotlin.math.min

class BlockEntityMediafiedStorage(pos: BlockPos, val state: BlockState) : HexBlockEntity(HexalNative.STORAGE_ENTITY.get(), pos, state) {
    val pos: BlockPos = pos.immutable()

    var uuid: UUID = UUID.randomUUID()
        private set

    //begins fully closed
    var currentAnimation: AnimationState = AnimationState.Closing(ANIMATION_LENGTH)

    private var currentItemIndex = 0

    private var hasRegisteredToMediafiedItemManager: Boolean = false

    private val _storedItems: MutableMap<Int, ItemRecord> = linkedMapOf()
    private val unreadableRecords = mutableListOf<CompoundTag>()
    private val reservedIndices = mutableSetOf<Int>()
    val itemTransfer: MediafiedStorageItemTransfer by lazy(LazyThreadSafetyMode.NONE) { MediafiedStorageItemTransfer(this) }
    internal var inventoryLayout = 0L
        private set

    val storedItems: Map<Int, ItemRecord>
        get() = _storedItems

    fun removeStoredItem(index: Int) {
        if (!removeInventoryRecord(index)) return
        if (_storedItems.isEmpty()) sync() else setChanged()
    }

    fun contains(index: Int) = storedItems.contains(index)

    fun isFull(): Boolean = availableInventoryRecords() == 0

    internal fun availableInventoryRecords(): Int = min(
        MoteConfig.maxRecordsInMediafiedStorage - _storedItems.size - reservedIndices.size,
        Int.MAX_VALUE - currentItemIndex
    ).coerceAtLeast(0)

    internal fun removeInventoryRecord(index: Int): Boolean {
        if (_storedItems.remove(index) == null) return false
        inventoryLayout++
        return true
    }

    internal fun addInventoryRecord(record: ItemRecord): Int {
        check(availableInventoryRecords() > 0)
        val index = currentItemIndex++
        _storedItems[index] = record
        inventoryLayout++
        return index
    }

    internal data class InventorySnapshot(val nextIndex: Int, val records: Map<Int, Pair<ItemRecord, Long>>)

    internal fun snapshotInventory() =
        InventorySnapshot(currentItemIndex, _storedItems.mapValues { (_, record) -> record to record.count })

    internal fun restoreInventory(snapshot: InventorySnapshot) {
        currentItemIndex = snapshot.nextIndex
        _storedItems.clear()
        for ((index, value) in snapshot.records) {
            val (record, count) = value
            record.count = count
            _storedItems[index] = record
        }
        inventoryLayout++
    }

    internal fun commitInventory(wasEmpty: Boolean) {
        if (isRemoved) return
        if (wasEmpty != storedItems.isEmpty()) sync() else setChanged()
    }

    fun assignItem(itemRecord: ItemRecord): MediafiedItemManager.Index? =
        assignItems(listOf(itemRecord))?.single()

    fun assignItems(records: List<ItemRecord>): List<MediafiedItemManager.Index>? {
        if (records.size > availableInventoryRecords()
            || records.any { it.count <= 0 || it.toStack().isEmpty }
        ) return null

        val wasEmpty = _storedItems.isEmpty()
        val assigned = records.map { record ->
            MediafiedItemManager.Index(uuid, addInventoryRecord(record))
        }
        if (wasEmpty && assigned.isNotEmpty()) sync() else setChanged()
        return assigned
    }

    fun getAllContainedItemTypes(): Set<Item> {
        return storedItems.values.map { it.item }.toHashSet()
    }

    fun getItemRecordsMatching(item: Item): Map<Int, ItemRecord> {
        return storedItems.filter { (_, record) -> record.item == item }
    }

    fun getItemRecordsMatching(itemRecord: ItemRecord): Map<Int, ItemRecord> {
        return storedItems.filter { (_, record) -> record.typeMatches(itemRecord) }
    }

    fun serverTick() {
        if (!hasRegisteredToMediafiedItemManager) {
            MediafiedItemManager.addStorage(uuid, this)

            hasRegisteredToMediafiedItemManager = true
        }

        this.setChanged() // tracking when records get changed sounds horrible! we're just gonna always request to be saved!
    }

    fun clientTick() {
        currentAnimation.progress = min(currentAnimation.progress + 1, ANIMATION_LENGTH)
    }

    /**
     * When the BlockEntityMediafiedStorage is broken it should drop all its contents into the world.
     */
    fun dropAllContents(level: ServerLevel, pos: BlockPos) {
        for ((_, record) in storedItems) {
            val toDrop = mutableListOf<ItemStack>()

            record.addDrops(Long.MAX_VALUE, toDrop)

            for (stack in toDrop) {
                level.addFreshEntity(ItemEntity(level, pos.x.toDouble(), pos.y.toDouble(), pos.z.toDouble(), stack))
            }
        }
    }

    /**
     * When sending a sync packet to the client, only include this boolean rather than all the save data.
     */
    override fun getUpdateTag(registries: HolderLookup.Provider) =
        CompoundTag().also { it.putBoolean(TAG_HAS_ITEMS, _storedItems.isNotEmpty()) }

    override fun setRemoved() {
        MediafiedItemManager.removeStorage(uuid, this)
        hasRegisteredToMediafiedItemManager = false
        super.setRemoved()
    }

    override fun preRemoveSideEffects(pos: BlockPos, state: BlockState) {
        super.preRemoveSideEffects(pos, state)
        val server = level as? ServerLevel ?: return
        dropAllContents(server, pos)
    }

    override fun saveModData(output: ValueOutput) {
        output.store(TAG_UUID, UUIDUtil.CODEC, uuid)
        output.putInt(TAG_INDEX, currentItemIndex)
        output.store(TAG_STORED, StoredRecord.CODEC.listOf(), storedItems.map { StoredRecord(it.key, it.value) })
        if (unreadableRecords.isNotEmpty()) output.store(TAG_UNREADABLE, RECORD_TAGS, unreadableRecords)
        output.putBoolean(TAG_HAS_ITEMS, storedItems.isNotEmpty())
    }

    override fun loadModData(input: ValueInput) {
        input.read(TAG_UUID, UUIDUtil.CODEC).ifPresent { restored ->
            if (uuid != restored) {
                if (hasRegisteredToMediafiedItemManager) MediafiedItemManager.removeStorage(uuid, this)
                hasRegisteredToMediafiedItemManager = false
                uuid = restored
            }
        }
        currentItemIndex = input.getIntOr(TAG_INDEX, currentItemIndex).coerceAtLeast(0)
        val savedRecords = input.read(TAG_STORED, RECORD_TAGS)
        val savedUnreadable = input.read(TAG_UNREADABLE, RECORD_TAGS)
        if (savedRecords.isPresent || savedUnreadable.isPresent) {
            inventoryLayout++
            _storedItems.clear()
            unreadableRecords.clear()
            reservedIndices.clear()
            val ops = RegistryOps.create(NbtOps.INSTANCE, input.lookup())
            for (tag in savedRecords.orElse(emptyList()) + savedUnreadable.orElse(emptyList())) {
                val index = tag.getIntOr(TAG_ID, -1)
                val record = if (tag.contains("item")) {
                    StoredRecord.CODEC.parse(ops, tag).result().orElse(null)?.item
                } else {
                    readLegacyRecord(tag, ops)
                }
                if (index >= 0 && record != null && record.count > 0 && !record.toStack().isEmpty
                    && _storedItems.putIfAbsent(index, record) == null
                ) {
                    continue
                }
                unreadableRecords.add(tag)
                if (index >= 0) reservedIndices.add(index)
            }
            reservedIndices.removeAll(_storedItems.keys)
            val largest = maxOf(_storedItems.keys.maxOrNull() ?: -1, reservedIndices.maxOrNull() ?: -1)
            currentItemIndex = maxOf(currentItemIndex, if (largest == Int.MAX_VALUE) largest else largest + 1)
        }

        val hasItems = input.getBooleanOr(TAG_HAS_ITEMS, storedItems.isNotEmpty())
        if (hasItems && currentAnimation is AnimationState.Closing) currentAnimation = AnimationState.Opening(0)
        if (!hasItems && currentAnimation is AnimationState.Opening) currentAnimation = AnimationState.Closing(0)
    }

    private fun readLegacyRecord(tag: CompoundTag, ops: RegistryOps<net.minecraft.nbt.Tag>): ItemRecord? {
        val id = tag.getString("id").orElse(null) ?: return null
        val count = tag.getLongOr("count", 0)
        if (count <= 0) return null
        val template = CompoundTag()
        template.putString("id", id)
        template.putByte("Count", 1)
        tag.getCompound("nbt").ifPresent { template.put("tag", it) }
        val fixed = DataFixers.getDataFixer().update(
            References.ITEM_STACK, Dynamic(NbtOps.INSTANCE, template), LEGACY_DATA_VERSION,
            SharedConstants.getCurrentVersion().dataVersion().version()
        )
        val stack = ItemStack.CODEC.parse(ops, fixed.value).result().orElse(null) ?: return null
        return ItemRecord(stack.typeHolder(), stack.componentsPatch, count)
    }

    private data class StoredRecord(val index: Int, val item: ItemRecord) {
        companion object {
            val CODEC: Codec<StoredRecord> = RecordCodecBuilder.create { instance ->
                instance.group(
                    Codec.INT.fieldOf(TAG_ID).forGetter(StoredRecord::index),
                    ItemRecord.CODEC.fieldOf("item").forGetter(StoredRecord::item)
                ).apply(instance, ::StoredRecord)
            }
        }
    }

    companion object {
        const val TAG_UUID = "hexal:uuid"
        const val TAG_INDEX = "hexal:index"
        const val TAG_STORED = "hexal:stored"
        private const val TAG_UNREADABLE = "hexal:unreadable_stored"
        private const val LEGACY_DATA_VERSION = 3465
        private val RECORD_TAGS = CompoundTag.CODEC.listOf()

        const val TAG_ID = "hexal:storage_id"

        const val TAG_HAS_ITEMS = "hexal:has_items"

        const val ANIMATION_LENGTH = 20
    }

    sealed class AnimationState(var progress: Int) {
        class Closing(progress: Int) : AnimationState(progress)
        class Opening(progress: Int) : AnimationState(progress)
    }
}
