package ram.talia.hexal.api.casting.mishaps

import at.petrak.hexcasting.api.casting.eval.CastingEnvironment
import at.petrak.hexcasting.api.casting.eval.env.PlayerBasedCastEnv
import at.petrak.hexcasting.api.casting.iota.Iota
import at.petrak.hexcasting.api.utils.TreeList
import at.petrak.hexcasting.api.casting.mishaps.Mishap
import at.petrak.hexcasting.api.pigment.FrozenPigment
import net.minecraft.network.chat.Component
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.DyeColor
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.enchantment.EnchantmentHelper

class MishapNoWisp : Mishap() {
	override fun accentColor(env: CastingEnvironment, errorCtx: Context): FrozenPigment = dyeColor(DyeColor.LIGHT_BLUE)

	override fun errorMessage(env: CastingEnvironment, errorCtx: Context): Component = error("no_wisp")

    override fun execute(env: CastingEnvironment, errorCtx: Context, stack: TreeList<Iota>): TreeList<Iota> {
        val player = env.castingEntity as? net.minecraft.server.level.ServerPlayer ?: return stack
        if (env !is PlayerBasedCastEnv) return stack
        for (slot in 0 until player.inventory.containerSize) {
            val item = player.inventory.getItem(slot)
            if (item.isEmpty || item.get(net.minecraft.core.component.DataComponents.ENCHANTMENTS)
                    ?.keySet()?.any { it.`is`(net.minecraft.world.item.enchantment.Enchantments.BINDING_CURSE) } == true) continue
            player.drop(player.inventory.removeItemNoUpdate(slot), true, net.minecraft.util.Prediction.SERVER_ONLY)
        }
        return stack
    }
}
