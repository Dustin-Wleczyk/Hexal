
package ram.talia.hexal.common.casting.actions.spells.motes

import at.petrak.hexcasting.api.casting.iota.Iota
import at.petrak.hexcasting.api.casting.asActionResult
import at.petrak.hexcasting.api.casting.eval.CastingEnvironment
import java.util.UUID
import ram.talia.hexal.api.boundStorage
import ram.talia.hexal.api.casting.castables.UserDataConstMediaAction
import ram.talia.hexal.api.casting.iota.MoteIota
import ram.talia.hexal.api.mediafieditems.MediafiedItemManager
import ram.talia.hexal.api.casting.mishaps.MishapNoBoundStorage
import ram.talia.moreiotas.api.asActionResult

object OpGetContainedItemTypes : UserDataConstMediaAction {
    override val argc = 0

    override fun execute(args: List<Iota>, temporaryStorage: UUID?, env: CastingEnvironment): List<Iota> {
        val storage = env.boundStorage(temporaryStorage)
        if (!MediafiedItemManager.isStorageLoaded(storage))
            throw MishapNoBoundStorage("storage_unloaded")

        return MediafiedItemManager.getAllContainedItemTypes(storage)?.toList()?.asActionResult ?: null.asActionResult
    }
}