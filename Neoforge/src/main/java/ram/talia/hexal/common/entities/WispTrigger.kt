package ram.talia.hexal.common.entities

import com.mojang.serialization.Codec
import com.mojang.serialization.codecs.RecordCodecBuilder
import net.minecraft.util.StringRepresentable

data class WispTrigger(val kind: Kind, val tick: Long = 0) {
    enum class Kind(private val id: String) : StringRepresentable {
        TICK("tick"), COMM("comm"), MOVE("move");
        override fun getSerializedName() = id
    }

    fun ready(wisp: BaseCastingWisp): Boolean = when (kind) {
        Kind.TICK -> wisp.linkLevel.gameTime >= tick
        Kind.COMM -> wisp.numRemainingIota() > 0
        Kind.MOVE -> wisp is TickingWisp && wisp.reachedTargetPos()
    }

    companion object {
        val CODEC = RecordCodecBuilder.create { instance ->
            instance.group(StringRepresentable.fromEnum(Kind::values).fieldOf("kind").forGetter(WispTrigger::kind),
                Codec.LONG.optionalFieldOf("tick", 0L).forGetter(WispTrigger::tick)
            ).apply(instance, ::WispTrigger)
        }
    }
}
