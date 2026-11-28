package ram.talia.hexal.api.everbook

import at.petrak.hexcasting.api.casting.eval.vm.LegacyContinuationNbt
import at.petrak.hexcasting.api.casting.iota.BooleanIota
import at.petrak.hexcasting.api.casting.iota.GarbageIota
import at.petrak.hexcasting.api.casting.iota.Iota
import at.petrak.hexcasting.api.casting.iota.IotaType
import at.petrak.hexcasting.api.casting.iota.ListIota
import at.petrak.hexcasting.api.casting.iota.NullIota
import at.petrak.hexcasting.api.casting.iota.PatternIota
import at.petrak.hexcasting.api.casting.iota.Vec3Iota
import net.minecraft.core.UUIDUtil
import net.minecraft.nbt.ByteTag
import net.minecraft.nbt.CompoundTag
import net.minecraft.nbt.ListTag
import net.minecraft.nbt.LongArrayTag
import net.minecraft.nbt.StringTag
import net.minecraft.nbt.Tag
import net.minecraft.resources.RegistryOps
import net.minecraft.world.phys.Vec3
import ram.talia.moreiotas.api.casting.iota.StringIota
import java.util.UUID

internal object LegacyEverbook {
    private const val OLD_TYPE = "hexcasting:type"
    private const val OLD_DATA = "hexcasting:data"

    fun read(document: CompoundTag, owner: UUID, ops: RegistryOps<Tag>): Everbook {
        require(UUIDUtil.CODEC.parse(ops, requireNotNull(document.get("uuid"))).orThrow == owner) {
            "Original Everbook belongs to another player"
        }
        val book = Everbook(owner)
        val keys = document.keySet().filter { it != "uuid" && it != "macros" }
        for (key in keys) {
            val entry = document.getCompound(key).orElseThrow()
            val originalPattern = entry.getCompound("pattern").orElseThrow()
            val pattern = (Reader(ops).read(CompoundTag().apply {
                putString(OLD_TYPE, "hexcasting:pattern")
                put(OLD_DATA, originalPattern)
            }) as PatternIota).pattern
            val signature = pattern.signature.toAnglesString().ifEmpty { "empty" }
            require(key == signature) { "Original Everbook key disagrees with its drawing" }
            book.setIota(pattern, Reader(ops).read(entry.getCompound("iota").orElseThrow()))
        }
        val selected = document.getList("macros").orElseGet(::ListTag)
            .map { (it as StringTag).value() }.toSet()
        for (entry in book.sortedEntries()) {
            if (entry.pattern.signature.toAnglesString().ifEmpty { "empty" } in selected) {
                book.toggleMacro(entry.pattern)
            }
        }
        return book
    }

    private class Reader(private val ops: RegistryOps<Tag>) {
        private var total = 0

        fun read(iota: CompoundTag, depth: Int = 0): Iota {
            require(++total < IotaType.MAX_SERIALIZATION_TOTAL && depth < IotaType.MAX_SERIALIZATION_DEPTH) {
                "Original Everbook iota is too large"
            }
            val payload = requireNotNull(iota.get(OLD_DATA))
            return when (val type = iota.getString(OLD_TYPE).orElseThrow()) {
                "hexcasting:double", "hexcasting:pattern" -> {
                    val input = ListTag().apply { add(iota) }
                    IotaType.TYPED_CODEC.parse(ops, LegacyContinuationNbt.iotas(input).first()).orThrow
                }
                "hexcasting:boolean" -> BooleanIota((payload as ByteTag).asBoolean().orElseThrow())
                "hexcasting:vec3" -> Vec3Iota(vector(payload))
                "hexcasting:list" -> ListIota(LegacyContinuationNbt.requireList(payload, "original Everbook iota list")
                    .map { read(it as CompoundTag, depth + 1) })
                "hexcasting:null" -> NullIota()
                "hexcasting:garbage" -> GarbageIota()
                "moreiotas:string" -> StringIota.make((payload as StringTag).value())
                else -> throw IllegalArgumentException("Unsupported original Everbook iota type $type")
            }
        }

        private fun vector(payload: Tag): Vec3 {
            val point = when (payload) {
                is LongArrayTag -> {
                    val parts = payload.asLongArray
                    require(parts.size == 3)
                    Vec3(Double.fromBits(parts[0]), Double.fromBits(parts[1]), Double.fromBits(parts[2]))
                }
                is CompoundTag -> Vec3(
                    payload.getDouble("x").orElseThrow(),
                    payload.getDouble("y").orElseThrow(),
                    payload.getDouble("z").orElseThrow(),
                )
                else -> throw IllegalArgumentException("Invalid original Everbook vector")
            }
            require(point.x.isFinite() && point.y.isFinite() && point.z.isFinite())
            return point
        }
    }
}
