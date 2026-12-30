package ram.talia.hexal.common.levelgen.feature

import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import com.mojang.serialization.MapCodec
import net.minecraft.util.RandomSource
import net.minecraft.world.level.WorldGenLevel
import net.minecraft.world.level.chunk.ChunkGenerator
import net.minecraft.world.level.levelgen.feature.GeodeFeature
import java.util.function.Predicate
import net.minecraft.util.Mth
import net.minecraft.world.level.block.Blocks
import net.minecraft.world.level.block.BuddingAmethystBlock
import net.minecraft.world.level.block.state.properties.BlockStateProperties
import net.minecraft.world.level.levelgen.LegacyRandomSource
import net.minecraft.world.level.levelgen.WorldgenRandom
import net.minecraft.world.level.levelgen.feature.Feature
import net.minecraft.world.level.levelgen.synth.NormalNoise
import net.minecraft.world.phys.Vec3
import ram.talia.hexal.HexalNative
import ram.talia.hexal.MoteConfig
import kotlin.math.sqrt

/** Hexal geode distribution, using the vanilla geode configuration and a slipway at the chamber centroid. */
class SlipwayGeodeFeature(private val config: GeodeFeature) : Feature {
    override fun codec() = CODEC

    override fun place(level: WorldGenLevel, generator: ChunkGenerator, random: RandomSource, origin: BlockPos): Boolean {
        if (!MoteConfig.generateSlipwayGeodes) return false
        val blocks = config.blockSettings()
        val layers = config.layerSettings()
        val crack = config.crackSettings()
        val points = config.distributionPoints().sample(random)
        val width = points.toDouble() / config.outerWallDistance().maxInclusive()
        val noise = NormalNoise.createParity(-4, 1.0).create(WorldgenRandom(LegacyRandomSource(level.seed)))
        val filling = 1.0 / sqrt(layers.filling)
        val inner = 1.0 / sqrt(layers.innerLayer + width)
        val middle = 1.0 / sqrt(layers.middleLayer + width)
        val outer = 1.0 / sqrt(layers.outerLayer + width)
        val crackThreshold = 1.0 / sqrt(crack.baseCrackSize + random.nextDouble() / 2.0 + if (points > 3) width else 0.0)
        val cracked = random.nextFloat() < crack.generateCrackChance

        var invalid = 0
        val distribution = List(points) {
            val point = origin.offset(config.outerWallDistance().sample(random), config.outerWallDistance().sample(random),
                config.outerWallDistance().sample(random))
            val state = level.getBlockState(point)
            if ((state.isAir || state.`is`(blocks.invalidBlocks())) && ++invalid > config.invalidBlocksThreshold()) {
                return false
            }
            point to config.pointOffset().sample(random)
        }
        val crackPoints = if (cracked) {
            val distance = points * 2 + 1
            val (x, z) = when (random.nextInt(4)) {
                0 -> distance to 0
                1 -> 0 to distance
                2 -> distance to distance
                else -> 0 to 0
            }
            listOf(7, 5, 1).map { y -> origin.offset(x, y, z) }
        } else emptyList()
        val replaceable = Predicate<net.minecraft.world.level.block.state.BlockState> { !it.`is`(blocks.cannotReplace()) }
        val crystalHosts = mutableListOf<BlockPos>()
        var chamberSum = Vec3.ZERO
        var chamberSize = 0

        for (pos in BlockPos.betweenClosed(origin.offset(config.minGenOffset(), config.minGenOffset(), config.minGenOffset()),
            origin.offset(config.maxGenOffset(), config.maxGenOffset(), config.maxGenOffset()))) {
            val jitter = noise.get(pos.x.toDouble(), pos.y.toDouble(), pos.z.toDouble()) * config.noiseMultiplier()
            val density = distribution.sumOf { (center, offset) -> Mth.fastInvSqrt(pos.distSqr(center) + offset) + jitter }
            if (density < outer) continue
            val crackDensity = crackPoints.sumOf { Mth.fastInvSqrt(pos.distSqr(it) + crack.crackPointOffset) + jitter }
            when {
                cracked && crackDensity >= crackThreshold && density < filling -> {
                    safeSetBlock(level, pos, Blocks.AIR.defaultBlockState(), replaceable)
                    for (direction in Direction.entries) {
                        val adjacent = pos.relative(direction)
                        val fluid = level.getFluidState(adjacent)
                        if (!fluid.isEmpty) level.scheduleTick(adjacent, fluid.type, 0)
                    }
                }
                density >= filling -> {
                    safeSetBlock(level, pos, blocks.fillingProvider().value().getState(level, random, pos), replaceable)
                    chamberSum = chamberSum.add(Vec3.atCenterOf(pos))
                    chamberSize++
                }
                density >= inner -> {
                    val alternate = random.nextFloat() < config.useAlternateLayer0Chance()
                    val provider = if (alternate) blocks.alternateInnerLayerProvider() else blocks.innerLayerProvider()
                    safeSetBlock(level, pos, provider.value().getState(level, random, pos), replaceable)
                    if ((!config.placementsRequireLayer0Alternate() || alternate) && random.nextFloat() < config.usePotentialPlacementsChance()) {
                        crystalHosts.add(pos.immutable())
                    }
                }
                density >= middle -> safeSetBlock(level, pos, blocks.middleLayerProvider().value().getState(level, random, pos), replaceable)
                else -> safeSetBlock(level, pos, blocks.outerLayerProvider().value().getState(level, random, pos), replaceable)
            }
        }
        for (host in crystalHosts) {
            var crystal = blocks.innerPlacements()[random.nextInt(blocks.innerPlacements().size)]
            for (direction in Direction.entries) {
                val adjacent = host.relative(direction)
                val state = level.getBlockState(adjacent)
                if (!BuddingAmethystBlock.canClusterGrowAtState(state)) continue
                if (crystal.hasProperty(BlockStateProperties.FACING)) crystal = crystal.setValue(BlockStateProperties.FACING, direction)
                if (crystal.hasProperty(BlockStateProperties.WATERLOGGED)) crystal = crystal.setValue(BlockStateProperties.WATERLOGGED, state.fluidState.isSource)
                safeSetBlock(level, adjacent, crystal, replaceable)
                break
            }
        }
        if (chamberSize == 0) return false
        val center = BlockPos.containing(chamberSum.scale(1.0 / chamberSize))
        safeSetBlock(level, center, HexalNative.SLIPWAY.get().defaultBlockState(), replaceable)
        return level.getBlockState(center).`is`(HexalNative.SLIPWAY.get())
    }
    companion object {
        val CODEC: MapCodec<SlipwayGeodeFeature> = GeodeFeature.CODEC.xmap(::SlipwayGeodeFeature) { it.config }
    }
}
