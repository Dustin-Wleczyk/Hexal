package ram.talia.hexal.api.mediafieditems

import java.util.ServiceLoader

fun interface MoteDropLimit {
    fun maxItemsReturned(): Int

    companion object {
        internal val active: MoteDropLimit by lazy {
            ServiceLoader.load(MoteDropLimit::class.java, MoteDropLimit::class.java.classLoader)
                .findFirst().orElseThrow { IllegalStateException("No Hexal mote configuration provider") }
        }
    }
}
