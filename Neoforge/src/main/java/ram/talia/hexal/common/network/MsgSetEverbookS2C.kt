package ram.talia.hexal.common.network

import net.minecraft.network.RegistryFriendlyByteBuf
import net.minecraft.network.codec.ByteBufCodecs
import net.minecraft.network.codec.StreamCodec
import net.minecraft.network.protocol.common.custom.CustomPacketPayload
import net.minecraft.server.level.ServerPlayer
import net.neoforged.neoforge.network.PacketDistributor
import ram.talia.hexal.api.HexalAPI
import ram.talia.hexal.api.everbook.Everbook

data class MsgSetEverbookS2C(val book: Everbook) : CustomPacketPayload {
    override fun type() = TYPE

    companion object {
        @JvmField val TYPE = CustomPacketPayload.Type<MsgSetEverbookS2C>(HexalAPI.modLoc("everbook_snapshot"))
        @JvmField val STREAM_CODEC: StreamCodec<RegistryFriendlyByteBuf, MsgSetEverbookS2C> =
            ByteBufCodecs.fromCodecWithRegistries(Everbook.CODEC).map(::MsgSetEverbookS2C, MsgSetEverbookS2C::book)

        @JvmStatic
        fun send(owner: ServerPlayer, book: Everbook) {
            if (owner.uuid == book.uuid && owner.connection?.hasChannel(TYPE) == true) {
                PacketDistributor.sendToPlayer(owner, MsgSetEverbookS2C(book))
            }
        }
    }
}
