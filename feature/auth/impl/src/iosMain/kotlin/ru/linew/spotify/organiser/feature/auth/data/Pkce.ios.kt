@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package ru.linew.spotify.organiser.feature.auth.data

import kotlinx.cinterop.addressOf
import kotlinx.cinterop.reinterpret
import kotlinx.cinterop.usePinned
import platform.CoreCrypto.CC_SHA256
import platform.Security.SecRandomCopyBytes
import platform.Security.errSecSuccess
import platform.Security.kSecRandomDefault

private const val SHA256_BYTES = 32

internal actual fun randomBytes(size: Int): ByteArray = ByteArray(size).also { bytes ->
    bytes.usePinned { check(SecRandomCopyBytes(kSecRandomDefault, size.toULong(), it.addressOf(0)) == errSecSuccess) }
}

internal actual fun sha256(bytes: ByteArray): ByteArray = ByteArray(SHA256_BYTES).also { digest ->
    bytes.usePinned { input ->
        digest.usePinned { output ->
            CC_SHA256(input.addressOf(0), bytes.size.toUInt(), output.addressOf(0).reinterpret())
        }
    }
}
