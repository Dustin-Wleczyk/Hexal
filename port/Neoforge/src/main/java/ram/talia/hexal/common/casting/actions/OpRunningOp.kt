package ram.talia.hexal.common.casting.actions

import at.petrak.hexcasting.api.casting.asActionResult
import at.petrak.hexcasting.api.casting.castables.ConstMediaAction
import at.petrak.hexcasting.api.casting.eval.CastingEnvironment
import at.petrak.hexcasting.api.casting.getList
import at.petrak.hexcasting.api.casting.iota.DoubleIota
import at.petrak.hexcasting.api.casting.iota.Iota
import at.petrak.hexcasting.api.casting.iota.Vec3Iota
import at.petrak.hexcasting.api.casting.mishaps.MishapInvalidIota
import net.minecraft.world.phys.Vec3

class OpRunningOp(
    private val initial: (Iota?) -> Iota,
    private val operator: (Iota, Iota) -> Iota,
) : ConstMediaAction {
    override val argc = 1

    override fun execute(args: List<Iota>, env: CastingEnvironment): List<Iota> {
        val input = args.getList(0, argc)
        var running = initial(input.firstOrNull())
        try {
            return input.map { value ->
                running = operator(running, value)
                running
            }.asActionResult
        } catch (error: InvalidIotaException) {
            throw MishapInvalidIota.ofType(args[0], 0, error.expectedType)
        }
    }

    data class InvalidIotaException(val expectedType: String) : Exception()

    companion object {
        val SUM = OpRunningOp({ if (it is Vec3Iota) Vec3Iota(Vec3.ZERO) else DoubleIota(0.0) }) { running, value ->
            when (running) {
                is DoubleIota -> DoubleIota(running.double + requireDouble(value))
                is Vec3Iota -> {
                    val vector = (value as? Vec3Iota)?.vec3 ?: throw InvalidIotaException("list.vec")
                    Vec3Iota(running.vec3.add(vector))
                }
                else -> throw InvalidIotaException("list.doublevec")
            }
        }

        val PRODUCT = OpRunningOp({ DoubleIota(1.0) }) { running, value ->
            DoubleIota(requireDouble(running) * requireDouble(value))
        }

        private fun requireDouble(value: Iota) =
            (value as? DoubleIota)?.double ?: throw InvalidIotaException("list.double")
    }
}
