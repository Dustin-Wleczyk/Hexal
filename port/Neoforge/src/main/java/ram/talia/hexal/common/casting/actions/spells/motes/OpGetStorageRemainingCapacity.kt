
package ram.talia.hexal.common.casting.actions.spells.motes

import at.petrak.hexcasting.api.casting.asActionResult
import at.petrak.hexcasting.api.casting.eval.CastingEnvironment
import at.petrak.hexcasting.api.casting.iota.Iota
import java.util.UUID
import ram.talia.hexal.api.boundStorage
import ram.talia.hexal.api.casting.castables.UserDataConstMediaAction
import ram.talia.hexal.api.casting.iota.MoteIota
import ram.talia.hexal.MoteConfig
import ram.talia.hexal.api.mediafieditems.MediafiedItemManager
import ram.talia.hexal.api.casting.mishaps.MishapNoBoundStorage

object OpGetStorageRemainingCapacity : UserDataConstMediaAction {
    override val argc = 0

    override fun execute(args: List<Iota>, temporaryStorage: UUID?, env: CastingEnvironment): List<Iota> {

        val storageId = env.boundStorage(temporaryStorage)
        if (!MediafiedItemManager.isStorageLoaded(storageId))
            throw MishapNoBoundStorage("storage_unloaded")
        val storage = MediafiedItemManager.getStorage(storageId)?.get() ?: throw MishapNoBoundStorage()

        return (MoteConfig.maxRecordsInMediafiedStorage - storage.storedItems.size).asActionResult
    }
}