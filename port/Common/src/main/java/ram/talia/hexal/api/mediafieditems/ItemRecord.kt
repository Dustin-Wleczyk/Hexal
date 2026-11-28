package ram.talia.hexal.api.mediafieditems

import com.mojang.serialization.Codec
import com.mojang.serialization.codecs.RecordCodecBuilder
import net.minecraft.core.Holder
import net.minecraft.core.component.DataComponentPatch
import net.minecraft.network.chat.Component
import net.minecraft.world.item.Item
import net.minecraft.world.item.ItemStack
import kotlin.math.min

/** A stored resource and its logical count, independent of vanilla stack-size limits. */
data class ItemRecord(var holder: Holder<Item>, var components: DataComponentPatch, var count: Long) {
    constructor(stack: ItemStack) : this(stack.typeHolder(), stack.componentsPatch, stack.count.toLong())

    val item: Item get() = holder.value()

    fun typeMatches(other: ItemRecord) = holder == other.holder && components == other.components
    fun typeMatches(other: ItemStack) = ItemStack.isSameItemSameComponents(toStack(), other)

    fun absorb(other: ItemRecord): Boolean {
        if (this === other || !typeMatches(other)) return false
        val transferred = min(Long.MAX_VALUE - count, other.count)
        count += transferred
        other.count -= transferred
        return true
    }

    fun absorb(other: ItemStack): Int {
        if (!typeMatches(other)) return other.count
        val transferred = min(Long.MAX_VALUE - count, other.count.toLong()).toInt()
        count += transferred
        return other.count - transferred
    }

    fun getDisplayName(): Component = toStack().hoverName
    fun toStack(): ItemStack = toStack(1)
    fun toStack(count: Int): ItemStack = if (count <= 0) ItemStack.EMPTY else ItemStack(holder, count, components)

    fun addDrops(amount: Long, drops: MutableList<ItemStack>) {
        var remaining = min(min(amount, count), MoteDropLimit.active.maxItemsReturned().toLong())
        val maxStack = toStack().maxStackSize
        while (remaining > 0) {
            val part = min(remaining, maxStack.toLong()).toInt()
            drops.add(toStack(part))
            remaining -= part
            count -= part
        }
    }

    companion object {
        @JvmField
        val CODEC: Codec<ItemRecord> = RecordCodecBuilder.create { instance ->
            instance.group(
                Item.CODEC_WITH_BOUND_COMPONENTS.fieldOf("id").forGetter(ItemRecord::holder),
                DataComponentPatch.CODEC.optionalFieldOf("components", DataComponentPatch.EMPTY).forGetter(ItemRecord::components),
                Codec.LONG.fieldOf("count").forGetter(ItemRecord::count)
            ).apply(instance, ::ItemRecord)
        }
    }
}
