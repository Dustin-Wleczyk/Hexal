package ram.talia.hexal.common.entities

import at.petrak.hexcasting.api.casting.eval.env.PlayerBasedCastEnv
import at.petrak.hexcasting.api.casting.iota.EntityIota
import at.petrak.hexcasting.api.casting.iota.Iota
import at.petrak.hexcasting.api.casting.iota.IotaType
import at.petrak.hexcasting.api.casting.iota.ListIota
import at.petrak.hexcasting.api.pigment.FrozenPigment
import net.minecraft.core.UUIDUtil
import net.minecraft.server.level.ServerLevel
import net.minecraft.server.level.ServerPlayer
import net.minecraft.world.entity.EntityType
import net.minecraft.world.level.Level
import net.minecraft.world.level.storage.ValueInput
import net.minecraft.world.level.storage.ValueOutput
import net.minecraft.world.phys.Vec3
import ram.talia.hexal.MoteConfig
import ram.talia.hexal.api.casting.wisp.SeonBinding
import ram.talia.hexal.api.casting.wisp.WispCastingManager
import ram.talia.hexal.api.linkable.ILinkable
import ram.talia.hexal.api.linkable.LinkableReference
import java.util.UUID
import kotlin.math.min
import kotlin.math.pow

abstract class BaseCastingWisp(type: EntityType<*>, world: Level) : BaseWisp(type, world) {
    private var ownerUUID: UUID? = null
    val caster: ServerPlayer?
        get() {
            val owner = ownerUUID ?: return null
            val level = level() as? ServerLevel ?: return null
            return (level.server.playerList.getPlayer(owner) ?: level.getEntity(owner) as? ServerPlayer)
                ?.takeIf { it.level() == level && it.isAlive }
        }
    private var queued = false
    private var trigger: WispTrigger? = null

    var program: List<Iota> = emptyList()
        private set
    var pendingStack: List<Iota>? = null
        private set
    var ravenmind: Iota? = null
        protected set
    var summonedChildThisCast = false
    var seon = false

    override fun owner(): UUID = ownerUUID ?: uuid
    override fun maxSqrLinkRange() = maxSqrCastingDistance()

    abstract val castPriority: Int
    protected abstract val upkeep: Long
    protected abstract val castingRadius: Double

    fun maxSqrCastingDistance(): Double {
        val radius = if (seon) PlayerBasedCastEnv.DEFAULT_AMBIT_RADIUS else castingRadius
        return radius * radius
    }

    fun initialize(player: ServerPlayer, media: Long, pigment: FrozenPigment, program: List<Iota>, ravenmind: Iota?) {
        ownerUUID = player.uuid
        this.media = media
        setPigment(pigment)
        this.program = program.toList()
        this.ravenmind = ravenmind
    }

    override fun remove(reason: RemovalReason) {
        if (reason.shouldDestroy() && seon) caster?.let { SeonBinding.clear(it, this) }
        super.remove(reason)
    }

    override fun tick() {
        super.tick()
        if (level().isClientSide()) return
        if (media <= 0 || ownerUUID == null) {
            discard()
            return
        }
        val owner = caster ?: return
        seon = SeonBinding.isBound(owner, this)
        if (queued) return
        if (pendingStack != null) {
            enqueue()
            return
        }

        val triggered = canScheduleCast()
        val base = if (triggered) upkeep else (upkeep * MoteConfig.wispInactiveDiscount).toLong()
        val retained = holder.allReceivedIotas() + program + storedStack() + listOfNotNull(ravenmind)
        val trueNames = retained.sumOf(::countOtherNames)
        val nameScale = MoteConfig.wispPlayerScale.pow(trueNames.toDouble())
        val linkCost = MoteConfig.wispLinkUpkeep * numLinked()
        val cost = ((base + linkCost) * nameScale / if (seon) MoteConfig.wispSeonDiscount else 1.0).toLong()
        media -= cost
        if (media <= 0) {
            discard()
            return
        }
        sendMediaToNeighbors()
        if (media <= 0) {
            discard()
            return
        }
        step()
    }

