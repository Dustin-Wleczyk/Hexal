package ram.talia.hexal.common.casting.arithmetics

import at.petrak.hexcasting.api.casting.arithmetic.Arithmetic
import at.petrak.hexcasting.api.casting.arithmetic.Arithmetic.ABS
import at.petrak.hexcasting.api.casting.arithmetic.engine.InvalidOperatorException
import at.petrak.hexcasting.api.casting.arithmetic.operator.Operator
import at.petrak.hexcasting.api.casting.arithmetic.operator.OperatorBasic
import at.petrak.hexcasting.api.casting.arithmetic.predicates.IotaMultiPredicate.all
import at.petrak.hexcasting.api.casting.arithmetic.predicates.IotaPredicate.ofType
import at.petrak.hexcasting.api.casting.eval.CastingEnvironment
import at.petrak.hexcasting.api.casting.iota.DoubleIota
import at.petrak.hexcasting.api.casting.iota.Iota
import at.petrak.hexcasting.api.casting.math.HexPattern
import ram.talia.hexal.api.gates.GateSavedData
import ram.talia.hexal.common.lib.hex.HexalIotaTypes.GATE

object GateArithmetic : Arithmetic {
    override fun arithName() = "gate_ops"
    override fun opTypes() = listOf(ABS)

    override fun getOperator(pattern: HexPattern): Operator {
        if (pattern != ABS) throw InvalidOperatorException("$pattern is not a valid gate operator.")
        return Magnitude
    }

    private object Magnitude : OperatorBasic(1, all(ofType(GATE))) {
        override fun apply(iotas: Iterable<Iota>, env: CastingEnvironment): Iterable<Iota> {
            val gate = Operator.downcast(iotas.first(), GATE)
            return listOf(DoubleIota(GateSavedData.get(env.world).count(gate.gateIndex).toDouble()))
        }
    }
}
