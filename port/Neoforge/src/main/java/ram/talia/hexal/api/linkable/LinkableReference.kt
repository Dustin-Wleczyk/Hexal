package ram.talia.hexal.api.linkable

import com.mojang.serialization.Codec
import com.mojang.serialization.DataResult
import com.mojang.serialization.MapCodec
import net.minecraft.core.BlockPos
import net.minecraft.core.UUIDUtil
import net.minecraft.server.level.ServerLevel
import net.minecraft.server.level.ServerPlayer
import ram.talia.hexal.common.blocks.entity.BlockEntityRelay
import ram.talia.hexal.common.entities.BaseWisp
import java.util.UUID

sealed interface LinkableReference {
    fun resolve(level: ServerLevel): ILinkable?

    data class Player(val uuid: UUID) : LinkableReference {
        override fun resolve(level: ServerLevel): PlayerLinkstore? =
            (level.getEntity(uuid) as? ServerPlayer)?.let(::PlayerLinkstore)

        companion object {
            val CODEC: MapCodec<Player> = UUIDUtil.CODEC.fieldOf("linkable").xmap(::Player, Player::uuid)
        }
    }

    data class Relay(val position: BlockPos) : LinkableReference {
        override fun resolve(level: ServerLevel): BlockEntityRelay? =
            if (level.hasChunkAt(position)) level.getBlockEntity(position) as? BlockEntityRelay else null

        companion object {
            val CODEC: MapCodec<Relay> = BlockPos.CODEC.fieldOf("linkable").xmap(::Relay, Relay::position)
        }
    }

    data class Wisp(val uuid: UUID) : LinkableReference {
        override fun resolve(level: ServerLevel): BaseWisp? = level.getEntity(uuid) as? BaseWisp

        companion object {
            val CODEC: MapCodec<Wisp> = UUIDUtil.CODEC.fieldOf("linkable").xmap(::Wisp, Wisp::uuid)
        }
    }

    companion object {
        private val TYPED_CODEC: Codec<LinkableReference> = Codec.STRING.partialDispatch(
            "type",
            { value -> DataResult.success(when (value) {
                is Player -> "hexal:linkable/player"
                is Relay -> "hexal:linkable/relay"
                is Wisp -> "hexal:linkable/entity"
            }) },
            { type ->
                when (type) {
                    "hexal:linkable/player" -> DataResult.success(Player.CODEC)
                    "hexal:linkable/relay" -> DataResult.success(Relay.CODEC)
                    "hexal:linkable/entity" -> DataResult.success(Wisp.CODEC)
                    else -> DataResult.error { "Unsupported Hexal link type: $type" }
                }
            }
        )
        // Player-only 26.3 builds wrote the UUID directly, including for the transmission target.
        val CODEC: Codec<LinkableReference> = Codec.withAlternative(
            TYPED_CODEC, UUIDUtil.CODEC, { Player(it) }
        )
    }
}
