package ram.talia.hexal.mixin;

import at.petrak.hexcasting.api.casting.eval.ExecutionClientView;
import at.petrak.hexcasting.api.casting.eval.ResolvedPatternType;
import at.petrak.hexcasting.api.casting.eval.env.StaffCastEnv;
import at.petrak.hexcasting.api.casting.eval.vm.CastingVM;
import at.petrak.hexcasting.api.casting.iota.Iota;
import at.petrak.hexcasting.api.casting.iota.PatternIota;
import at.petrak.hexcasting.api.casting.math.HexSignature;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import ram.talia.hexal.api.linkable.PlayerLinkstore;
import ram.talia.hexal.api.everbook.EverbookSavedData;
import ram.talia.hexal.common.lib.hex.LinkActions;

@Mixin(CastingVM.class)
public abstract class StaffTransmission {
    @Unique
    private static final String hexal$ESCAPE_SIGNATURE = "qqqaw";

    @WrapMethod(method = "queueExecuteAndWrapIota")
    private ExecutionClientView hexal$forwardStaffIota(Iota iota, ServerLevel level,
                                                       Operation<ExecutionClientView> original) {
        var vm = (CastingVM) (Object) this;
        if (!(vm.getEnv() instanceof StaffCastEnv env) || !(env.getCastingEntity() instanceof ServerPlayer player)) return original.call(iota, level);

        var sender = new PlayerLinkstore(player);
        var recipient = sender.transmittingTo();
        var image = vm.getImage();
        HexSignature signature = iota instanceof PatternIota pattern ? pattern.getPattern().getSignature() : null;
        boolean unescapedEscape = !image.getEscapeNext() && signature != null
                && hexal$ESCAPE_SIGNATURE.equals(signature.toAnglesString());
        boolean unescapedClose = !image.getEscapeNext()
                && LinkActions.CLOSE_TRANSMISSION.getSignature().equals(signature);

        List<Iota> macro = null;
        if (iota instanceof PatternIota pattern && !image.getEscapeNext()
                && !unescapedEscape && !unescapedClose && env.isEnlightened()) {
            var book = EverbookSavedData.get(level).find(player.getUUID());
            if (book != null) macro = book.getMacro(pattern.getPattern(), level);
        }

        if (recipient != null && !unescapedEscape && !unescapedClose) {
            if (macro == null) recipient.receiveIota(sender, iota);
            else for (Iota expanded : macro) recipient.receiveIota(sender, expanded);
            vm.setImage(image.copy(image.getStack(), image.getParenCount(), image.getParenthesized(),
                    false, image.getSimulateNext(), image.getOpsConsumed(), image.getComponents()));
            vm.queueExecuteAndWrapIotas(List.of(), level);
            return new ExecutionClientView(false, ResolvedPatternType.ESCAPED, recipient.getAsActionResult(), null);
        }

        var result = macro == null ? original.call(iota, level) : vm.queueExecuteAndWrapIotas(macro, level);
        var target = sender.transmittingTo();
        return target == null ? result
                : new ExecutionClientView(false, result.getResolutionType(), target.getAsActionResult(), null);
    }
}
