package ram.talia.hexal.api.everbook

import net.minecraft.core.HolderLookup
import net.minecraft.nbt.CompoundTag
import net.minecraft.nbt.NbtOps
import net.minecraft.resources.RegistryOps
import java.nio.file.Path
import java.util.UUID

/** Shared by the client login and update handlers. Original files remain readable as a fallback. */
internal object PortableEverbook {
    fun load(directory: Path, owner: UUID, registries: HolderLookup.Provider): Everbook {
        val cipher = cipher(owner)
        val modern = cipher.decryptCompound(currentFile(directory, owner).toFile())
        val ops = RegistryOps.create(NbtOps.INSTANCE, registries)
        if (modern != null) {
            val book = Everbook.CODEC.parse(ops, modern).orThrow
            require(book.uuid == owner) { "Portable Everbook belongs to another player" }
            return book
        }

        val original = cipher.decryptCompound(directory.resolve("everbook/everbook-$owner.dat").toFile())
            ?: cipher.decryptCompound(directory.resolve("everbook.dat").toFile())
            ?: return Everbook(owner)
        return LegacyEverbook.read(original, owner, ops)
    }

    fun save(directory: Path, book: Everbook, registries: HolderLookup.Provider) {
        val ops = RegistryOps.create(NbtOps.INSTANCE, registries)
        val tag = Everbook.CODEC.encodeStart(ops, book).orThrow as CompoundTag
        cipher(book.uuid).encrypt(tag, currentFile(directory, book.uuid).toFile())
    }

    private fun currentFile(directory: Path, owner: UUID) =
        directory.resolve("everbook/everbook-$owner-26.3.dat")

    private fun cipher(owner: UUID) =
        FileEncrypterDecrypter(FileEncrypterDecrypter.getKey(owner, "AES"), "AES/CBC/PKCS5Padding")
}
