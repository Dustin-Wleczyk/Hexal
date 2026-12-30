package ram.talia.hexal

import at.petrak.hexcasting.api.HexRegistries
import at.petrak.hexcasting.api.casting.eval.vm.ImageComponentType
import at.petrak.hexcasting.common.lib.HexCreativeTabs
import com.mojang.serialization.Codec
import net.minecraft.network.codec.ByteBufCodecs
import net.minecraft.core.UUIDUtil
import net.minecraft.core.registries.Registries
import net.minecraft.resources.ResourceKey
import net.minecraft.world.entity.Entity
import net.minecraft.world.entity.EntityType
import net.minecraft.world.entity.MobCategory
import net.neoforged.neoforge.event.tick.ServerTickEvent
import net.neoforged.neoforge.event.server.ServerStoppedEvent
import ram.talia.hexal.api.HexalAPI
import ram.talia.hexal.api.casting.wisp.WispCastingManager
import ram.talia.hexal.common.entities.TickingWisp
import ram.talia.hexal.common.entities.WanderingWisp
import ram.talia.hexal.common.blocks.BlockSlipway
import ram.talia.hexal.common.blocks.entity.BlockEntitySlipway
import net.minecraft.world.level.material.PushReaction
import ram.talia.hexal.common.levelgen.feature.SlipwayGeodeFeature
import ram.talia.hexal.common.entities.ProjectileWisp
import ram.talia.hexal.common.recipe.FreezeRecipe
import ram.talia.hexal.common.lib.hex.UtilityActions
import ram.talia.hexal.common.lib.hex.WispActions
import net.minecraft.world.level.block.SoundType
import net.minecraft.world.level.block.entity.BlockEntityType
import net.minecraft.world.level.block.state.BlockBehaviour
import java.util.function.UnaryOperator
import net.minecraft.world.level.material.MapColor
import net.neoforged.bus.api.IEventBus
import net.neoforged.fml.ModContainer
import net.neoforged.fml.common.Mod
import net.neoforged.neoforge.common.NeoForge
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent
import net.neoforged.neoforge.event.tick.PlayerTickEvent
import net.minecraft.server.level.ServerPlayer
import ram.talia.hexal.api.linkable.PlayerLinkstore
import ram.talia.hexal.common.lib.hex.LinkActions
import ram.talia.hexal.common.lib.hex.GateActions
import ram.talia.hexal.common.casting.actions.everbook.EverbookActions
import ram.talia.hexal.common.network.MsgSendEverbookC2S
import ram.talia.hexal.common.network.MsgSpellParticlesS2C
import ram.talia.hexal.common.casting.arithmetics.GateArithmetic
import net.neoforged.neoforge.registries.DeferredRegister
import ram.talia.hexal.api.HexalAPI.MOD_ID
import ram.talia.hexal.common.blocks.BlockMediafiedStorage
import ram.talia.hexal.common.blocks.BlockRelay
import ram.talia.hexal.common.items.ItemRelay
import ram.talia.hexal.common.blocks.entity.BlockEntityRelay
import ram.talia.hexal.common.blocks.entity.BlockEntityMediafiedStorage
import ram.talia.hexal.common.casting.arithmetics.MoteArithmetic
import ram.talia.hexal.common.lib.hex.HexalIotaTypes
import ram.talia.hexal.common.lib.hex.MoteActions

@Mod(MOD_ID)
class HexalNative(bus: IEventBus, container: ModContainer) {
    init {
        MoteConfig.register(container)
        FreezeRecipe.register(bus)
        if (net.neoforged.fml.ModList.get().isLoaded("modonomicon"))
            ram.talia.hexal.interop.modonomicon.EverbookGuidePage.register()
        blocks.register(bus)
        items.register(bus)
        blockEntities.register(bus)
        entities.register(bus)
        features.register(bus)
        components.register(bus)
        val types = DeferredRegister.create(HexRegistries.IOTA_TYPE, MOD_ID)
        types.register("item") { -> HexalIotaTypes.MOTE }
        types.register("gate") { -> HexalIotaTypes.GATE }
        types.register(bus)
        val arithmetic = DeferredRegister.create(HexRegistries.ARITHMETIC, MOD_ID)
        arithmetic.register("mote_ops") { -> MoteArithmetic }
        arithmetic.register("gate") { -> GateArithmetic }
        arithmetic.register(bus)
        val actions = DeferredRegister.create(HexRegistries.ACTION, MOD_ID)
        MoteActions.register(actions)
        LinkActions.register(actions)
        GateActions.register(actions)
        EverbookActions.register(actions)
        bus.addListener(MsgSendEverbookC2S::register)
        bus.addListener(MsgSpellParticlesS2C::register)
        WispActions.register(actions)
        UtilityActions.register(actions)
        NeoForge.EVENT_BUS.addListener { event: ServerTickEvent.Post -> WispCastingManager.execute(event.server) }
        NeoForge.EVENT_BUS.addListener { event: ServerStoppedEvent -> WispCastingManager.stop(event.server) }
        NeoForge.EVENT_BUS.addListener { event: PlayerTickEvent.Post ->
            (event.entity as? ServerPlayer)?.let(PlayerLinkstore::checkLinks)
        }
        actions.register(bus)

        bus.addListener { event: BuildCreativeModeTabContentsEvent ->
            if (event.tab == HexCreativeTabs.HEX.value()) {
                event.accept(STORAGE_ITEM.get())
                event.accept(RELAY_ITEM.get())
            }
        }
    }

