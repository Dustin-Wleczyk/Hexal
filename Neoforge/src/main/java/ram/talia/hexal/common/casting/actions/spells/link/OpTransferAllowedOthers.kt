package ram.talia.hexal.common.casting.actions.spells.link

import at.petrak.hexcasting.api.casting.RenderedSpell
import at.petrak.hexcasting.api.casting.castables.SpellAction
import at.petrak.hexcasting.api.casting.eval.CastingEnvironment
import at.petrak.hexcasting.api.casting.getPositiveIntUnder
import at.petrak.hexcasting.api.casting.iota.Iota
import at.petrak.hexcasting.api.casting.mishaps.MishapInvalidIota
import at.petrak.hexcasting.api.casting.getEntity
import ram.talia.hexal.api.linkable.ILinkable
import ram.talia.hexal.api.casting.mishaps.MishapOthersWisp
import ram.talia.hexal.common.entities.BaseCastingWisp

class OpTransferAllowedOthers(private val setAllowed: Boolean) : SpellAction {
    override val argc = 2

    override fun execute(args: List<Iota>, env: CastingEnvironment): SpellAction.Result {
        val wispThis = args.getEntity(env.world, 0, argc) as? BaseCastingWisp
            ?: throw MishapInvalidIota.ofType(args[0], 1, "wisp.casting")

        env.assertEntityInRange(wispThis)

        if (wispThis.caster == null || wispThis.caster != env.castingEntity)
            throw MishapOthersWisp(wispThis.caster)

        val otherIndex = args.getPositiveIntUnder(1, wispThis.numLinked(), argc)
        val other = wispThis.getLinked(otherIndex)
            ?: throw MishapInvalidIota.of(args[0], 1, "linkable.index")

        return SpellAction.Result(
            Spell(wispThis, other, setAllowed),
            0,
            listOf()
        )
    }

    private data class Spell(val wispThis: BaseCastingWisp, val other: ILinkable, val setAllowed: Boolean) : RenderedSpell {
        override fun cast(env: CastingEnvironment) {
            wispThis.setTransferPermission(other, setAllowed)
        }
    }
}