    private fun countOtherNames(iota: Iota): Int = when (iota) {
        is EntityIota -> if (iota.entityId != ownerUUID && (iota.uuidIsPlayer() || iota.getEntity(linkLevel) is ServerPlayer)) 1 else 0
        is ListIota -> iota.list.sumOf(::countOtherNames)
        else -> 0
    }

    protected open fun storedStack(): List<Iota> = emptyList()

    protected abstract fun step()

    fun setTrigger(trigger: WispTrigger) {
        this.trigger = trigger
    }

    fun canScheduleCast() = trigger?.ready(this) ?: true

    protected fun schedule(stack: List<Iota>): Boolean {
        if (queued || pendingStack != null || !canScheduleCast()) return false
        trigger = null
        pendingStack = stack.toList()
        enqueue()
        return true
    }

    private fun enqueue() {
        queued = true
        WispCastingManager.schedule(this)
    }

    open fun castCallback(result: WispCastingManager.Result) {
        queued = false
        pendingStack = null
        if (!result.cancelled && !result.succeeded) discard()
    }

    private fun sendMediaToNeighbors() {
        for (target in holder.references().mapNotNull { it.resolve(linkLevel) }) {
            if (!allowsTransfer(target) || !isInRange(target)) continue
            val amount = min(media, target.canAcceptMedia(this, media))
            if (amount > 0) {
                media -= amount
                target.acceptMedia(this, amount)
            }
        }
    }

    private val denied = linkedSetOf<LinkableReference>()
    private val allowed = linkedSetOf<LinkableReference>()

    fun setTransferPermission(other: ILinkable, permit: Boolean) {
        if (permit) {
            denied.remove(other.reference)
            allowed.add(other.reference)
        } else {
            allowed.remove(other.reference)
            denied.add(other.reference)
        }
    }

    fun whiteListContains(other: ILinkable) = other.reference in allowed

    fun allowsTransfer(other: ILinkable) =
        other.reference !in denied && (other.owner() == owner() || other.reference in allowed)

    override fun currentMediaLevel() = media

    override fun canAcceptMedia(other: ILinkable, otherMediaLevel: Long): Long {
        if (otherMediaLevel == -1L) return (Int.MAX_VALUE - media).coerceAtLeast(0)
        if (!allowsTransfer(other) || media >= otherMediaLevel) return 0
        return ((otherMediaLevel - media) * MoteConfig.wispMediaFlow).toLong()
    }

    override fun acceptMedia(other: ILinkable, amount: Long) {
        media += amount.coerceIn(0, Long.MAX_VALUE - media)
    }

    override fun readAdditionalSaveData(input: ValueInput) {
        super.readAdditionalSaveData(input)
        ownerUUID = input.read("caster", UUIDUtil.CODEC).orElse(null)
        program = input.read("hex", IOTAS).orElse(emptyList())
        pendingStack = input.read("pending_stack", IOTAS).orElse(null)
        ravenmind = input.read("ravenmind", IotaType.TYPED_CODEC).orElse(null)
        trigger = input.read("trigger", WispTrigger.CODEC).orElse(null)
        allowed.addAll(input.read("transfer_allow", REFS).orElse(emptyList()))
        denied.addAll(input.read("transfer_deny", REFS).orElse(emptyList()))
        seon = input.getBooleanOr("seon", false)
    }

    override fun addAdditionalSaveData(output: ValueOutput) {
        super.addAdditionalSaveData(output)
        ownerUUID?.let { output.store("caster", UUIDUtil.CODEC, it) }
        output.store("hex", IOTAS, program)
        pendingStack?.let { output.store("pending_stack", IOTAS, it) }
        ravenmind?.let { output.store("ravenmind", IotaType.TYPED_CODEC, it) }
        trigger?.let { output.store("trigger", WispTrigger.CODEC, it) }
        output.store("transfer_allow", REFS, allowed.toList())
        output.store("transfer_deny", REFS, denied.toList())
        output.putBoolean("seon", seon)
    }

    companion object {
        val IOTAS = IotaType.TYPED_CODEC.listOf()
        private val REFS = LinkableReference.CODEC.listOf()
    }
}
