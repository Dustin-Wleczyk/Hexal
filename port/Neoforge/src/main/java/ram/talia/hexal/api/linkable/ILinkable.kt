package ram.talia.hexal.api.linkable

import at.petrak.hexcasting.api.casting.iota.Iota
import net.minecraft.server.level.ServerLevel
import net.minecraft.world.phys.Vec3
import java.util.UUID
import kotlin.math.sqrt

interface ILinkable {
    val reference: LinkableReference
    val linkLevel: ServerLevel
    val holder: ServerLinkableHolder
    val asActionResult: List<Iota>
    fun getPosition(): Vec3
    fun owner(): UUID
    fun maxSqrLinkRange(): Double = 32.0 * 32.0
    fun currentMediaLevel(): Long = -1
    fun canAcceptMedia(other: ILinkable, otherMediaLevel: Long): Long = 0
    fun acceptMedia(other: ILinkable, amount: Long) = Unit

    fun isInRange(other: ILinkable): Boolean {
        val range = 2 * (sqrt(maxSqrLinkRange()) + sqrt(other.maxSqrLinkRange()))
        return linkLevel === other.linkLevel && getPosition().distanceToSqr(other.getPosition()) <= range * range
    }

    fun link(other: ILinkable) = holder.link(other)
    fun unlink(other: ILinkable) = holder.unlink(other)
    fun getLinked(index: Int) = holder.getLinked(index)
    fun getLinkedIndex(other: ILinkable) = holder.getLinkedIndex(other)
    fun numLinked() = holder.references().size

    fun receiveIota(sender: ILinkable, iota: Iota) = holder.receiveIota(iota)
    fun nextReceivedIota() = holder.nextReceivedIota()
    fun numRemainingIota() = holder.numRemainingIota()
    fun clearReceivedIotas() = holder.clearReceivedIotas()
}
