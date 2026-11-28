package ram.talia.hexal.api.everbook

import at.petrak.hexcasting.api.casting.iota.Iota
import at.petrak.hexcasting.api.casting.iota.IotaType
import at.petrak.hexcasting.api.casting.iota.NullIota
import at.petrak.hexcasting.api.casting.math.HexPattern
import at.petrak.hexcasting.api.casting.math.HexSignature
import com.mojang.serialization.Codec
import com.mojang.serialization.codecs.RecordCodecBuilder
import net.minecraft.core.UUIDUtil
import net.minecraft.server.level.ServerLevel
import java.util.UUID

/** A player's keyed iotas and macro selections. Pattern orientation is retained for display. */
class Everbook(val uuid: UUID) {
    data class Entry(val pattern: HexPattern, val iota: Iota) {
        companion object {
            val CODEC: Codec<Entry> = RecordCodecBuilder.create { instance ->
                instance.group(
                    HexPattern.CODEC.fieldOf("pattern").forGetter(Entry::pattern),
                    IotaType.TYPED_CODEC.fieldOf("iota").forGetter(Entry::iota)
                ).apply(instance, ::Entry)
            }
        }
    }

    private val entries = linkedMapOf<HexSignature, Entry>()
    private val macros = MacroHolder(this)

    fun getIota(key: HexPattern, level: ServerLevel): Iota = entries[key.signature]?.iota ?: NullIota()

    fun setIota(key: HexPattern, iota: Iota) {
        entries[key.signature] = Entry(key, iota)
        macros.recalcMacros()
    }

    fun removeIota(key: HexPattern) {
        entries.remove(key.signature)
        macros.deleteMacro(key)
    }

    fun isMacro(key: HexPattern): Boolean = macros.isMacro(key)

    fun toggleMacro(key: HexPattern) {
        if (macros.isMacro(key)) macros.deleteMacro(key) else macros.setMacro(key)
    }

    fun getMacro(key: HexPattern, level: ServerLevel): List<Iota>? = macros.getMacro(key, level)
    fun getKey(index: Int): HexPattern? = sortedEntries().getOrNull(index)?.pattern
    fun getClientIota(key: HexPattern): Iota? = entries[key.signature]?.iota
    internal fun find(key: HexSignature): Iota? = entries[key]?.iota
    fun sortedEntries(): List<Entry> = entries.values.sortedBy { it.pattern.signature.toAnglesString() }

    companion object {
        @JvmField
        val CODEC: Codec<Everbook> = RecordCodecBuilder.create { instance ->
            instance.group(
                UUIDUtil.CODEC.fieldOf("uuid").forGetter(Everbook::uuid),
                Entry.CODEC.listOf().fieldOf("entries").forGetter { book: Everbook -> book.sortedEntries() },
                HexSignature.CODEC.listOf().fieldOf("macros").forGetter { book: Everbook -> book.macros.keys() }
            ).apply(instance) { owner, data, selected ->
                Everbook(owner).apply {
                    data.forEach { entry -> entries[entry.pattern.signature] = entry }
                    macros.restore(selected)
                }
            }
        }
    }
}
