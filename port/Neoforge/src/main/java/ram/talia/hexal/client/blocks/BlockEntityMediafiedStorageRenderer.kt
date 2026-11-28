package ram.talia.hexal.client.blocks

import com.mojang.blaze3d.vertex.PoseStack
import com.mojang.math.Axis
import net.minecraft.client.renderer.SubmitNodeCollector
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState
import net.minecraft.client.renderer.feature.ModelFeatureRenderer
import net.minecraft.client.renderer.rendertype.RenderTypes
import net.minecraft.client.renderer.state.level.CameraRenderState
import net.minecraft.client.renderer.texture.OverlayTexture
import net.minecraft.util.Mth
import net.minecraft.world.phys.Vec3
import ram.talia.hexal.api.HexalAPI
import ram.talia.hexal.common.blocks.entity.BlockEntityMediafiedStorage
import ram.talia.hexal.common.blocks.entity.BlockEntityMediafiedStorage.AnimationState

class BlockEntityMediafiedStorageRenderer :
    BlockEntityRenderer<BlockEntityMediafiedStorage, BlockEntityMediafiedStorageRenderer.State> {

    class State : BlockEntityRenderState() {
        var opening = 0f
        var spin = 0f
    }

    override fun createRenderState() = State()

    override fun extractRenderState(
        block: BlockEntityMediafiedStorage,
        state: State,
        partialTicks: Float,
        camera: Vec3,
        breaking: ModelFeatureRenderer.CrumblingOverlay?
    ) {
        super.extractRenderState(block, state, partialTicks, camera, breaking)
        val animation = block.currentAnimation
        val progress = Mth.clamp((animation.progress + partialTicks) / BlockEntityMediafiedStorage.ANIMATION_LENGTH, 0f, 1f)
        state.opening = if (animation is AnimationState.Closing) 1 - progress else progress
        state.spin = (((block.level?.gameTime ?: 0L) % 360 + partialTicks) * 9f) % 360f
    }

    override fun submit(state: State, stack: PoseStack, collector: SubmitNodeCollector, camera: CameraRenderState) {
        stack.pushPose()
        stack.translate(0.5, 0.001, 0.5)
        val scale = 0.999f / 16f
        stack.scale(scale, scale, scale)

        horizontal(stack, collector, state, 8f, 0f, -1f)
        walls(stack, collector, state, 26f)

        if (state.opening > 0.01f) {
            stack.pushPose()
            stack.translate(0.0, 8.0, 0.0)
            stack.rotate(Axis.YP.rotationDegrees(state.spin))
            horizontal(stack, collector, state, 10f * state.opening, 32f, 1f, 20f)
            stack.popPose()
        }

        stack.translate(0f, Mth.lerp(state.opening, 4f, 10f), 0f)
        stack.rotate(Axis.YP.rotationDegrees(90f * state.opening))
        walls(stack, collector, state, 16f)
        stack.translate(0.0, 6.0, 0.0)
        horizontal(stack, collector, state, 8f, 0f, 1f)
        stack.popPose()
    }

    private fun horizontal(
        stack: PoseStack, collector: SubmitNodeCollector, state: State,
        radius: Float, v: Float, normal: Float, uvSize: Float = 16f
    ) {
        collector.submitCustomGeometry(stack, TYPE) { pose, buffer ->
            buffer.addVertex(pose, -radius, 0f, -radius).setColor(-1).setUv(0f, v / 64f)
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(state.lightCoords).setNormal(pose, 0f, normal, 0f)
            buffer.addVertex(pose, -radius, 0f, radius).setColor(-1).setUv(0f, (v + uvSize) / 64f)
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(state.lightCoords).setNormal(pose, 0f, normal, 0f)
            buffer.addVertex(pose, radius, 0f, radius).setColor(-1).setUv(uvSize / 64f, (v + uvSize) / 64f)
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(state.lightCoords).setNormal(pose, 0f, normal, 0f)
            buffer.addVertex(pose, radius, 0f, -radius).setColor(-1).setUv(uvSize / 64f, v / 64f)
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(state.lightCoords).setNormal(pose, 0f, normal, 0f)
        }
    }

    private fun walls(stack: PoseStack, collector: SubmitNodeCollector, state: State, v: Float) {
        stack.pushPose()
        repeat(4) { side ->
            val u0 = side / 4f
            val u1 = (side + 1) / 4f
            collector.submitCustomGeometry(stack, TYPE) { pose, buffer ->
                buffer.addVertex(pose, -8f, 6f, -8f).setColor(-1).setUv(u0, v / 64f)
                    .setOverlay(OverlayTexture.NO_OVERLAY).setLight(state.lightCoords).setNormal(pose, 0f, 0f, -1f)
                buffer.addVertex(pose, 8f, 6f, -8f).setColor(-1).setUv(u1, v / 64f)
                    .setOverlay(OverlayTexture.NO_OVERLAY).setLight(state.lightCoords).setNormal(pose, 0f, 0f, -1f)
                buffer.addVertex(pose, 8f, 0f, -8f).setColor(-1).setUv(u1, (v + 6f) / 64f)
                    .setOverlay(OverlayTexture.NO_OVERLAY).setLight(state.lightCoords).setNormal(pose, 0f, 0f, -1f)
                buffer.addVertex(pose, -8f, 0f, -8f).setColor(-1).setUv(u0, (v + 6f) / 64f)
                    .setOverlay(OverlayTexture.NO_OVERLAY).setLight(state.lightCoords).setNormal(pose, 0f, 0f, -1f)
            }
            stack.rotate(Axis.YP.rotationDegrees(90f))
        }
        stack.popPose()
    }

    companion object {
        private val TYPE = RenderTypes.entityTranslucent(HexalAPI.modLoc("textures/block/mediafied_storage.png"))
    }
}
