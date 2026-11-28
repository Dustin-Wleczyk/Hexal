package ram.talia.hexal.client.everbook

import com.mojang.logging.LogUtils
import net.minecraft.client.Minecraft
import net.neoforged.api.distmarker.Dist
import net.neoforged.bus.api.SubscribeEvent
import net.neoforged.fml.common.EventBusSubscriber
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent
import net.neoforged.neoforge.client.network.event.RegisterClientPayloadHandlersEvent
import net.neoforged.neoforge.client.network.ClientPacketDistributor
import ram.talia.hexal.api.HexalAPI
import ram.talia.hexal.api.everbook.Everbook
import ram.talia.hexal.api.everbook.PortableEverbook
import ram.talia.hexal.common.network.MsgSendEverbookC2S
import ram.talia.hexal.common.network.MsgSetEverbookS2C

@EventBusSubscriber(modid = HexalAPI.MOD_ID, value = [Dist.CLIENT])
object ClientEverbook {
    var current: Everbook? = null
        private set
    private val logger = LogUtils.getLogger()

    @JvmStatic
    @SubscribeEvent
    fun register(event: RegisterClientPayloadHandlersEvent) {
        event.register(MsgSetEverbookS2C.TYPE) { message, context ->
            val player = context.player()
            if (message.book.uuid == player.uuid) {
                current = message.book
                try {
                    PortableEverbook.save(Minecraft.getInstance().gameDirectory.toPath(),
                        message.book, player.level().registryAccess())
                } catch (error: Exception) {
                    logger.warn("Failed to save portable Everbook", error)
                }
            }
        }
    }

    @JvmStatic
    @SubscribeEvent
    fun join(event: ClientPlayerNetworkEvent.LoggingIn) {
        current = null
        val listener = event.player.connection
        if (!listener.hasChannel(MsgSendEverbookC2S.TYPE)) return
        val owner = event.player.uuid
        val book = try {
            PortableEverbook.load(Minecraft.getInstance().gameDirectory.toPath(),
                owner, event.player.level().registryAccess())
        } catch (error: Exception) {
            logger.warn("Failed to read portable Everbook", error)
            return
        }
        if (book.uuid == owner) ClientPacketDistributor.sendToServer(MsgSendEverbookC2S(book))
    }

    @JvmStatic
    @SubscribeEvent
    fun disconnect(event: ClientPlayerNetworkEvent.LoggingOut) {
        current = null
    }
}
