package ram.talia.hexal.api.linkable

import at.petrak.hexcasting.api.casting.iota.EntityIota
import at.petrak.hexcasting.api.casting.iota.Iota
import net.minecraft.server.level.ServerPlayer

data class PlayerLinkstore(val player: ServerPlayer) : ILinkable {
    override val reference = LinkableReference.Player(player.uuid)
    override val linkLevel get() = player.level()
    override val asActionResult: List<Iota> get() = listOf(EntityIota(player))
    override val holder = ServerLinkableHolder(this,
        { player.persistentData.getCompoundOrEmpty(DATA) },
        { player.persistentData.put(DATA, it) }
    )

    override fun owner() = player.uuid
    override fun getPosition() = player.position()

    fun openTransmission(index: Int) = holder.openTransmission(index)
    fun closeTransmission() = holder.closeTransmission()
    fun transmittingTo() = holder.receivingTarget()

    companion object {
        private const val DATA = "hexal:player_links"

        fun checkLinks(player: ServerPlayer) {
            if (player.persistentData.contains(DATA)) PlayerLinkstore(player).holder.checkLinks()
        }
    }
}
