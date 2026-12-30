package ram.talia.hexal.common.casting.actions.spells.motes

import at.petrak.hexcasting.api.casting.castables.ConstMediaAction
import at.petrak.hexcasting.api.casting.asActionResult
import at.petrak.hexcasting.api.casting.eval.CastingEnvironment
import at.petrak.hexcasting.api.casting.iota.Iota
import at.petrak.hexcasting.api.casting.getEntity
import at.petrak.hexcasting.api.casting.mishaps.MishapBadEntity
import net.minecraft.world.entity.npc.villager.Villager

object OpGetVillagerLevel : ConstMediaAction {
    override val argc = 1

    override fun execute(args: List<Iota>, env: CastingEnvironment): List<Iota> {
        val entity = args.getEntity(env.world, 0, argc)
        if (entity !is Villager) throw MishapBadEntity.of(entity, "villager")
        return entity.villagerData.level.asActionResult
    }
}