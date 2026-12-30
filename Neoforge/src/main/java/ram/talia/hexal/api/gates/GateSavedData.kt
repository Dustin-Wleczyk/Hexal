package ram.talia.hexal.api.gates

import com.mojang.logging.LogUtils
import com.mojang.serialization.Codec
import com.mojang.serialization.DataResult
import com.mojang.serialization.codecs.RecordCodecBuilder
import net.minecraft.core.UUIDUtil
import net.minecraft.nbt.NbtAccounter
import net.minecraft.nbt.NbtIo
import net.minecraft.nbt.NbtOps
import net.minecraft.server.level.ServerLevel
import net.minecraft.world.entity.Entity
import net.minecraft.world.level.Level
import net.minecraft.world.level.dimension.DimensionType
import net.minecraft.world.level.saveddata.SavedData
import net.minecraft.world.level.saveddata.SavedDataType
import net.minecraft.world.level.storage.LevelResource
import ram.talia.hexal.api.HexalAPI
import java.io.IOException
import java.nio.file.Files
import java.util.UUID

class GateSavedData private constructor(next: Int, marks: Map<Int, List<UUID>>) : SavedData() {
    private val marked = marks.mapValuesTo(linkedMapOf()) { (_, values) -> values.toMutableSet() }
    private var nextIndex = maxOf(next, (marks.keys.maxOrNull() ?: -1).let { if (it == Int.MAX_VALUE) it else it + 1 })

    fun allocate(): Int {
        check(nextIndex < Int.MAX_VALUE) { "Hexal has exhausted its gate indices" }
        setDirty()
        return nextIndex++
    }

    fun count(index: Int) = marked[index]?.size ?: 0

    fun contains(index: Int, entity: Entity) = marked[index]?.contains(entity.uuid) == true

    fun mark(index: Int, entity: Entity) {
        if (index < 0 || index == Int.MAX_VALUE) return
        if (index >= nextIndex) {
            nextIndex = index + 1
            setDirty()
        }
        if (marked.getOrPut(index, ::linkedSetOf).add(entity.uuid)) setDirty()
    }

    fun unmark(index: Int, entity: Entity) {
        val marks = marked[index] ?: return
        if (marks.remove(entity.uuid)) {
            if (marks.isEmpty()) marked.remove(index)
            setDirty()
        }
    }

    fun clear(index: Int) {
        if (marked.remove(index) != null) setDirty()
    }

    fun loadedEntities(index: Int, level: ServerLevel): Set<Entity> =
        marked[index].orEmpty().mapNotNullTo(linkedSetOf(), level::getEntity)

    companion object {
        private val INDEX_KEY = Codec.STRING.comapFlatMap(
            { key -> key.toIntOrNull()?.takeIf { it >= 0 }?.let(DataResult<Int>::success)
                ?: DataResult.error { "Invalid Hexal gate index: $key" } },
            Int::toString
        )
        private val MARKS = Codec.unboundedMap(INDEX_KEY, UUIDUtil.CODEC.listOf())
        private val CODEC = RecordCodecBuilder.create { instance ->
            instance.group(
                Codec.intRange(0, Int.MAX_VALUE).optionalFieldOf("hexal:current_gate_num", 0)
                    .forGetter { data: GateSavedData -> data.nextIndex },
                MARKS.optionalFieldOf("hexal:marked", emptyMap())
                    .forGetter { data: GateSavedData -> data.marked.mapValues { (_, marks) -> marks.toList() } }
            ).apply(instance, ::GateSavedData)
        }
        private val TYPE = SavedDataType(
            HexalAPI.modLoc("hexal_gate_manager"), { _: ServerLevel? -> GateSavedData(0, emptyMap()) }, { _: ServerLevel? -> CODEC }
        )
        private val LOGGER = LogUtils.getLogger()
        private const val LEGACY_FILE = "hexal_gate_manager.dat"

        @JvmStatic
        fun get(level: ServerLevel): GateSavedData {
            val storage = level.server.overworld().dataStorage
            storage.get(TYPE)?.let { return it }
            val root = level.server.getWorldPath(LevelResource.ROOT)
            val folders = listOf(DimensionType.getStorageFolder(Level.OVERWORLD, root).resolve("data"), root.resolve("data"))
            for (folder in folders) {
                val path = folder.resolve(LEGACY_FILE)
                if (!Files.isRegularFile(path)) continue
                try {
                    val original = NbtIo.readCompressed(path, NbtAccounter.create(32L * 1024 * 1024))
                    val data = original.getCompound("data").orElse(null) ?: continue
                    val restored = CODEC.parse(NbtOps.INSTANCE, data)
                        .resultOrPartial { LOGGER.warn("Could not fully read original Hexal gate state at {}: {}", path, it) }
                        .orElse(null) ?: continue
                    storage.set(TYPE, restored)
                    restored.setDirty()
                    return restored
                } catch (error: IOException) {
                    LOGGER.warn("Could not read original Hexal gate state at {}", path, error)
                }
            }
            return storage.computeIfAbsent(TYPE)
        }
    }
}
