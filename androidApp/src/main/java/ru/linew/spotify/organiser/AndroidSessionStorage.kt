package ru.linew.spotify.organiser

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.AtomicFile
import ru.linew.spotify.organiser.common.tryCatching
import ru.linew.spotify.organiser.di.SecureSessionStorage
import java.io.File
import java.io.FileNotFoundException
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

private const val IV_BYTES = 12
private const val GCM_TAG_BYTES = 16
private const val GCM_TAG_BITS = 128
private const val KEY_BITS = 256

internal class AndroidSessionStorage(context: Context) : SecureSessionStorage {
    private val file = AtomicFile(File(context.noBackupFilesDir, SESSION_FILE))

    override fun read(): String {
        val bytes = tryCatching { file.readFully() }.getOrElse { failure ->
            if (failure is FileNotFoundException) return NO_SESSION
            throw failure
        }

        require(bytes.size >= IV_BYTES + GCM_TAG_BYTES)

        val cipher = Cipher.getInstance(CIPHER)
        cipher.init(
            Cipher.DECRYPT_MODE,
            requireNotNull(existingKey()),
            GCMParameterSpec(GCM_TAG_BITS, bytes, 0, IV_BYTES)
        )
        return cipher.doFinal(bytes, IV_BYTES, bytes.size - IV_BYTES).decodeToString()
    }

    override fun write(value: String?) {
        if (value == null) {
            file.delete()
            return
        }

        val key = existingKey() ?: KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE).run {
            init(
                KeyGenParameterSpec.Builder(KEY_ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                    .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                    .setKeySize(KEY_BITS)
                    .build()
            )
            generateKey()
        }

        val cipher = Cipher.getInstance(CIPHER)
        cipher.init(Cipher.ENCRYPT_MODE, key)
        val iv = cipher.iv
        check(iv.size == IV_BYTES)

        val encrypted = cipher.doFinal(value.encodeToByteArray())
        val stream = file.startWrite()

        tryCatching {
            stream.write(iv)
            stream.write(encrypted)
            file.finishWrite(stream)
        }.onFailure { failure ->
            if (failure is java.io.IOException) file.failWrite(stream)
        }.getOrThrow()
    }

    private fun existingKey(): SecretKey? = KeyStore.getInstance(KEYSTORE).run {
        load(null)
        getKey(KEY_ALIAS, null) as SecretKey?
    }

    private companion object {
        const val SESSION_FILE = "spotify-session"
        const val CIPHER = "AES/GCM/NoPadding"
        const val KEYSTORE = "AndroidKeyStore"
        const val NO_SESSION = ""
        const val KEY_ALIAS = "spotify-session-v1"
    }
}
