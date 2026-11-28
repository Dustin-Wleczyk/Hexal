package ram.talia.hexal.api

import at.petrak.hexcasting.api.casting.iota.Iota
import at.petrak.hexcasting.api.casting.mishaps.MishapInvalidIota
import at.petrak.hexcasting.api.casting.mishaps.MishapNotEnoughArgs
import ram.talia.hexal.api.casting.iota.GateIota

fun List<Iota>.getGate(index: Int, argc: Int): GateIota {
    val iota = getOrElse(index) { throw MishapNotEnoughArgs(index + 1, size) }
    return iota as? GateIota ?: throw MishapInvalidIota.ofType(iota, argc - index - 1, "gate")
}
