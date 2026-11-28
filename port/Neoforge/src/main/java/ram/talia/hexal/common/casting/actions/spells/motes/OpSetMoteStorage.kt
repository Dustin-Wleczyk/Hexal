package ram.talia.hexal.common.casting.actions.spells.motes

import at.petrak.hexcasting.api.casting.castables.ConstMediaAction
import at.petrak.hexcasting.api.casting.getBlockPos
import at.petrak.hexcasting.api.casting.iota.Iota
import at.petrak.hexcasting.api.casting.asActionResult
import at.petrak.hexcasting.api.casting.eval.CastingEnvironment
import at.petrak.hexcasting.api.casting.mishaps.MishapInvalidIota
import net.minecraft.world.phys.Vec3
import ram.talia.hexal.api.canUseStorage
import ram.talia.hexal.api.getMote
import ram.talia.hexal.common.blocks.entity.BlockEntityMediafiedStorage

/**
 * Moves the ItemRecord pointed to by an item iota to a different MediafiedStorage. **Invalidates all previous item iotas pointing to that ItemRecord**.
 */
object OpSetMoteStorage : ConstMediaAction {
    override val argc = 2

    override fun execute(args: List<Iota>, env: CastingEnvironment): List<Iota> {
        val item = args.getMote(0, argc) ?: return null.asActionResult
        val storagePos = args.getBlockPos(1, argc)

        env.assertVecInRange(Vec3.atCenterOf(storagePos))

        if (!env.canUseStorage(storagePos))
            return listOf(item)

        val storage = env.world.getBlockEntity(storagePos) as? BlockEntityMediafiedStorage ?: throw MishapInvalidIota.ofType(args[1], 0, "mediafied_storage")

        val newItem = item.setStorage(storage.uuid)

        return newItem?.let { listOf(it) } ?: null.asActionResult
    }
}