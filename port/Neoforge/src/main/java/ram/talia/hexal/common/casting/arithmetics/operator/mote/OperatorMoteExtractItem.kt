package ram.talia.hexal.common.casting.arithmetics.operator.mote

import at.petrak.hexcasting.api.casting.arithmetic.operator.Operator.Companion.downcast
import at.petrak.hexcasting.api.casting.arithmetic.operator.OperatorUnary
import at.petrak.hexcasting.api.casting.arithmetic.predicates.IotaMultiPredicate.all
import at.petrak.hexcasting.api.casting.arithmetic.predicates.IotaPredicate.ofType
import at.petrak.hexcasting.api.casting.iota.Iota
import at.petrak.hexcasting.api.casting.iota.NullIota
import ram.talia.hexal.common.lib.hex.HexalIotaTypes.MOTE
import ram.talia.moreiotas.api.casting.iota.ItemStackIota

fun apply(iota: Iota): Iota {
    val mote = downcast(iota, MOTE)
    val record = mote.record ?: return NullIota()
    val stack = record.toStack(record.count.coerceAtMost(Int.MAX_VALUE.toLong()).toInt())

    return ItemStackIota.createFiltered(stack)
}

object OperatorMoteExtractItem : OperatorUnary(all(ofType(MOTE)), ::apply)
