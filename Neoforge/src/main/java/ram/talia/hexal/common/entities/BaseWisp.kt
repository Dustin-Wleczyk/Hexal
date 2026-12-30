package ram.talia.hexal.common.entities

import at.petrak.hexcasting.api.casting.iota.EntityIota
import at.petrak.hexcasting.api.casting.iota.Iota
import at.petrak.hexcasting.api.misc.MediaConstants
import at.petrak.hexcasting.api.pigment.FrozenPigment
import at.petrak.hexcasting.common.particles.ConjureParticleOptions
import net.minecraft.nbt.CompoundTag
import net.minecraft.network.syncher.EntityDataSerializers
import net.minecraft.network.syncher.SynchedEntityData
import net.minecraft.server.level.ServerLevel
import net.minecraft.world.damagesource.DamageSource
import net.minecraft.world.entity.EntityType
import net.minecraft.world.item.ItemStack
import net.minecraft.world.level.Level
import net.minecraft.world.level.storage.ValueInput
import net.minecraft.world.level.storage.ValueOutput
import net.minecraft.world.phys.Vec3
import ram.talia.hexal.api.linkable.LinkableReference
import ram.talia.hexal.api.linkable.ServerLinkableHolder
import java.util.UUID
import kotlin.math.cbrt

abstract class BaseWisp(type: EntityType<*>, world: Level) : WispEntityBase(type, world) {
    private var links = CompoundTag()
    open var media: Long
        get() = entityData.get(MEDIA)
        set(value) = entityData.set(MEDIA, value.coerceAtLeast(0))
    private var originalPigment = FrozenPigment.DEFAULT.get()

    override val reference get() = LinkableReference.Wisp(uuid)
    override val linkLevel get() = level() as ServerLevel
    override val asActionResult: List<Iota> get() = listOf(EntityIota(this))
    override val holder = ServerLinkableHolder(this, { links }, { links = it })
    override fun owner(): UUID = uuid
    override fun getPosition(): Vec3 = position()

    fun pigment(): FrozenPigment = originalPigment

    fun setPigment(pigment: FrozenPigment): FrozenPigment {
        val previous = originalPigment
        originalPigment = FrozenPigment(pigment.item().copy(), pigment.owner())
        entityData.set(PIGMENT_ITEM, pigment.item().copy())
        entityData.set(PIGMENT_UUID_MOST, pigment.owner().mostSignificantBits)
        entityData.set(PIGMENT_UUID_LEAST, pigment.owner().leastSignificantBits)
        return previous
    }

    override fun tick() {
        val previous = position()
        super.tick()
        if (level().isClientSide()) playParticles(previous)
        else holder.checkLinks()
    }

    override fun remove(reason: RemovalReason) {
        if (reason.shouldDestroy() && level() is ServerLevel) {
            holder.references().mapNotNull { it.resolve(linkLevel) }.forEach(::unlink)
        }
        super.remove(reason)
    }


    override fun isPickable() = true

    override fun hurtServer(level: ServerLevel, source: DamageSource, amount: Float): Boolean {
        // Ordinary damage did not reduce a wisp's media pool upstream.
        return false
    }

    override fun makeBoundingBox(pos: Vec3) = super.makeBoundingBox(pos).move(0.0, -0.25, 0.0)

    private fun playParticles(previous: Vec3) {
        if (media <= 0) return
        val pigment = FrozenPigment(entityData.get(PIGMENT_ITEM),
            UUID(entityData.get(PIGMENT_UUID_MOST), entityData.get(PIGMENT_UUID_LEAST)))
        val color = pigment.colorProvider
        val radius = cbrt(media.toDouble() / MediaConstants.DUST_UNIT) / 100
        val trail = previous.subtract(position())
        repeat(20) {
            val pos = position().add(trail.scale(it / 20.0))
                .add(radius * random.nextGaussian(), radius * random.nextGaussian(), radius * random.nextGaussian())
            level().addParticle(ConjureParticleOptions(color.getColor(level().gameTime.toFloat(), pos)), pos.x, pos.y, pos.z,
                0.0125 * (random.nextDouble() - 0.5), 0.0125 * (random.nextDouble() - 0.5), 0.0125 * (random.nextDouble() - 0.5))
        }
    }

    override fun defineSynchedData(builder: SynchedEntityData.Builder) {
        builder.define(MEDIA, 0L)
        builder.define(PIGMENT_ITEM, ItemStack.EMPTY)
        builder.define(PIGMENT_UUID_MOST, 0L)
        builder.define(PIGMENT_UUID_LEAST, 0L)
    }

    override fun readAdditionalSaveData(input: ValueInput) {
        media = input.getLongOr("media", 0)
        input.read("pigment", FrozenPigment.CODEC).ifPresent { setPigment(it) }
        links = input.read("hexal:linkable_holder", CompoundTag.CODEC).orElseGet(::CompoundTag)
    }

    override fun addAdditionalSaveData(output: ValueOutput) {
        output.putLong("media", media)
        output.store("pigment", FrozenPigment.CODEC, originalPigment)
        output.store("hexal:linkable_holder", CompoundTag.CODEC, links)
    }

    companion object {
        private val MEDIA = SynchedEntityData.defineId(BaseWisp::class.java, EntityDataSerializers.LONG)
        private val PIGMENT_ITEM = SynchedEntityData.defineId(BaseWisp::class.java, EntityDataSerializers.ITEM_STACK)
        private val PIGMENT_UUID_MOST = SynchedEntityData.defineId(BaseWisp::class.java, EntityDataSerializers.LONG)
        private val PIGMENT_UUID_LEAST = SynchedEntityData.defineId(BaseWisp::class.java, EntityDataSerializers.LONG)
    }
}
