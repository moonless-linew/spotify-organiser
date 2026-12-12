package ru.linew.spotify.organiser.reviewcore.presentation

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import ru.linew.spotify.organiser.common.runCatchingCancellable
import ru.linew.spotify.organiser.reviewcore.domain.LibraryLoadException
import ru.linew.spotify.organiser.reviewcore.domain.LibraryMetadataRepository
import ru.linew.spotify.organiser.reviewcore.domain.LikedTracksRepository
import ru.linew.spotify.organiser.reviewcore.domain.ReviewStorage
import ru.linew.spotify.organiser.strings.Res
import ru.linew.spotify.organiser.strings.ResourceText
import ru.linew.spotify.organiser.strings.tracks_error

internal class LibraryImporter(
    private val session: ReviewSession,
    private val library: LikedTracksRepository?,
    private val metadata: LibraryMetadataRepository?,
    private val storage: ReviewStorage?,
) {
    private val current = session.current
    private val history = session.history
    private val pageLock = Mutex()
    private var importing: LibraryImport? = null

    fun reset() {
        importing = null
    }

    suspend fun loadPage(offset: Int) {
        val source = library ?: return
        val generation = session.generation

        pageLock.withLock {
            if (generation != session.generation || current.value.library.requestedOffset != offset) {
                return@withLock
            }

            runCatchingCancellable {
                prepareImport(generation)
                if (generation != session.generation) return@withLock

                val page = source.load(offset)
                if (generation != session.generation) return@withLock

                val batch = requireNotNull(importing)
                val next = batch.accept(page)
                if (next == null) {
                    batch.persistChanges(history.account, storage?.library, history.decisions.values)
                    if (generation != session.generation) return@withLock
                    importing = null
                }

                current.value = batch.update(current.value, page, next, history.decisions)
            }.onFailure { e ->
                if (generation != session.generation) return@withLock
                val message =
                    (e as? LibraryLoadException)?.userMessage
                        ?: ResourceText(Res.string.tracks_error)
                current.value = current.value.copy(library = current.value.library.copy(error = message))
            }
        }
    }

    private suspend fun prepareImport(generation: Long) {
        if (importing != null) return

        val id = if (storage != null) requireNotNull(metadata).accountId() else null
        val saved = id?.let { storage?.library?.load(it) }
        val records = withContext(Dispatchers.Default) { id?.let { storage?.history?.load(it) }.orEmpty() }
        if (generation != session.generation) return

        if (id != null) history.restore(id, records)
        val batch = LibraryImport(saved)
        importing = batch
        if (saved != null) current.value = batch.restore(current.value, history.decisions)
    }
}
