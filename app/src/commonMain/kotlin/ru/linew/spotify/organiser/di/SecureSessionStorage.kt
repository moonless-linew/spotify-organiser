package ru.linew.spotify.organiser.di

interface SecureSessionStorage {
    /** Returns an empty string when there is no stored session. */
    @Throws(Exception::class)
    fun read(): String

    @Throws(Exception::class)
    fun write(value: String?)
}