    companion object {
        private val blocks = DeferredRegister.createBlocks(MOD_ID)
        private val items = DeferredRegister.createItems(MOD_ID)
        private val blockEntities = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, MOD_ID)
        private val entities = DeferredRegister.create(Registries.ENTITY_TYPE, MOD_ID)
        private fun <T : Entity> registerWisp(id: String, factory: EntityType.EntityFactory<T>) = entities.register(id) { ->
            EntityType.Builder.of(factory, MobCategory.MISC).sized(0.5f, 0.5f).clientTrackingRange(32).updateInterval(1)
                .build(ResourceKey.create(Registries.ENTITY_TYPE, HexalAPI.modLoc(id)))
        }

        val TICKING_WISP = registerWisp("wisp/ticking", ::TickingWisp)
        val WANDERING_WISP = registerWisp("wisp/wandering", ::WanderingWisp)
        val PROJECTILE_WISP = registerWisp("wisp/projectile", ::ProjectileWisp)
        private val features = DeferredRegister.create(Registries.FEATURE_TYPE, MOD_ID)
        val SLIPWAY_GEODE = features.register("slipway_geode") { -> SlipwayGeodeFeature.CODEC }
        private val components = DeferredRegister.create(HexRegistries.IMAGE_COMPONENT, MOD_ID)

        val SLIPWAY = blocks.registerBlock("slipway", ::BlockSlipway,
            UnaryOperator<BlockBehaviour.Properties> {
                it.pushReaction(PushReaction.IMMOVEABLE).noLootTable().strength(-1.0f, 3600000.0f).noCollision().noOcclusion()
            })
        val SLIPWAY_ENTITY = blockEntities.register("slipway") { ->
            BlockEntityType(BlockEntityType.BlockEntitySupplier(::BlockEntitySlipway), SLIPWAY.get())
        }

        val STORAGE = blocks.registerBlock("mediafied_storage", ::BlockMediafiedStorage,
            UnaryOperator<BlockBehaviour.Properties> {
                it.mapColor(MapColor.COLOR_PURPLE).sound(SoundType.AMETHYST).noOcclusion().strength(30f)
            })
        val STORAGE_ITEM = items.registerSimpleBlockItem(STORAGE)
        val STORAGE_ENTITY = blockEntities.register("mediafied_storage") { ->
            BlockEntityType(BlockEntityType.BlockEntitySupplier(::BlockEntityMediafiedStorage), STORAGE.get())
        }
        val RELAY = blocks.registerBlock("relay", ::BlockRelay,
            UnaryOperator<BlockBehaviour.Properties> {
                it.mapColor(MapColor.COLOR_PURPLE).sound(SoundType.AMETHYST).noOcclusion().strength(3f)
            })
        val RELAY_ITEM = items.registerItem("relay", ::ItemRelay)
        val RELAY_ENTITY = blockEntities.register("relay") { ->
            BlockEntityType(BlockEntityType.BlockEntitySupplier(::BlockEntityRelay), RELAY.get())
        }

        val TIMES_TICKED = components.register("times_ticked") { ->
            ImageComponentType<Map<String, Int>>(
                Codec.unboundedMap(Codec.STRING, Codec.intRange(0, Int.MAX_VALUE)),
                ByteBufCodecs.map(::HashMap, ByteBufCodecs.STRING_UTF8, ByteBufCodecs.VAR_INT)
            )
        }

        val TEMPORARY_STORAGE = components.register("temporary_mote_storage") { ->
            ImageComponentType(UUIDUtil.CODEC, UUIDUtil.STREAM_CODEC, false)
        }
    }
}
