@file:OptIn(kotlin.js.ExperimentalWasmJsInterop::class)

package ru.linew.spotify.organiser.feature.auth.data

import org.kotlincrypto.hash.sha2.SHA256
import kotlin.io.encoding.Base64

@JsFun("(size) => btoa(String.fromCharCode(...crypto.getRandomValues(new Uint8Array(size))))")
private external fun secureRandomBase64(size: Int): String

internal actual fun randomBytes(size: Int): ByteArray = Base64.decode(secureRandomBase64(size))

internal actual fun sha256(bytes: ByteArray): ByteArray = SHA256().digest(bytes)
