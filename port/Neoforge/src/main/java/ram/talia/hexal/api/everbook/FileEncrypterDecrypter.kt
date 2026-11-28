package ram.talia.hexal.api.everbook

import net.minecraft.nbt.CompoundTag
import net.minecraft.nbt.NbtAccounter
import net.minecraft.nbt.NbtIo
import java.io.File
import java.io.IOException
import java.nio.ByteBuffer
import java.nio.file.Files
import java.nio.file.StandardCopyOption.ATOMIC_MOVE
import java.nio.file.StandardCopyOption.REPLACE_EXISTING
import java.util.UUID
import javax.crypto.Cipher
import javax.crypto.CipherInputStream
import javax.crypto.CipherOutputStream
import javax.crypto.SecretKey
import javax.crypto.spec.IvParameterSpec
import javax.crypto.spec.SecretKeySpec

/** Retains the original UUID-derived AES/CBC file envelope. */
internal class FileEncrypterDecrypter(private val secretKey: SecretKey, private val cipher: String) {
    fun encrypt(content: CompoundTag, file: File) {
        val target = file.toPath().toAbsolutePath()
        Files.createDirectories(target.parent)
        val temporary = Files.createTempFile(target.parent, "everbook-", ".tmp")
        try {
            val outputCipher = Cipher.getInstance(cipher).apply { init(Cipher.ENCRYPT_MODE, secretKey) }
            Files.newOutputStream(temporary).use { raw ->
                raw.write(outputCipher.iv)
                CipherOutputStream(raw, outputCipher).use { NbtIo.writeCompressed(content, it) }
            }
            Files.move(temporary, target, ATOMIC_MOVE, REPLACE_EXISTING)
        } finally {
            Files.deleteIfExists(temporary)
        }
    }

    fun decryptCompound(file: File): CompoundTag? {
        if (!file.isFile) return null
        return file.inputStream().use { raw ->
            val iv = raw.readNBytes(16)
            if (iv.size != 16) throw IOException("Incomplete Everbook file")
            val decoder = Cipher.getInstance(cipher).apply { init(Cipher.DECRYPT_MODE, secretKey, IvParameterSpec(iv)) }
            CipherInputStream(raw, decoder).use { NbtIo.readCompressed(it, NbtAccounter.create(8L * 1024 * 1024)) }
        }
    }

    companion object {
        fun getKey(uuid: UUID, cipher: String): SecretKey =
            SecretKeySpec(longsToBytes(uuid.mostSignificantBits, uuid.leastSignificantBits), cipher)

        fun longsToBytes(x: Long, y: Long): ByteArray = ByteBuffer.allocate(16).putLong(x).putLong(y).array()
    }
}
