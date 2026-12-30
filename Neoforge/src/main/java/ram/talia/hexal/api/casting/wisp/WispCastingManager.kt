package ram.talia.hexal.api.casting.wisp

import at.petrak.hexcasting.api.casting.eval.vm.CastingImage
import at.petrak.hexcasting.api.casting.eval.vm.CastingVM
import at.petrak.hexcasting.api.casting.iota.Iota
import at.petrak.hexcasting.api.utils.TreeList
import at.petrak.hexcasting.common.lib.hex.HexImageComponents
import net.minecraft.server.MinecraftServer
import ram.talia.hexal.api.casting.eval.env.WispCastEnv
import ram.talia.hexal.common.entities.BaseCastingWisp
import java.util.PriorityQueue
import java.util.UUID
import java.util.WeakHashMap

object WispCastingManager {
    private data class Request(val wisp: BaseCastingWisp, val priority: Int, val sequence: Long)
    private class Waiting {
        var sequence = 0L
        val owners = linkedMapOf<UUID, PriorityQueue<Request>>()
    }

    private val waiting = WeakHashMap<MinecraftServer, Waiting>()
    private val order = compareByDescending<Request> { it.priority }.thenBy { it.sequence }
    private const val MAX_EVALS_PER_OWNER = 10

    fun schedule(wisp: BaseCastingWisp) {
        val requests = waiting.getOrPut(wisp.linkLevel.server, ::Waiting)
        requests.owners.getOrPut(wisp.owner()) { PriorityQueue(order) }
            .add(Request(wisp, wisp.castPriority, requests.sequence++))
    }

    fun execute(server: MinecraftServer) {
        val requests = waiting[server] ?: return
        for ((owner, queue) in requests.owners.toList()) {
            var evaluated = 0
            val results = mutableListOf<Pair<BaseCastingWisp, Result>>()
            while (evaluated < MAX_EVALS_PER_OWNER && queue.isNotEmpty()) {
                val wisp = queue.remove().wisp
                if (wisp.isRemoved) continue
                if (wisp.caster?.uuid != owner || wisp.media <= 0) {
                    results.add(wisp to Result(false, cancelled = true))
                    continue
                }
                results.add(wisp to cast(wisp))
                evaluated++
            }
            for ((wisp, result) in results) wisp.castCallback(result)
            if (queue.isEmpty()) requests.owners.remove(owner)
        }
        if (requests.owners.isEmpty()) waiting.remove(server)
    }

    fun stop(server: MinecraftServer) {
        waiting.remove(server)
    }

    private fun cast(wisp: BaseCastingWisp): Result {
        val args = wisp.pendingStack ?: return Result(false, cancelled = true)
        wisp.summonedChildThisCast = false
        var image = CastingImage(stack = TreeList.from(args), parenCount = 0,
            parenthesized = TreeList.empty(), escapeNext = false, simulateNext = false, opsConsumed = 0, components = emptyMap())
        wisp.ravenmind?.let { image = image.withComponent(HexImageComponents.RAVENMIND.get(), it) }
        val vm = CastingVM(image, WispCastEnv(wisp, wisp.linkLevel))
        val view = vm.queueExecuteAndWrapIotas(wisp.program, wisp.linkLevel)
        return Result(view.resolutionType.success, vm.image.stack, view.ravenmind)
    }

    data class Result(
        val succeeded: Boolean,
        val stack: List<Iota> = emptyList(),
        val ravenmind: Iota? = null,
        val cancelled: Boolean = false
    )
}
