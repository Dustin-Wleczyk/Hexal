package ram.talia.hexal.common.items;

import com.geckolib.animatable.GeoItem;
import com.geckolib.animatable.client.GeoRenderProvider;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.model.DefaultedBlockGeoModel;
import com.geckolib.renderer.GeoItemRenderer;
import com.geckolib.util.GeckoLibUtil;
import java.util.function.Consumer;
import net.minecraft.world.item.BlockItem;
import ram.talia.hexal.HexalNative;
import ram.talia.hexal.api.HexalAPI;

public final class ItemRelay extends BlockItem implements GeoItem {
    private static final RawAnimation INVENTORY = RawAnimation.begin().thenPlayAndHold("animation.model.inv");
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    public ItemRelay(Properties properties) {
        super(HexalNative.Companion.getRELAY().get(), properties);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<ItemRelay>("controller", 0, test -> test.setAndContinue(INVENTORY)));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }

    @Override
    public void createGeoRenderer(Consumer<GeoRenderProvider> consumer) {
        consumer.accept(new GeoRenderProvider() {
            private final GeoItemRenderer<ItemRelay> renderer =
                    new GeoItemRenderer<>(new DefaultedBlockGeoModel<>(HexalAPI.modLoc("relay")));

            @Override
            public GeoItemRenderer<ItemRelay> getGeoItemRenderer() {
                return renderer;
            }
        });
    }
}
