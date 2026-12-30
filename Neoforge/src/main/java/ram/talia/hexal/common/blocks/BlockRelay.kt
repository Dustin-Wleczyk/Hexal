package ram.talia.hexal.common.blocks

import at.petrak.hexcasting.api.pigment.FrozenPigment
import at.petrak.hexcasting.api.HexAPI
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.server.level.ServerLevel
import net.minecraft.world.InteractionHand
import net.minecraft.world.InteractionResult
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.context.BlockPlaceContext
import net.minecraft.world.level.BlockGetter
import net.minecraft.world.level.Level
import net.minecraft.world.level.block.Block
import net.minecraft.world.level.block.EntityBlock
import net.minecraft.world.level.block.RenderShape
import net.minecraft.world.level.block.entity.BlockEntity
import net.minecraft.world.level.block.entity.BlockEntityTicker
import net.minecraft.world.level.block.entity.BlockEntityType
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.level.block.state.StateDefinition
import net.minecraft.world.level.block.state.properties.BlockStateProperties
import net.minecraft.world.phys.BlockHitResult
import net.minecraft.world.phys.shapes.CollisionContext
import net.minecraft.world.phys.shapes.VoxelShape
import ram.talia.hexal.common.blocks.entity.BlockEntityRelay

class BlockRelay(properties: Properties) : Block(properties), EntityBlock {
    init {
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.UP))
    }

    override fun newBlockEntity(pos: BlockPos, state: BlockState) = BlockEntityRelay(pos, state)

    override fun <T : BlockEntity> getTicker(
        level: Level, state: BlockState, type: BlockEntityType<T>
    ): BlockEntityTicker<T>? = if (level is ServerLevel) BlockEntityTicker { _, _, _, entity ->
        (entity as? BlockEntityRelay)?.serverTick()
    } else null

    override fun getRenderShape(state: BlockState) = RenderShape.INVISIBLE

    override fun getShape(state: BlockState, level: BlockGetter, pos: BlockPos, ctx: CollisionContext): VoxelShape =
        SHAPES.getValue(state.getValue(FACING))

    override fun useItemOn(stack: ItemStack, state: BlockState, level: Level, pos: BlockPos, player: Player,
                           hand: InteractionHand, hit: BlockHitResult): InteractionResult {
        if (HexAPI.instance().findPigment(stack, player.uuid) == null) return InteractionResult.PASS
        val relay = level.getBlockEntity(pos) as? BlockEntityRelay ?: return InteractionResult.PASS
        if (level is ServerLevel) {
            relay.applyPigment(FrozenPigment(stack.copyWithCount(1), player.uuid))
            stack.shrink(1)
        }
        return InteractionResult.SUCCESS
    }

    override fun createBlockStateDefinition(builder: StateDefinition.Builder<Block, BlockState>) {
        builder.add(FACING)
    }

    override fun getStateForPlacement(context: BlockPlaceContext) = defaultBlockState().setValue(FACING, context.clickedFace)

    companion object {
        val FACING = BlockStateProperties.FACING
        private val SHAPES = mapOf(
            Direction.UP to box(0.0, 0.0, 0.0, 16.0, 12.0, 16.0),
            Direction.DOWN to box(0.0, 4.0, 0.0, 16.0, 16.0, 16.0),
            Direction.NORTH to box(0.0, 0.0, 4.0, 16.0, 16.0, 16.0),
            Direction.SOUTH to box(0.0, 0.0, 0.0, 16.0, 16.0, 12.0),
            Direction.WEST to box(4.0, 0.0, 0.0, 16.0, 16.0, 16.0),
            Direction.EAST to box(0.0, 0.0, 0.0, 12.0, 16.0, 16.0)
        )
    }
}
