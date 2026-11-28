package ram.talia.hexal.client;

import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import ram.talia.hexal.common.entities.BaseWisp;

/** Wisp bodies and trails are emitted as pigment particles by the entity. */
public final class WispRenderer extends EntityRenderer<BaseWisp, EntityRenderState> {
    public WispRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public EntityRenderState createRenderState() {
        return new EntityRenderState();
    }
}
