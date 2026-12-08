package app.bazilo.core

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * One persisted value, the same shape as androidx DataStore so `:data` can wrap it directly.
 * Updates are atomic: a failed [update] leaves the stored value unchanged.
 */
interface Store<T> {
    val data: Flow<T>
    suspend fun update(transform: suspend (T) -> T): T
}

/** Memory-only store for tests, previews and non-resumable sessions. */
class InMemoryStore<T>(initial: T) : Store<T> {
    private val state = MutableStateFlow(initial)
    private val lock = Mutex()
    override val data: Flow<T> = state
    override suspend fun update(transform: suspend (T) -> T): T = lock.withLock { transform(state.value).also { state.value = it } }
}
