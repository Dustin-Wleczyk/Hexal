package ram.talia.hexal.api.casting.iota

import at.petrak.hexcasting.api.casting.eval.CastingEnvironment
import at.petrak.hexcasting.api.casting.iota.Iota
import at.petrak.hexcasting.api.casting.iota.IotaType
import com.mojang.datafixers.util.Either
import com.mojang.serialization.Codec
import com.mojang.serialization.DataResult
import com.mojang.serialization.codecs.RecordCodecBuilder
import net.minecraft.ChatFormatting
import net.minecraft.core.UUIDUtil
import net.minecraft.nbt.CompoundTag
import net.minecraft.nbt.IntTag
import net.minecraft.nbt.NbtOps
import net.minecraft.nbt.Tag
import net.minecraft.network.RegistryFriendlyByteBuf
import net.minecraft.network.chat.Component
import net.minecraft.network.codec.ByteBufCodecs
import net.minecraft.network.codec.StreamCodec
import net.minecraft.server.level.ServerLevel
import net.minecraft.world.entity.Entity
import net.minecraft.world.phys.Vec3
import java.util.Locale
import java.util.Optional
import java.util.UUID

class GateIota(val gateIndex: Int, val target: Either<Vec3, EntityAnchor>? = null) : Iota({ TYPE }) {
    data class EntityAnchor(val uuid: UUID, val name: String, val offset: Vec3) {
        constructor(entity: Entity, offset: Vec3) : this(entity.uuid, entity.name.string, offset)
    }

    val isDrifting get() = target == null
    val isLocationAnchored get() = target?.left()?.isPresent == true
    val isEntityAnchored get() = target?.right()?.isPresent == true

    fun getTargetPos(level: ServerLevel): Vec3? =
        target?.map({ it }, { anchor -> level.getEntity(anchor.uuid)?.position()?.add(anchor.offset) })

    override fun toleratesOther(that: Iota) = that is GateIota && gateIndex == that.gateIndex
    override fun hashCode() = gateIndex
    override fun isTruthy(env: CastingEnvironment?) = true

    override fun display(): Component {
        val label = Component.translatable("hexal.spelldata.gate", gateIndex)
        target?.ifLeft { label.append(" (" + format(it) + ")") }
        target?.ifRight { label.append(" (" + it.name + ", " + format(it.offset) + ")") }
        return label.withStyle(ChatFormatting.LIGHT_PURPLE)
    }

    companion object {
        private fun format(vec: Vec3) = String.format(Locale.ROOT, "%.2f, %.2f, %.2f", vec.x, vec.y, vec.z)

        private val INDEX = Codec.intRange(0, Int.MAX_VALUE - 1)
        private val ANCHOR = RecordCodecBuilder.create { instance ->
            instance.group(UUIDUtil.CODEC.fieldOf("uuid").forGetter(EntityAnchor::uuid),
                Codec.STRING.fieldOf("name").forGetter(EntityAnchor::name),
                Vec3.CODEC.fieldOf("offset").forGetter(EntityAnchor::offset)
            ).apply(instance) { uuid, name, offset -> EntityAnchor(uuid, name, offset) }
        }
        private val TARGET = Codec.either(Vec3.CODEC, ANCHOR)
        private val NATIVE = RecordCodecBuilder.mapCodec { instance ->
            instance.group(INDEX.fieldOf("index").forGetter(GateIota::gateIndex),
                TARGET.optionalFieldOf("target").forGetter { gate: GateIota -> Optional.ofNullable(gate.target) }
            ).apply(instance) { index, target -> GateIota(index, target.orElse(null)) }
        }
        private val LEGACY = Codec.PASSTHROUGH.comapFlatMap(
            { data -> decodeLegacy(data.convert(NbtOps.INSTANCE).value) },
            { _: GateIota -> throw UnsupportedOperationException("Gate iotas only encode to native data") }
        ).fieldOf("data")
        private val ANCHOR_STREAM = StreamCodec.composite(
            UUIDUtil.STREAM_CODEC, EntityAnchor::uuid,
            ByteBufCodecs.STRING_UTF8, EntityAnchor::name,
            Vec3.STREAM_CODEC, EntityAnchor::offset
        ) { uuid, name, offset -> EntityAnchor(uuid, name, offset) }
        private val STREAM: StreamCodec<RegistryFriendlyByteBuf, GateIota> = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, GateIota::gateIndex,
            ByteBufCodecs.optional(ByteBufCodecs.either(Vec3.STREAM_CODEC, ANCHOR_STREAM)),
            { gate -> Optional.ofNullable(gate.target) }
        ) { index, target -> GateIota(index, target.orElse(null)) }

        @JvmField
        val TYPE: IotaType<GateIota> = object : IotaType<GateIota>() {
            override fun codec() = com.mojang.serialization.MapCodec.assumeMapUnsafe(
                Codec.withAlternative(NATIVE.codec(), LEGACY.codec()))
            override fun streamCodec() = STREAM
            override fun color() = 0xffff55ff.toInt()
        }

        private fun decodeLegacy(tag: Tag): DataResult<GateIota> {
            if (tag is IntTag) return INDEX.parse(NbtOps.INSTANCE, tag).map { GateIota(it) }
            if (tag !is CompoundTag) return DataResult.error { "Invalid legacy Hexal gate payload" }
            return tag.read("index", INDEX).map { index ->
                when (tag.getIntOr("target_type", 0)) {
                    0 -> DataResult.success(GateIota(index))
                    1, 2 -> {
                        val x = tag.getDouble("target_x").orElse(null)
                        val y = tag.getDouble("target_y").orElse(null)
                        val z = tag.getDouble("target_z").orElse(null)
                        if (x == null || y == null || z == null) return@map DataResult.error<GateIota> { "Missing legacy gate vector" }
                        val vector = Vec3(x, y, z)
                        if (tag.getIntOr("target_type", 0) == 1) DataResult.success(GateIota(index, Either.left(vector)))
                        else tag.read("target_uuid", UUIDUtil.CODEC).map { uuid ->
                            DataResult.success(GateIota(index, Either.right(EntityAnchor(uuid, tag.getStringOr("target_name", ""), vector))))
                        }.orElseGet { DataResult.error { "Missing legacy gate anchor UUID" } }
                    }
                    else -> DataResult.error { "Unknown legacy gate anchor type" }
                }
            }.orElseGet { DataResult.error { "Missing legacy gate index" } }
        }
    }
}
