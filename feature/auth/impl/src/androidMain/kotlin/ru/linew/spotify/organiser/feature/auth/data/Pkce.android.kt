package ru.linew.spotify.organiser.feature.auth.data

import java.security.MessageDigest
import java.security.SecureRandom

private val random = SecureRandom()
internal actual fun randomBytes(size: Int): ByteArray = ByteArray(size).also(random::nextBytes)
internal actual fun sha256(bytes: ByteArray): ByteArray =
    MessageDigest.getInstance(AuthorizationAttempt.SHA_256).digest(bytes)
