package ir.zyvora.znote

import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

object BackupCrypto {
    private val magic = "ZNOTE1".toByteArray(Charsets.US_ASCII)
    private const val ITERATIONS = 210000

    fun encrypt(plain: ByteArray, password: CharArray): ByteArray {
        require(password.size >= 8) { "گذرواژه باید حداقل ۸ نویسه باشد" }
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val iv = ByteArray(12).also { SecureRandom().nextBytes(it) }
        val spec = PBEKeySpec(password, salt, ITERATIONS, 256)
        val keyBytes = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA1").generateSecret(spec).encoded
        spec.clearPassword()
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(keyBytes, "AES"), GCMParameterSpec(128, iv))
        val encrypted = cipher.doFinal(plain)
        keyBytes.fill(0)
        return magic + salt + iv + encrypted
    }

    fun decrypt(file: ByteArray, password: CharArray): ByteArray {
        require(file.size > magic.size + 28 && file.copyOfRange(0, magic.size).contentEquals(magic)) { "فرمت فایل ZNote معتبر نیست" }
        val salt = file.copyOfRange(6, 22)
        val iv = file.copyOfRange(22, 34)
        val encrypted = file.copyOfRange(34, file.size)
        val spec = PBEKeySpec(password, salt, ITERATIONS, 256)
        val keyBytes = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA1").generateSecret(spec).encoded
        spec.clearPassword()
        return try {
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, SecretKeySpec(keyBytes, "AES"), GCMParameterSpec(128, iv))
            cipher.doFinal(encrypted)
        } finally { keyBytes.fill(0) }
    }
}
