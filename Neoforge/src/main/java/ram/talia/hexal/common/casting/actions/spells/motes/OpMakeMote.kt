package ram.talia.hexal.common.casting.actions.spells.motes

import at.petrak.hexcasting.api.casting.*
import at.petrak.hexcasting.api.casting.castables.*
import at.petrak.hexcasting.api.casting.eval.CastingEnvironment
import at.petrak.hexcasting.api.casting.eval.vm.CastingImage
import at.petrak.hexcasting.api.casting.iota.EntityIota
import at.petrak.hexcasting.api.casting.iota.Iota
import at.petrak.hexcasting.api.casting.iota.NullIota
import at.petrak.hexcasting.api.casting.mishaps.MishapInvalidIota
import com.mojang.datafixers.util.Either
import java.util.UUID
import ram.talia.hexal.api.boundStorage
import net.minecraft.world.entity.decoration.ItemFrame
import net.minecraft.world.entity.item.ItemEntity
import net.minecraft.world.item.ItemStack
import ram.talia.hexal.api.asActionResult
import ram.talia.hexal.api.casting.castables.VarargSpellAction
import ram.talia.hexal.api.casting.iota.MoteIota
import ram.talia.hexal.api.casting.mishaps.MishapNoBoundStorage
import ram.talia.hexal.api.casting.mishaps.MishapStorageFull
import ram.talia.hexal.MoteConfig
import ram.talia.hexal.api.getMote
import ram.talia.hexal.api.getItemEntityOrItemFrame
import ram.talia.hexal.api.mediafieditems.MediafiedItemManager


object OpMakeMote : VarargSpellAction {
    override fun argc(stack: List<Iota>): Int {
        if (stack.isEmpty())
            return 1
        val top = stack[0]
        if (top is EntityIota)
            return 1
        return 2
    }

    override fun execute(args: List<Iota>, argc: Int, env: CastingEnvironment): SpellAction.Result {
        throw IllegalStateException("call executeWithStorage instead.")
    }

    override fun executeWithStorage(args: List<Iota>, argc: Int, env: CastingEnvironment, temporaryStorage: UUID?): SpellAction.Result {
        val itemEntity = args.getItemEntityOrItemFrame(env.world, 0, argc)
        val iEntity = itemEntity.map({ it }, { it })

        env.assertEntityInRange(iEntity)

        val itemStack = itemEntity.map( { it.item }, { it.item })
        val mote = if (argc == 2) args.getMote(1, argc) else null

        val storage = if (mote == null) {
            env.boundStorage(temporaryStorage)
        } else null

        if (!itemStack.isEmpty) {
            if (mote != null) {
                if (!mote.typeMatches(itemStack))
                    throw MishapInvalidIota.of(mote, 0, "cant_combine_motes")
            } else {
                if (storage == null)
                    throw MishapNoBoundStorage()
                if (!MediafiedItemManager.isStorageLoaded(storage))
                    throw MishapNoBoundStorage("storage_unloaded")
                if (MediafiedItemManager.isStorageFull(storage) != false) // if this is somehow null we should still throw an error here, things have gone pretty wrong
                    throw MishapStorageFull(storage)
            }
        }

        return SpellAction.Result(
            Spell(itemEntity, mote, storage),
            MoteConfig.makeItemCost,
            listOf(ParticleSpray.burst(iEntity.position(), 0.4))
        )
    }

    private data class Spell(val source: Either<ItemEntity, ItemFrame>, val mote: MoteIota?, val storage: UUID?) : RenderedSpell {
        override fun cast(env: CastingEnvironment) {
            throw IllegalStateException("call cast(env, image) instead.")
        }

        override fun cast(env: CastingEnvironment, image: CastingImage): CastingImage? {
            val stack = image.stack.toMutableList()
            if (source.map({ it.isRemoved }, { it.isRemoved })) return null
            val itemStack = source.map({ it.item }, { it.item })

            if (!itemStack.isEmpty) {
                if (mote != null) {
                    if (!mote.typeMatches(itemStack))
                        return null // FAILSAFE: just. don't do anything, this is better than crashing
                    val countRemaining = mote.absorb(itemStack)
                    if (countRemaining == 0)
                        source.map( { it.discard() }, { it.item = ItemStack.EMPTY } )
                    else
                        source.map({ it.item = itemStack.copyWithCount(countRemaining) }, { it.item = itemStack.copyWithCount(countRemaining) })
                    stack.add(mote)
                } else {
                    val storage = storage ?: return null // FAILSAFE: just. don't do anything, this is better than crashing
                    if (!MediafiedItemManager.isStorageLoaded(storage))
                        return null // FAILSAFE: just. don't do anything, this is better than crashing
                    if (MediafiedItemManager.isStorageFull(storage) != false) // if this is somehow null we should still throw an error here, things have gone pretty wrong
                        return null // FAILSAFE: just. don't do anything, this is better than crashing

                    val itemIota = itemStack.asActionResult(storage)[0]

                    if (itemIota !is NullIota)
                        source.map( { it.discard() }, { it.item = ItemStack.EMPTY } )

                    stack.add(itemIota)
                }
            }

            return image.copy(stack = at.petrak.hexcasting.api.utils.TreeList.from(stack))
        }
    }
}