package ram.talia.hexal.common.casting.actions.everbook

import at.petrak.hexcasting.api.casting.*
import at.petrak.hexcasting.api.casting.castables.ConstMediaAction
import at.petrak.hexcasting.api.casting.eval.CastingEnvironment
import at.petrak.hexcasting.api.casting.iota.Iota
import at.petrak.hexcasting.api.casting.iota.NullIota
import at.petrak.hexcasting.api.casting.mishaps.MishapNoAkashicRecord
import at.petrak.hexcasting.common.blocks.akashic.BlockAkashicRecord
import net.minecraft.world.phys.Vec3
import ram.talia.hexal.common.network.MsgSetEverbookS2C
import ram.talia.hexal.api.everbook.EverbookSavedData

object OpEverbookWrite : ConstMediaAction {
    override val argc = 2


    override fun execute(args: List<Iota>, env: CastingEnvironment): List<Iota> {
        val pos = args.getBlockPos(0, argc)
        val key = args.getPattern(1, argc)

        env.assertVecInRange(Vec3.atCenterOf(pos))

        val record = env.world.getBlockState(pos).block
        if (record !is BlockAkashicRecord) {
            throw MishapNoAkashicRecord(pos)
        }

        val iota = record.lookupPattern(pos, key, env.world) ?: NullIota()

        val player = EverbookActions.player(env)
        EverbookActions.validate(iota, player)
        val updated = EverbookSavedData.get(env.world).edit(player.uuid) { it.setIota(key, iota) }
        MsgSetEverbookS2C.send(player, updated)

        return listOf()
    }
}
