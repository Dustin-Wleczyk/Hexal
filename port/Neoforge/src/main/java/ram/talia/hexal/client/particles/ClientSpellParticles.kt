package ram.talia.hexal.client.particles

import at.petrak.hexcasting.common.particles.ConjureParticleOptions
import net.minecraft.world.phys.Vec3
import net.neoforged.api.distmarker.Dist
import net.neoforged.bus.api.SubscribeEvent
import net.neoforged.fml.common.EventBusSubscriber
import net.neoforged.neoforge.client.network.event.RegisterClientPayloadHandlersEvent
import ram.talia.hexal.api.HexalAPI
import ram.talia.hexal.common.network.MsgSpellParticlesS2C

@EventBusSubscriber(modid = HexalAPI.MOD_ID, value = [Dist.CLIENT])
object ClientSpellParticles {
    @JvmStatic
    @SubscribeEvent
    fun register(event: RegisterClientPayloadHandlersEvent) {
        event.register(MsgSpellParticlesS2C.TYPE) { message, context ->
            val level = context.player().level()
            val random = level.random
            val pigment = message.pigment.colorProvider
            fun emit(pos: Vec3) {
                val time = random.nextFloat() * 16384
                val sample = Vec3(random.nextFloat().toDouble(), random.nextFloat().toDouble(),
                    random.nextFloat().toDouble()).scale(random.nextFloat() * 3.0)
                level.addParticle(ConjureParticleOptions(pigment.getColor(time, sample)), pos.x, pos.y, pos.z, 0.0, 0.0, 0.0)
            }

            if (message.single) {
                val origin = message.points.singleOrNull() ?: return@register
                emit(origin)
                repeat(11) {
                    emit(origin.add(random.nextFloat() * 0.1 - 0.05, random.nextFloat() * 0.1 - 0.05,
                        random.nextFloat() * 0.1 - 0.05))
                }
            } else {
                message.points.zipWithNext { start, end ->
                    val steps = (start.distanceTo(end) * 10).toInt().coerceAtLeast(1)
                    for (step in 0..steps) emit(start.lerp(end, step.toDouble() / steps))
                }
            }
        }
    }
}
