package ram.talia.hexal.client.blocks;

import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.model.DefaultedBlockGeoModel;
import com.geckolib.renderer.GeoBlockRenderer;
import com.geckolib.renderer.base.RenderPassInfo;
import com.geckolib.renderer.base.GeoRenderState;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import ram.talia.hexal.api.HexalAPI;
import ram.talia.hexal.common.blocks.BlockRelay;
import ram.talia.hexal.common.blocks.entity.BlockEntityRelay;

public final class BlockEntityRelayRenderer extends GeoBlockRenderer<BlockEntityRelay, BlockEntityRelayRenderer.State> {
    private static final DataTicket<Direction> FACING = DataTicket.create("hexal:relay_facing", Direction.class);
    private static final double OFFSET = 5.0 / 512.0;

    public BlockEntityRelayRenderer(BlockEntityRendererProvider.Context context) {
        super(context, new DefaultedBlockGeoModel<>(HexalAPI.modLoc("relay")));
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void captureDefaultRenderState(BlockEntityRelay relay, Void data, State state, float tick) {
        super.captureDefaultRenderState(relay, data, state, tick);
        state.addGeckolibData(FACING, relay.getBlockState().getValue(BlockRelay.Companion.getFACING()));
    }

    @Override
    protected void tryRotateByBlockstate(RenderPassInfo<State> pass, PoseStack pose) {
        switch (pass.getOrDefaultGeckolibData(FACING, Direction.UP)) {
            case UP -> pose.translate(0, -OFFSET, 0);
            case DOWN -> {
                pose.translate(0, 1 - OFFSET, 0);
                pose.rotateDegrees(Axis.XP, 180);
            }
            case NORTH -> {
                pose.translate(0, 0.5 - OFFSET, 0.5);
                pose.rotateDegrees(Axis.XP, -90);
            }
            case SOUTH -> {
                pose.translate(0, 0.5 - OFFSET, -0.5);
                pose.rotateDegrees(Axis.XP, 90);
            }
            case EAST -> {
                pose.translate(-0.5, 0.5 - OFFSET, 0);
                pose.rotateDegrees(Axis.ZP, -90);
            }
            case WEST -> {
                pose.translate(0.5, 0.5 - OFFSET, 0);
                pose.rotateDegrees(Axis.ZP, 90);
            }
        }
    }

    @Override
    public RenderType getRenderType(State state, Identifier texture) {
        return RenderTypes.entityTranslucent(texture);
    }

    public static final class State extends BlockEntityRenderState implements GeoRenderState {}
}
