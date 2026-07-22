package com.example.data.service

import android.util.Base64
import java.security.MessageDigest
import java.security.SecureRandom
import java.security.spec.KeySpec
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

object BackupEncryptionService {
    private const val ALGORITHM = "AES/GCM/NoPadding"
    private const val KEY_DERIVATION_ALGORITHM = "PBKDF2WithHmacSHA256"
    private const val DEFAULT_PBKDF2_ITERATIONS = 250_000
    const val ITERATION_COUNT = DEFAULT_PBKDF2_ITERATIONS
    private const val KEY_LENGTH = 256
    private const val SALT_LENGTH = 16 // bytes
    private const val IV_LENGTH = 12 // bytes
    private const val TAG_LENGTH_BIT = 128

    fun generateSalt(): ByteArray {
        val salt = ByteArray(SALT_LENGTH)
        SecureRandom().nextBytes(salt)
        return salt
    }

    fun generateIv(): ByteArray {
        val iv = ByteArray(IV_LENGTH)
        SecureRandom().nextBytes(iv)
        return iv
    }

    fun deriveKey(password: String, salt: ByteArray, iterationCount: Int = ITERATION_COUNT): SecretKeySpec {
        val factory = SecretKeyFactory.getInstance(KEY_DERIVATION_ALGORITHM)
        val spec: KeySpec = PBEKeySpec(password.toCharArray(), salt, iterationCount, KEY_LENGTH)
        val tmp = factory.generateSecret(spec)
        return SecretKeySpec(tmp.encoded, "AES")
    }

    fun encrypt(plainText: String, password: String, salt: ByteArray, iv: ByteArray, iterationCount: Int = ITERATION_COUNT): String {
        val keySpec = deriveKey(password, salt, iterationCount)
        val cipher = Cipher.getInstance(ALGORITHM)
        val gcmSpec = GCMParameterSpec(TAG_LENGTH_BIT, iv)
        cipher.init(Cipher.ENCRYPT_MODE, keySpec, gcmSpec)
        val cipherTextBytes = cipher.doFinal(plainText.toByteArray(Charsets.UTF_8))
        return Base64.encodeToString(cipherTextBytes, Base64.NO_WRAP)
    }

    fun decrypt(cipherText: String, password: String, salt: ByteArray, iv: ByteArray, iterationCount: Int = ITERATION_COUNT): String {
        val keySpec = deriveKey(password, salt, iterationCount)
        val cipher = Cipher.getInstance(ALGORITHM)
        val gcmSpec = GCMParameterSpec(TAG_LENGTH_BIT, iv)
        cipher.init(Cipher.DECRYPT_MODE, keySpec, gcmSpec)
        val cipherTextBytes = Base64.decode(cipherText, Base64.NO_WRAP)
        val plainTextBytes = cipher.doFinal(cipherTextBytes)
        return String(plainTextBytes, Charsets.UTF_8)
    }

    fun calculateSha256(text: String): String {
        val md = MessageDigest.getInstance("SHA-256")
        val digest = md.digest(text.toByteArray(Charsets.UTF_8))
        return digest.fold("") { str, it -> str + "%02x".format(it) }
    }
}
