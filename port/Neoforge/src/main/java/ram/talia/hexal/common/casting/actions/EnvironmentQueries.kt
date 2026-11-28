package ram.talia.hexal.common.casting.actions

import at.petrak.hexcasting.api.casting.asActionResult
import at.petrak.hexcasting.api.casting.castables.ConstMediaAction
import at.petrak.hexcasting.api.casting.eval.CastingEnvironment
import at.petrak.hexcasting.api.casting.getBlockPos
import at.petrak.hexcasting.api.casting.getLivingEntityButNotArmorStand
import at.petrak.hexcasting.api.casting.iota.Iota
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.entity.ai.attributes.Attributes
import net.minecraft.world.level.LightLayer

object OpCurrentTick : ConstMediaAction {
    override val argc = 0

    override fun execute(args: List<Iota>, env: CastingEnvironment): List<Iota> =
        env.world.gameTime.asActionResult
}

abstract class LivingQuery(private val query: (LivingEntity) -> Number) : ConstMediaAction {
    final override val argc = 1

    final override fun execute(args: List<Iota>, env: CastingEnvironment): List<Iota> {
        val target = args.getLivingEntityButNotArmorStand(env.world, 0, argc)
        env.assertEntityInRange(target)
        return query(target).toDouble().asActionResult
    }
}

object OpGetBreath : LivingQuery({ it.airSupply })
object OpGetHealth : LivingQuery({ it.health })
object OpGetArmour : LivingQuery({ it.armorValue })
object OpGetToughness : LivingQuery({ it.getAttributeValue(Attributes.ARMOR_TOUGHNESS) })

object OpGetLightLevel : ConstMediaAction {
    override val argc = 1

    override fun execute(args: List<Iota>, env: CastingEnvironment): List<Iota> {
        val pos = args.getBlockPos(0, argc)
        env.assertPosInRange(pos)
        return env.world.getBrightness(LightLayer.BLOCK, pos).asActionResult
    }
}
