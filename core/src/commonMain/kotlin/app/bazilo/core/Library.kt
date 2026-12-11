package app.bazilo.core

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable

@Serializable data class HistoryEntry(val gameId: GameId, val playedAtMs: Long)

/** Favorites and recently played games, persisted together. */
@Serializable data class Library(val favorites: List<GameId> = emptyList(), val history: List<HistoryEntry> = emptyList())

/** FR-09. Unknown ids (a removed game) are ignored on read but kept, in case the game returns. */
class FavoritesService(private val store: Store<Library>, private val registry: GameRegistry) {
    val favorites: Flow<List<GameId>> = store.data.map { lib -> lib.favorites.filter { registry.find(it) != null } }

    suspend fun toggle(id: GameId) =
        store.update { it.copy(favorites = if (id in it.favorites) it.favorites - id else it.favorites + id) }
}

/** FR-10. Recorded only when gameplay actually starts; unique per game, newest first. */
class HistoryService(private val store: Store<Library>, private val registry: GameRegistry, private val nowMs: () -> Long) {
    val recent: Flow<List<HistoryEntry>> = store.data.map { lib -> lib.history.filter { registry.find(it.gameId) != null } }

    suspend fun record(id: GameId) = store.update { lib ->
        lib.copy(history = (listOf(HistoryEntry(id, nowMs())) + lib.history.filter { it.gameId != id }).take(MAX))
    }

    suspend fun clear() = store.update { it.copy(history = emptyList()) }

    companion object {
        const val MAX = 20
    }
}

enum class ThemeMode { SYSTEM, LIGHT, DARK }

/**
 * FR-12, FR-15. Read [Store.data] directly; changes apply immediately and never touch the session.
 * [sound] is the Sounds switch, [music] the Music switch. [launches] counts app launches for ad
 * pacing (no ads in the first session); it is not a user setting.
 */
@Serializable data class Preferences(
    val theme: ThemeMode = ThemeMode.SYSTEM,
    val sound: Boolean = true,
    val music: Boolean = false,
    val vibration: Boolean = true,
    val launches: Int = 0,
)

/**
 * Pause-screen mute. Sounds and Music move together: if either is on, both turn off; if both are
 * off, both turn on. Vibration is left as it is. The result is written back to the same store.
 */
fun Preferences.toggleMute(): Preferences {
    val hear = !(sound || music)
    return copy(sound = hear, music = hear)
}

/** "Reset local data" in Settings (J07). The UI confirms first. */
suspend fun resetAllLocalData(preferences: Store<Preferences>, library: Store<Library>, party: Store<Party>, session: Store<String?>) {
    preferences.update { Preferences() }
    library.update { Library() }
    party.update { Party() }
    session.update { null }
}
