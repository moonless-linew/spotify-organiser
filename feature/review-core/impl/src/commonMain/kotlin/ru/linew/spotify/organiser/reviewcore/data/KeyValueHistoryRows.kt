package ru.linew.spotify.organiser.reviewcore.data

import kotlinx.serialization.json.Json

internal class KeyValueHistoryRows(
    private val get: (String) -> String?,
    private val write: (String, String) -> Unit,
) : HistoryRows {
    override fun read(account: String): List<String>? = ids(account)?.map { id ->
        requireNotNull(get(key(account, id)))
    }

    override fun migrate(account: String, entries: Map<String, String>) {
        entries.forEach { (id, payload) -> write(key(account, id), payload) }
        saveIndex(account, entries.keys.toList())
    }

    override fun put(account: String, id: String, payload: String) {
        val index = ids(account).orEmpty()
        write(key(account, id), payload)
        if (id !in index) saveIndex(account, index + id)
    }

    override fun remove(account: String, id: String) {
        saveIndex(account, ids(account).orEmpty() - id)
        write(key(account, id), EMPTY)
    }

    override fun clear(account: String) {
        val index = ids(account).orEmpty()
        saveIndex(account, emptyList())
        index.forEach { write(key(account, it), EMPTY) }
    }

    private fun ids(account: String) = get(key(account))?.let { Json.decodeFromString<List<String>>(it) }

    private fun saveIndex(account: String, ids: List<String>) = write(key(account), Json.encodeToString(ids))

    private fun key(account: String, id: String = EMPTY) = PREFIX + account.length + '/' + account + '/' + id

    private companion object {
        const val PREFIX = "decisions.v2/"
        const val EMPTY = ""
    }
}
