package ram.talia.hexal

import at.petrak.hexcasting.api.misc.MediaConstants
import net.neoforged.fml.ModContainer
import net.minecraft.resources.Identifier
import net.neoforged.fml.config.ModConfig
import net.neoforged.neoforge.common.ModConfigSpec

object MoteConfig {
    private val builder = ModConfigSpec.Builder().push("itemSpells")
    private val bindCost = builder.defineInRange("bindStorageCost", 32.0, 0.0001, 10000.0)
    private val temporaryCost = builder.defineInRange("bindTemporaryStorageCost", 0.001, 0.0001, 10000.0)
    private val makeCost = builder.defineInRange("makeItemCost", 0.1, 0.0001, 10000.0)
    private val returnCost = builder.defineInRange("returnItemCost", 0.1, 0.0001, 10000.0)
    private val craftCost = builder.defineInRange("craftItemCost", 0.1, 0.0001, 10000.0)
    private val tradeCost = builder.defineInRange("tradeItemCost", 0.1, 0.0001, 10000.0)
    private val useOnCost = builder.defineInRange("useItemOnCost", 0.125, 0.0001, 10000.0)
    private val maxReturns = builder.defineInRange("maxItemsReturned", 32000, 640, 64000)
    private val maxRecords = builder.defineInRange("maxRecordsInMediafiedStorage", 1023, 128, 16384)
    private val linkSpells = builder.pop().push("linkSpells")
    private val link = linkSpells.defineInRange("linkCost", 5.0, 0.0001, 10000.0)
    private val unlink = linkSpells.defineInRange("unlinkCost", 2.0, 0.0001, 10000.0)
    private val send = linkSpells.defineInRange("sendIotaCost", 0.01, 0.0001, 10000.0)
    private val gateSpells = linkSpells.pop().push("gateSpells")
    private val makeGate = gateSpells.defineInRange("makeGateCost", 320.0, 0.0001, 10000.0)
    private val markGate = gateSpells.defineInRange("markGateCost", 0.05, 0.0001, 10000.0)
    private val closeGate = gateSpells.defineInRange("closeGateCost", 2.5, 0.0001, 10000.0)
    private val gateDistance = gateSpells.defineInRange("closeGateDistanceCostFactor", 0.1, 0.0001, 10000.0)
    private val gateOffset = gateSpells.defineInRange("maxGateOffset", 32.0, 1.0, 96.0)
    private val wispSpells = gateSpells.pop().push("wispSpells")
    private val summonTicking = wispSpells.defineInRange("summonTickingWispCost", 3.0, 0.0001, 10000.0)
    private val summonProjectile = wispSpells.defineInRange("summonProjectileWispCost", 1.7, 0.0001, 10000.0)
    private val summonProjectileMin = wispSpells.defineInRange("summonProjectileWispMinCost", 0.5, 0.0001, 10000.0)
    private val consumeOwn = wispSpells.defineInRange("consumeWispOwnCost", 5.0, 0.0001, 10000.0)
    private val consumeOthers = wispSpells.defineInRange("consumeWispOthersCostPerMedia", 1.5, 1.0, 20.0)
    private val seonSet = wispSpells.defineInRange("seonWispSetCost", 50.0, 0.0001, 10000.0)
    private val speedSet = wispSpells.defineInRange("moveSpeedSetCost", 1.0, 0.0001, 10000.0)
    private val upkeep = wispSpells.pop().push("wispUpkeep")
    private val tickingUpkeep = upkeep.defineInRange("tickingWispUpkeepPerTick", 0.65 / 20, 0.0001, 10000.0)
    private val projectileUpkeep = upkeep.defineInRange("projectileWispUpkeepPerTick", 0.325 / 20, 0.0001, 10000.0)
    private val inactiveDiscount = upkeep.defineInRange("untriggeredWispUpkeepDiscount", 0.77, 0.0, 1.0)
    private val linkUpkeep = upkeep.defineInRange("linkUpkeepPerTick", 0.01 / 20, 0.0, 10000.0)
    private val playerScale = upkeep.defineInRange("storingPlayerCostScaleFactor", 20.0, 1.0, 10000.0)
    private val seonDiscount = upkeep.defineInRange("seonDiscountFactor", 20.0, 1.0, 10000.0)
    private val mediaFlow = upkeep.defineInRange("mediaFlowRateOverLink", 0.01, 0.0, 0.1)
    private val worldgen = upkeep.pop().push("worldgen")
    private val slipwayGeodes = worldgen.define("generateSlipwayGeodes", true)
    private val miscSpells = worldgen.pop().push("miscSpells")
    private val placeType = miscSpells.defineInRange("placeTypeCost", 0.125, 0.0001, 10000.0)
    private val smelt = miscSpells.defineInRange("smeltCost", 0.75, 0.0001, 10000.0)
    private val fallingBlock = miscSpells.defineInRange("fallingBlockCost", 1.5, 0.0001, 10000.0)
    private val freeze = miscSpells.defineInRange("freezeCost", 1.0, 0.0001, 10000.0)
    private val particles = miscSpells.defineInRange("particlesCost", 0.002, 0.0001, 10000.0)
    private val greatSpells = miscSpells.pop().push("greatSpells")
    private val tickConstant = greatSpells.defineInRange("tickConstantCost", 0.1, 0.0001, 10000.0)
    private val tickPerUse = greatSpells.defineInRange("tickCostPerTicked", 0.001, 0.0001, 10000.0)
    private val tickRandomInverseChance = greatSpells.defineInRange("tickRandomTickIProb", 1365, 600, 2100)
    private val accelerateDenyList = greatSpells.defineListAllowEmpty(
        "accelerateDenyList", listOf("hexcasting:impetus_look", "create:deployer"),
        { "minecraft:air" }, { it is String && Identifier.tryParse(it) != null }
    )
    private val spec = greatSpells.pop().build()

