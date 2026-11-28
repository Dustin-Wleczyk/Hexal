package ram.talia.hexal.common.network

import at.petrak.hexcasting.api.casting.iota.IotaType
import at.petrak.hexcasting.api.pigment.FrozenPigment
import net.minecraft.network.RegistryFriendlyByteBuf
import net.minecraft.network.codec.ByteBufCodecs
import net.minecraft.network.codec.StreamCodec
import net.minecraft.network.protocol.common.custom.CustomPacketPayload
import net.minecraft.server.level.ServerLevel
import net.minecraft.world.phys.Vec3
import net.neoforged.neoforge.network.PacketDistributor
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent
import ram.talia.hexal.api.HexalAPI

data class MsgSpellParticlesS2C(val points: List<Vec3>, val single: Boolean, val pigment: FrozenPigment) : CustomPacketPayload {
    override fun type() = TYPE

    fun sendNear(world: ServerLevel, origin: Vec3) {
        for (player in world.players()) {
            if (player.distanceToSqr(origin) < 128.0 * 128.0 && player.connection.hasChannel(TYPE)) {
                PacketDistributor.sendToPlayer(player, this)
            }
        }
    }

    companion object {
        @JvmField val TYPE = CustomPacketPayload.Type<MsgSpellParticlesS2C>(HexalAPI.modLoc("spell_particles"))
        @JvmField val STREAM_CODEC: StreamCodec<RegistryFriendlyByteBuf, MsgSpellParticlesS2C> =
            StreamCodec.composite(
                Vec3.STREAM_CODEC.apply(ByteBufCodecs.list(IotaType.MAX_SERIALIZATION_TOTAL)), MsgSpellParticlesS2C::points,
                ByteBufCodecs.BOOL, MsgSpellParticlesS2C::single,
                FrozenPigment.STREAM_CODEC, MsgSpellParticlesS2C::pigment,
                ::MsgSpellParticlesS2C
            )

        @JvmStatic
        fun register(event: RegisterPayloadHandlersEvent) {
            event.registrar("1").optional().playToClient(TYPE, STREAM_CODEC)
        }
    }
}
