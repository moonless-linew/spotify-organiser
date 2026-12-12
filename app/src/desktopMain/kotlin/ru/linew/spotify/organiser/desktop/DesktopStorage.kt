package ru.linew.spotify.organiser.desktop

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.microsoft.credentialstorage.StorageProvider
import com.microsoft.credentialstorage.model.StoredCredential
import ru.linew.spotify.organiser.history.HistoryDatabase
import ru.linew.spotify.organiser.history.SqlHistoryRows
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

internal class DesktopStorage {
    private val root = Path.of(System.getProperty(USER_HOME), APP_DIRECTORY)
    private val vault by lazy {
        checkNotNull(StorageProvider.getCredentialStorage(true, StorageProvider.SecureOption.REQUIRED))
    }

    fun historyRows() = SqlHistoryRows {
        val path = Files.createDirectories(root).resolve(SqlHistoryRows.FILE_NAME)
        JdbcSqliteDriver(JDBC_PREFIX + path, schema = HistoryDatabase.Schema)
    }

    private fun path(key: String): Path {
        val hash = MessageDigest.getInstance(DIGEST).digest(key.toByteArray())
        return root.resolve(Base64.getUrlEncoder().withoutPadding().encodeToString(hash))
    }

    fun read(key: String): String? = path(key).takeIf(Files::exists)?.let(Files::readString)

    fun write(key: String, value: String) {
        Files.createDirectories(root)
        val tmp = Files.createTempFile(root, TEMP_PREFIX, TEMP_SUFFIX)
        try {
            Files.writeString(tmp, value)
            Files.move(tmp, path(key), StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING)
        } finally {
            Files.deleteIfExists(tmp)
        }
    }

    private fun encryptionKey(create: Boolean): SecretKeySpec {
        val credential = vault.get(KEY_ID)
        val raw = if (credential != null) {
            try {
                Base64.getDecoder().decode(String(credential.password))
            } finally {
                credential.clear()
            }
        } else {
            check(create)
            val bytes = ByteArray(KEY_BYTES).also(SecureRandom()::nextBytes)
            val saved = StoredCredential(ACCOUNT, Base64.getEncoder().encodeToString(bytes).toCharArray())
            try {
                check(vault.add(KEY_ID, saved))
            } finally {
                saved.clear()
            }
            bytes
        }
        return SecretKeySpec(raw, KEY_ALGORITHM).also { raw.fill(0) }
    }

    fun readSession(): String? {
        val encrypted = read(SESSION)?.let(Base64.getDecoder()::decode) ?: return null
        val cipher = Cipher.getInstance(CIPHER)
        cipher.init(Cipher.DECRYPT_MODE, encryptionKey(false), GCMParameterSpec(TAG_BITS, encrypted, 0, IV_BYTES))
        return cipher.doFinal(encrypted, IV_BYTES, encrypted.size - IV_BYTES).decodeToString()
    }

    fun writeSession(value: String?) {
        if (value == null) {
            Files.deleteIfExists(path(SESSION))
            return
        }
        Files.createDirectories(root)
        java.nio.channels.FileChannel.open(
            root.resolve(LOCK_FILE),
            java.nio.file.StandardOpenOption.CREATE,
            java.nio.file.StandardOpenOption.WRITE
        ).use { channel ->
            channel.lock().use {
                val cipher = Cipher.getInstance(CIPHER)
                cipher.init(Cipher.ENCRYPT_MODE, encryptionKey(true))
                write(
                    SESSION,
                    Base64.getEncoder().encodeToString(cipher.iv + cipher.doFinal(value.encodeToByteArray()))
                )
            }
        }
    }

    private companion object {
        const val JDBC_PREFIX = "jdbc:sqlite:"
        const val USER_HOME = "user.home"
        const val APP_DIRECTORY = ".spotify-organiser"
        const val DIGEST = "SHA-256"
        const val TEMP_PREFIX = "update-"
        const val TEMP_SUFFIX = ".tmp"
        const val ACCOUNT = "spotify"
        const val KEY_ALGORITHM = "AES"
        const val CIPHER = "AES/GCM/NoPadding"
        const val SESSION = "session"
        const val LOCK_FILE = "session.lock"
        const val KEY_BYTES = 32
        const val TAG_BITS = 128
        const val IV_BYTES = 12
        const val KEY_ID = "ru.linew.spotify.organiser.session-key.v1"
    }
}
