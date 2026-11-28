package ram.talia.hexal.client

import ram.talia.hexal.client.blocks.BlockEntityRelayRenderer
import net.neoforged.api.distmarker.Dist
import net.neoforged.bus.api.SubscribeEvent
import net.neoforged.fml.common.EventBusSubscriber
import net.neoforged.neoforge.client.event.EntityRenderersEvent
import ram.talia.hexal.HexalNative
import ram.talia.hexal.api.HexalAPI
import ram.talia.hexal.client.blocks.BlockEntityMediafiedStorageRenderer

@EventBusSubscriber(modid = HexalAPI.MOD_ID, value = [Dist.CLIENT])
object HexalClient {
    @JvmStatic
    @SubscribeEvent
    fun registerRenderers(event: EntityRenderersEvent.RegisterRenderers) {
        event.registerEntityRenderer(HexalNative.WANDERING_WISP.get(), ::WispRenderer)
        event.registerEntityRenderer(HexalNative.TICKING_WISP.get(), ::WispRenderer)
        event.registerEntityRenderer(HexalNative.PROJECTILE_WISP.get(), ::WispRenderer)
        event.registerBlockEntityRenderer(HexalNative.RELAY_ENTITY.get()) { context ->
            BlockEntityRelayRenderer(context)
        }
        event.registerBlockEntityRenderer(HexalNative.STORAGE_ENTITY.get()) { BlockEntityMediafiedStorageRenderer() }
    }
}
