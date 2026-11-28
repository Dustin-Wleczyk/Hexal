package ram.talia.hexal.api.everbook

import net.minecraft.server.level.ServerLevel
import net.minecraft.world.level.saveddata.SavedData
import net.minecraft.world.level.saveddata.SavedDataType
import ram.talia.hexal.api.HexalAPI
import java.util.UUID

class EverbookSavedData private constructor(books: List<Everbook>) : SavedData() {
    private val books = books.associateByTo(linkedMapOf(), Everbook::uuid)

    fun find(owner: UUID): Everbook? = books[owner]

    fun edit(owner: UUID, mutation: (Everbook) -> Unit): Everbook {
        val book = books.getOrPut(owner) { Everbook(owner) }
        mutation(book)
        setDirty()
        return book
    }

    fun importIfAbsent(book: Everbook): Everbook {
        val present = books[book.uuid]
        if (present != null) return present
        books[book.uuid] = book
        setDirty()
        return book
    }

    companion object {
        private val CODEC = Everbook.CODEC.listOf().fieldOf("books").codec()
            .xmap(::EverbookSavedData) { data -> data.books.values.toList() }
        private val TYPE = SavedDataType(
            HexalAPI.modLoc("everbooks"), { _: ServerLevel? -> EverbookSavedData(emptyList()) }, { _: ServerLevel? -> CODEC }
        )

        @JvmStatic
        fun get(level: ServerLevel): EverbookSavedData =
            level.server.overworld().dataStorage.computeIfAbsent(TYPE)
    }
}
