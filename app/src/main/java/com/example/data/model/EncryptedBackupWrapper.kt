package com.example.data.model

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class EncryptedBackupWrapper(
    val salt: String,
    val iv: String,
    val ciphertext: String,
    val iterationCount: Int?,
    val algorithm: String = "AES/GCM/NoPadding",
    val keyLength: Int = 256,
    val tagLength: Int = 128,
    val encryptionAlgorithm: String = "AES/GCM/NoPadding",
    val keyDerivationAlgorithm: String = "PBKDF2WithHmacSHA256",
    val keyLengthBits: Int = 256,
    val gcmTagLengthBits: Int = 128,
    val manifest: BackupIntegrityManifest,
    val profileVersion: String? = null
)
