package com.example.data.service

import android.util.Base64
import com.example.data.model.EncryptedBackupWrapper
import com.example.data.model.BackupValidationError
import com.example.data.model.BackupValidationException

object EncryptedBackupPolicy {
    const val MIN_ITERATIONS = 10_000
    const val MAX_ITERATIONS = 500_000
    const val DEFAULT_ITERATIONS = 250_000
    
    const val KEY_LENGTH_BITS = 256
    const val TAG_LENGTH_BITS = 128
    const val SALT_LENGTH_BYTES = 16
    const val IV_LENGTH_BYTES = 12
    
    const val ALGORITHM_AES_GCM = "AES/GCM/NoPadding"
    const val KDF_PBKDF2 = "PBKDF2WithHmacSHA256"

    /**
     * Validates an EncryptedBackupWrapper against strict cryptographic rules.
     * Throws BackupValidationException with stable error identifiers.
     */
    fun validate(wrapper: EncryptedBackupWrapper) {
        val iterations = wrapper.iterationCount ?: throw BackupValidationException(
            BackupValidationError.MISSING_ITERATION_COUNT,
            "Missing iteration count."
        )
        if (iterations < MIN_ITERATIONS || iterations > MAX_ITERATIONS) {
            throw BackupValidationException(
                BackupValidationError.ITERATION_OUT_OF_RANGE,
                "PBKDF2 iteration count must be between $MIN_ITERATIONS and $MAX_ITERATIONS."
            )
        }

        // Validate Profile Version vs Iteration count
        val profile = wrapper.profileVersion
        if (profile != null && profile != "v1" && profile != "v2") {
            throw BackupValidationException(
                BackupValidationError.UNSUPPORTED_ENCRYPTION_PROFILE,
                "Unsupported encryption profile: $profile"
            )
        }

        if (profile == "v2") {
            if (iterations != DEFAULT_ITERATIONS) {
                throw BackupValidationException(
                    BackupValidationError.PROFILE_VERSION_MISMATCH,
                    "Current profile v2 must use exactly $DEFAULT_ITERATIONS iterations."
                )
            }
        } else {
            // Legacy profile (null or "v1")
            if (iterations != MIN_ITERATIONS && iterations != 150_000) {
                throw BackupValidationException(
                    BackupValidationError.PROFILE_VERSION_MISMATCH,
                    "Legacy profile must use exactly $MIN_ITERATIONS or 150,000 iterations."
                )
            }
        }

        // Validate encryption algorithms and prevent conflicting legacy/current values
        if (wrapper.algorithm != ALGORITHM_AES_GCM || wrapper.encryptionAlgorithm != ALGORITHM_AES_GCM) {
            throw BackupValidationException(
                BackupValidationError.UNSUPPORTED_ALGORITHM,
                "Unsupported encryption algorithm or algorithm conflict detected."
            )
        }

        // Key derivation algorithm
        if (wrapper.keyDerivationAlgorithm != KDF_PBKDF2) {
            throw BackupValidationException(
                BackupValidationError.UNSUPPORTED_KDF,
                "Unsupported key derivation algorithm."
            )
        }

        // Key length
        if (wrapper.keyLength != KEY_LENGTH_BITS || wrapper.keyLengthBits != KEY_LENGTH_BITS) {
            throw BackupValidationException(
                BackupValidationError.INVALID_KEY_LENGTH,
                "Key length must be exactly $KEY_LENGTH_BITS bits."
            )
        }

        // GCM tag length
        if (wrapper.tagLength != TAG_LENGTH_BITS || wrapper.gcmTagLengthBits != TAG_LENGTH_BITS) {
            throw BackupValidationException(
                BackupValidationError.INVALID_TAG_LENGTH,
                "GCM tag length must be exactly $TAG_LENGTH_BITS bits."
            )
        }

        // Salt validation (must be valid Base64 and correct size)
        if (wrapper.salt.isBlank()) {
            throw BackupValidationException(
                BackupValidationError.INVALID_SALT_ENCODING,
                "Missing salt."
            )
        }
        val saltBytes = try {
            Base64.decode(wrapper.salt, Base64.NO_WRAP)
        } catch (e: Exception) {
            throw BackupValidationException(
                BackupValidationError.INVALID_SALT_ENCODING,
                "Invalid salt encoding."
            )
        }
        if (saltBytes == null || saltBytes.size != SALT_LENGTH_BYTES) {
            throw BackupValidationException(
                BackupValidationError.INVALID_SALT_LENGTH,
                "Salt must be exactly $SALT_LENGTH_BYTES bytes."
            )
        }

        // IV validation (must be valid Base64 and correct size)
        if (wrapper.iv.isBlank()) {
            throw BackupValidationException(
                BackupValidationError.INVALID_IV_ENCODING,
                "Missing IV."
            )
        }
        val ivBytes = try {
            Base64.decode(wrapper.iv, Base64.NO_WRAP)
        } catch (e: Exception) {
            throw BackupValidationException(
                BackupValidationError.INVALID_IV_ENCODING,
                "Invalid IV encoding."
            )
        }
        if (ivBytes == null || ivBytes.size != IV_LENGTH_BYTES) {
            throw BackupValidationException(
                BackupValidationError.INVALID_IV_LENGTH,
                "IV must be exactly $IV_LENGTH_BYTES bytes."
            )
        }

        // Ciphertext verification
        if (wrapper.ciphertext.isBlank()) {
            throw BackupValidationException(
                BackupValidationError.INVALID_CIPHERTEXT_ENCODING,
                "Missing ciphertext."
            )
        }
        try {
            Base64.decode(wrapper.ciphertext, Base64.NO_WRAP)
        } catch (e: Exception) {
            throw BackupValidationException(
                BackupValidationError.INVALID_CIPHERTEXT_ENCODING,
                "Invalid ciphertext encoding."
            )
        }
    }
}

