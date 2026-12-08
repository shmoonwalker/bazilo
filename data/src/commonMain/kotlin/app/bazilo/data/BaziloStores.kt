package app.bazilo.data

import androidx.datastore.core.CorruptionException
import androidx.datastore.core.DataStore
import androidx.datastore.core.DataStoreFactory
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.core.okio.OkioSerializer
import androidx.datastore.core.okio.OkioStorage
import app.bazilo.core.Library
import app.bazilo.core.Party
import app.bazilo.core.Preferences
import app.bazilo.core.Store
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.KSerializer
import kotlinx.serialization.json.Json
import okio.BufferedSink
import okio.BufferedSource
import okio.FileSystem
import okio.Path
import okio.SYSTEM

/**
 * The app's four persisted files in [directory], one DataStore each.
 * Build exactly one instance per process (DataStore refuses two live instances on the same file);
 * cancel [scope] before building another one on the same directory.
 */
class BaziloStores(
    private val directory: Path,
    private val scope: CoroutineScope = CoroutineScope(Dispatchers.IO + SupervisorJob()),
    private val fileSystem: FileSystem = FileSystem.SYSTEM,
) {
    private fun <T> store(name: String, serializer: OkioSerializer<T>, onCorrupt: (() -> T)?): Store<T> =
        DataStoreStore(
            DataStoreFactory.create(
                storage = OkioStorage(fileSystem, serializer) { directory / name },
                corruptionHandler = onCorrupt?.let { ReplaceFileCorruptionHandler { _ -> it() } },
                scope = scope,
            ),
        )

    val preferences: Store<Preferences> = store("preferences.json", JsonSerializer(Preferences.serializer(), Preferences()), ::Preferences)
    val library: Store<Library> = store("library.json", JsonSerializer(Library.serializer(), Library()), ::Library)
    val party: Store<Party> = store("party.json", JsonSerializer(Party.serializer(), Party()), ::Party)

    /** Raw envelope JSON; never replaced on corruption: `SessionService` reports it as Corrupt. */
    val session: Store<String?> = store("session.json", RawTextSerializer, null)
}

private class DataStoreStore<T>(private val store: DataStore<T>) : Store<T> {
    override val data: Flow<T> = store.data
    override suspend fun update(transform: suspend (T) -> T): T = store.updateData(transform)
}

private val json = Json { ignoreUnknownKeys = true }

private class JsonSerializer<T>(private val serializer: KSerializer<T>, override val defaultValue: T) : OkioSerializer<T> {
    override suspend fun readFrom(source: BufferedSource): T =
        try {
            json.decodeFromString(serializer, source.readUtf8())
        } catch (e: IllegalArgumentException) { // includes SerializationException
            throw CorruptionException("Unreadable JSON", e)
        }

    override suspend fun writeTo(t: T, sink: BufferedSink) {
        sink.writeUtf8(json.encodeToString(serializer, t))
    }
}

/** Missing or empty file reads as null; writing null leaves an empty file. */
private object RawTextSerializer : OkioSerializer<String?> {
    override val defaultValue: String? = null
    override suspend fun readFrom(source: BufferedSource): String? = source.readUtf8().ifEmpty { null }
    override suspend fun writeTo(t: String?, sink: BufferedSink) {
        if (t != null) sink.writeUtf8(t)
    }
}
