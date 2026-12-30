package ram.talia.hexal.common.network

import net.minecraft.network.RegistryFriendlyByteBuf
import net.minecraft.network.codec.ByteBufCodecs
import net.minecraft.network.codec.StreamCodec
import net.minecraft.network.protocol.common.custom.CustomPacketPayload
import net.minecraft.server.level.ServerPlayer
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent
import ram.talia.hexal.api.HexalAPI
import ram.talia.hexal.api.everbook.Everbook
import ram.talia.hexal.api.everbook.EverbookSavedData
import ram.talia.hexal.common.casting.actions.everbook.EverbookActions

/** Offer the portable book to a world on first join. The sender's own UUID is authoritative. */
data class MsgSendEverbookC2S(val book: Everbook) : CustomPacketPayload {
    override fun type() = TYPE

    private fun accept(player: ServerPlayer) {
        if (book.uuid != player.uuid) return
        val data = EverbookSavedData.get(player.level())
        val own = data.find(player.uuid)
        if (own != null) {
            MsgSetEverbookS2C.send(player, own)
            return
        }
        val portable = book.sortedEntries().all { EverbookActions.canImport(it.iota, player) }
        if (portable) MsgSetEverbookS2C.send(player, data.importIfAbsent(book))
    }

    companion object {
        @JvmField val TYPE = CustomPacketPayload.Type<MsgSendEverbookC2S>(HexalAPI.modLoc("everbook_offer"))
        @JvmField val STREAM_CODEC: StreamCodec<RegistryFriendlyByteBuf, MsgSendEverbookC2S> =
            ByteBufCodecs.fromCodecWithRegistries(Everbook.CODEC).map(::MsgSendEverbookC2S, MsgSendEverbookC2S::book)

        @JvmStatic
        fun register(event: RegisterPayloadHandlersEvent) {
            event.registrar("1").optional()
                .playToClient(MsgSetEverbookS2C.TYPE, MsgSetEverbookS2C.STREAM_CODEC)
                .playToServer(TYPE, STREAM_CODEC) { message, context ->
                    (context.player() as? ServerPlayer)?.let(message::accept)
                }
        }
    }
}
