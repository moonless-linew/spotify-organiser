package ru.linew.spotify.organiser.reviewcore.data

interface HistoryRows {
    fun read(account: String): List<String>?
    fun migrate(account: String, entries: Map<String, String>)
    fun put(account: String, id: String, payload: String)
    fun remove(account: String, id: String)
    fun clear(account: String)
    fun close() {}
}
