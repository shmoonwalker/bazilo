package app.bazilo.finder

import app.bazilo.core.Difficulty
import app.bazilo.core.GameFormat
import app.bazilo.core.GameId
import app.bazilo.core.GameRegistry
import app.bazilo.core.Reason
import app.bazilo.fakeRegistry
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class FinderDraftTest {
    private val registry = fakeRegistry()
    private val quick = registry.find(GameId("quick-cards"))!!.metadata
    private val party = registry.find(GameId("big-party"))!!.metadata

    @Test
    fun incompleteUntilPlayerCountChosen() {
        assertFalse(FinderDraft().isComplete())
        assertNull(FinderDraft().toFinderInput())
        assertIs<FinderResults.Incomplete>(resolveFinderResults(registry, FinderDraft()))
        assertTrue(FinderDraft(players = 4).isComplete())
    }

    @Test
    fun playerCountIsNeverRelaxedAndNoCompatibleExplains() {
        val results = resolveFinderResults(registry, FinderDraft(players = 20))
        val none = assertIs<FinderResults.NoCompatible>(results)
        assertEquals(20, none.players)
        assertTrue(none.message.contains("20"))
        assertTrue(none.message.contains("never", ignoreCase = true))
    }

    @Test
    fun softMissesSurfaceMatchedAndMissedReasons() {
        val draft = FinderDraft(players = 3, maxMinutes = 30, format = GameFormat.TEAMS)
        val results = assertIs<FinderResults.Matches>(resolveFinderResults(registry, draft))
        assertEquals(listOf(quick), results.recommendations.map { it.game })
        val only = results.recommendations.single()
        assertEquals(listOf(Reason.PLAYERS, Reason.TIME), only.matched)
        assertEquals(listOf(Reason.FORMAT), only.missed)
        assertEquals(listOf("Player count", "Time"), only.matchedLabels())
        assertEquals(listOf("Format"), only.missedLabels())
        assertEquals(0, results.exactCount)
        assertEquals(1, results.softMissCount)
        val tip = softPreferenceAlternatives(draft, results)
        assertTrue(tip != null && tip.contains("format") && tip.contains("max time"))
        assertTrue(tip.startsWith("Clear") || tip.contains("Clear "))
        assertFalse(tip.contains("Clear player", ignoreCase = true))
    }

    @Test
    fun exactMatchesRankFirstAndSurpriseStaysCompatible() {
        val draft = FinderDraft(players = 4, difficulty = Difficulty.MEDIUM)
        val results = assertIs<FinderResults.Matches>(resolveFinderResults(registry, draft))
        assertEquals(listOf(party, quick), results.recommendations.map { it.game })
        assertEquals(1, results.exactCount)
        repeat(20) { seed ->
            assertEquals(party, surprisePick(registry, draft, Random(seed)))
        }
        assertNull(surprisePick(registry, FinderDraft(players = 20), Random(1)))
        assertNull(surprisePick(registry, FinderDraft(), Random(1)))
    }

    @Test
    fun prefillFromPartyOnlyWhenUnset() {
        assertEquals(4, FinderDraft().prefilledFromParty(4).players)
        assertEquals(3, FinderDraft(players = 3).prefilledFromParty(4).players)
        assertNull(FinderDraft().prefilledFromParty(1).players)
    }

    @Test
    fun softTogglesAndEncodeRoundTrip() {
        var draft = FinderDraft(players = 4)
            .withMaxMinutes(15)
            .withFormat(GameFormat.TEAMS)
            .withDifficulty(Difficulty.EASY)
        assertEquals(15, draft.maxMinutes)
        draft = draft.withMaxMinutes(15)
        assertNull(draft.maxMinutes)
        assertEquals(draft.copy(maxMinutes = 20, format = GameFormat.MIXED), FinderDraft.decode(draft.copy(maxMinutes = 20, format = GameFormat.MIXED).encode()))
    }

    @Test
    fun emptyCatalogueIsNoCompatibleNotIncomplete() {
        val empty = resolveFinderResults(GameRegistry(emptyList()), FinderDraft(players = 4))
        assertIs<FinderResults.NoCompatible>(empty)
    }
}
