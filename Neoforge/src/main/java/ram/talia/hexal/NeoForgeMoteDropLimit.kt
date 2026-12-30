package ram.talia.hexal

import ram.talia.hexal.api.mediafieditems.MoteDropLimit

class NeoForgeMoteDropLimit : MoteDropLimit {
    override fun maxItemsReturned(): Int = MoteConfig.maxItemsReturned
}
