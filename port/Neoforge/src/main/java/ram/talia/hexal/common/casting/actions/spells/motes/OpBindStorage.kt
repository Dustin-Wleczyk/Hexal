package ram.talia.hexal.common.casting.actions.spells.motes

import at.petrak.hexcasting.api.casting.ParticleSpray
import at.petrak.hexcasting.api.casting.RenderedSpell
import at.petrak.hexcasting.api.casting.castables.SpellAction
import at.petrak.hexcasting.api.casting.eval.CastingEnvironment
import at.petrak.hexcasting.api.casting.eval.vm.CastingImage
import at.petrak.hexcasting.api.casting.getBlockPos
import at.petrak.hexcasting.api.casting.iota.Iota
import net.minecraft.core.BlockPos
import ram.talia.hexal.HexalNative
import ram.talia.hexal.api.caster
import ram.talia.hexal.api.canUseStorage
import net.minecraft.world.phys.Vec3
import ram.talia.hexal.api.casting.iota.MoteIota
import ram.talia.hexal.MoteConfig
import ram.talia.hexal.api.mediafieditems.MediafiedItemManager
import ram.talia.hexal.common.blocks.BlockMediafiedStorage
import ram.talia.hexal.common.blocks.entity.BlockEntityMediafiedStorage

class OpBindStorage(private val isTemporaryBinding: Boolean) : SpellAction {
    override val argc = 1

    override fun execute(args: List<Iota>, env: CastingEnvironment): SpellAction.Result {
        val pos = args.getBlockPos(0, argc)

        env.assertVecInRange(Vec3.atCenterOf(pos))

        val storage = env.world.getBlockState(pos).block

        return SpellAction.Result(
            Spell(if (storage is BlockMediafiedStorage) pos else null, isTemporaryBinding),
            if (isTemporaryBinding) MoteConfig.bindTemporaryStorageCost else MoteConfig.bindStorageCost,
            listOf(ParticleSpray.burst(Vec3.atCenterOf(pos), 1.5))
        )
    }

    private data class Spell(val pos: BlockPos?, val isTemporaryBinding: Boolean) : RenderedSpell {
        override fun cast(env: CastingEnvironment) {
            throw IllegalStateException("call cast(env, image) instead.")
        }

        override fun cast(env: CastingEnvironment, image: CastingImage): CastingImage? {
            val caster = env.caster ?: return null // TODO

            if (pos == null) {
                if (!isTemporaryBinding) {
                    MediafiedItemManager.setBoundStorage(caster, null)
                    return null
                } else {
                    return image.withoutComponent(HexalNative.TEMPORARY_STORAGE.get())
                }
            }

            if (!env.canUseStorage(pos))
                return null

            val storage = env.world.getBlockEntity(pos) as? BlockEntityMediafiedStorage ?: return null

            if (isTemporaryBinding) {
                return image.withComponent(HexalNative.TEMPORARY_STORAGE.get(), storage.uuid)
            }

            MediafiedItemManager.setBoundStorage(caster, storage.uuid)
            return null
        }
    }
}
