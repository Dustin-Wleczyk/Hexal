package ram.talia.hexal.mixin;

import at.petrak.hexcasting.common.items.storage.ItemFocus;
import at.petrak.hexcasting.common.lib.HexDataComponents;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.util.Unit;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import ram.talia.hexal.api.casting.iota.GateIota;
import ram.talia.hexal.api.casting.iota.MoteIota;
import ram.talia.hexal.api.mediafieditems.MediafiedItemManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemStack.class)
abstract class LegacyHexalFocus {
    @Inject(method = "<init>(Lnet/minecraft/core/Holder;ILnet/minecraft/core/component/DataComponentPatch;)V", at = @At("RETURN"))
    private void hexal$restoreFocusReference(Holder<Item> item, int count, DataComponentPatch components, CallbackInfo callback) {
        if (!(item.value() instanceof ItemFocus)) return;
        var stack = (ItemStack) (Object) this;
        var custom = stack.get(DataComponents.CUSTOM_DATA);
        if (custom == null || stack.has(HexDataComponents.IOTA_HOLDER_IOTA.get())) return;
        var preserved = custom.copyTag();
        var envelope = preserved.getCompoundOrEmpty("data");
        var payload = envelope.get("hexcasting:data");
        if (payload == null) return;

        var restored = switch (envelope.getStringOr("hexcasting:type", "")) {
            case "hexal:item" -> hexal$readMote(payload);
            case "hexal:gate" -> {
                var wrapped = new CompoundTag();
                wrapped.put("data", payload);
                yield GateIota.TYPE.codec().codec().parse(NbtOps.INSTANCE, wrapped).result().orElse(null);
            }
            default -> null;
        };
        if (restored == null) return;
        stack.set(HexDataComponents.IOTA_HOLDER_IOTA.get(), restored);
        preserved.remove("data");
        preserved.getBoolean("sealed").ifPresent(sealed -> {
            if (sealed) stack.set(HexDataComponents.SEALED_IOTA_HOLDER.get(), Unit.INSTANCE);
            preserved.remove("sealed");
        });
        var variant = preserved.getInt("variant").orElse(-1);
        if (variant >= 0 && variant < ItemFocus.NUM_VARIANTS && !stack.has(HexDataComponents.ITEM_VARIANT.get())) {
            stack.set(HexDataComponents.ITEM_VARIANT.get(), variant);
            preserved.remove("variant");
        }
        if (preserved.isEmpty()) stack.remove(DataComponents.CUSTOM_DATA);
        else stack.set(DataComponents.CUSTOM_DATA, CustomData.of(preserved));
    }

    private static MoteIota hexal$readMote(Tag payload) {
        var index = MediafiedItemManager.Index.CODEC.parse(NbtOps.INSTANCE, payload).result().orElse(null);
        return index != null && index.getIndex() >= 0 ? new MoteIota(index) : null;
    }
}