    val tickConstantCost get() = (tickConstant.get() * MediaConstants.DUST_UNIT).toLong()
    val tickCostPerTicked get() = (tickPerUse.get() * MediaConstants.DUST_UNIT).toLong()
    val tickRandomTickIProb get() = tickRandomInverseChance.get()
    fun isAccelerateAllowed(block: Identifier) = accelerateDenyList.get().none { Identifier.tryParse(it) == block }

    val placeTypeCost get() = (placeType.get() * MediaConstants.DUST_UNIT).toLong()
    val particlesCost get() = (particles.get() * MediaConstants.DUST_UNIT).toLong()
    val fallingBlockCost get() = (fallingBlock.get() * MediaConstants.DUST_UNIT).toLong()
    val freezeCost get() = (freeze.get() * MediaConstants.DUST_UNIT).toLong()
    val smeltCost get() = (smelt.get() * MediaConstants.DUST_UNIT).toLong()

    val generateSlipwayGeodes get() = slipwayGeodes.get()

    val wispSummonTicking get() = (summonTicking.get() * MediaConstants.DUST_UNIT).toLong()
    val wispSummonProjectile get() = (summonProjectile.get() * MediaConstants.DUST_UNIT).toLong()
    val wispSummonProjectileMin get() = (summonProjectileMin.get() * MediaConstants.DUST_UNIT).toLong()
    val wispMoveSpeedSet get() = (speedSet.get() * MediaConstants.DUST_UNIT).toLong()
    val wispTickingUpkeep get() = (tickingUpkeep.get() * MediaConstants.DUST_UNIT).toLong()
    val wispProjectileUpkeep get() = (projectileUpkeep.get() * MediaConstants.DUST_UNIT).toLong()
    val wispInactiveDiscount get() = inactiveDiscount.get()
    val wispLinkUpkeep get() = (linkUpkeep.get() * MediaConstants.DUST_UNIT).toLong()
    val wispPlayerScale get() = playerScale.get()
    val consumeWispOwnCost get() = (consumeOwn.get() * MediaConstants.DUST_UNIT).toLong()
    val consumeWispOthersCostPerMedia get() = consumeOthers.get()
    val seonWispSetCost get() = (seonSet.get() * MediaConstants.DUST_UNIT).toLong()
    val wispSeonDiscount get() = seonDiscount.get()
    val wispMediaFlow get() = mediaFlow.get()

    val makeGateCost get() = (makeGate.get() * MediaConstants.DUST_UNIT).toLong()
    val markGateCost get() = (markGate.get() * MediaConstants.DUST_UNIT).toLong()
    val closeGateCost get() = (closeGate.get() * MediaConstants.DUST_UNIT).toLong()
    val closeGateDistanceCostFactor get() = (gateDistance.get() * MediaConstants.DUST_UNIT).toLong()
    val maxGateOffset get() = gateOffset.get()

    val linkCost get() = (link.get() * MediaConstants.DUST_UNIT).toLong()
    val unlinkCost get() = (unlink.get() * MediaConstants.DUST_UNIT).toLong()
    val sendIotaCost get() = (send.get() * MediaConstants.DUST_UNIT).toLong()

    val bindStorageCost get() = (bindCost.get() * MediaConstants.DUST_UNIT).toLong()
    val bindTemporaryStorageCost get() = (temporaryCost.get() * MediaConstants.DUST_UNIT).toLong()
    val makeItemCost get() = (makeCost.get() * MediaConstants.DUST_UNIT).toLong()
    val returnItemCost get() = (returnCost.get() * MediaConstants.DUST_UNIT).toLong()
    val craftItemCost get() = (craftCost.get() * MediaConstants.DUST_UNIT).toLong()
    val tradeItemCost get() = (tradeCost.get() * MediaConstants.DUST_UNIT).toLong()
    val useItemOnCost get() = (useOnCost.get() * MediaConstants.DUST_UNIT).toLong()
    val maxItemsReturned get() = maxReturns.get()
    val maxRecordsInMediafiedStorage get() = maxRecords.get()

    fun register(container: ModContainer) = container.registerConfig(ModConfig.Type.SYNCED, spec)
}
