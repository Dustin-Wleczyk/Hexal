package ram.talia.hexal.common.casting.actions.spells.motes

import at.petrak.hexcasting.api.casting.castables.ConstMediaAction
import at.petrak.hexcasting.api.casting.asActionResult
import at.petrak.hexcasting.api.casting.eval.CastingEnvironment
import at.petrak.hexcasting.api.casting.iota.Iota
import net.minecraft.world.entity.decoration.ItemFrame
import net.minecraft.world.entity.item.ItemEntity
import ram.talia.hexal.api.getMote
import at.petrak.hexcasting.api.casting.iota.EntityIota
import at.petrak.hexcasting.api.casting.iota.NullIota
import at.petrak.hexcasting.api.casting.mishaps.MishapInvalidIota
import ram.talia.hexal.api.casting.iota.MoteIota
import ram.talia.moreiotas.api.casting.iota.ItemStackIota

object OpMotesCombinable : ConstMediaAction {
    override val argc = 2

    override fun execute(args: List<Iota>, env: CastingEnvironment): List<Iota> {
        val typer = args.getMote(0, argc) ?: return false.asActionResult
        val typee = args[1]
        val matches = when (typee) {
            is MoteIota -> typer.itemIndex != typee.itemIndex && typer.typeMatches(typee)
            is ItemStackIota -> typer.typeMatches(typee.itemStack)
            is EntityIota -> when (val entity = typee.getEntity(env.world)) {
                is ItemEntity -> typer.typeMatches(entity.item)
                is ItemFrame -> typer.typeMatches(entity.item)
                else -> false
            }
            is NullIota -> false
            else -> throw MishapInvalidIota.ofType(typee, 0, "moteentity.itemitemframe")
        }
        return matches.asActionResult
    }
}
