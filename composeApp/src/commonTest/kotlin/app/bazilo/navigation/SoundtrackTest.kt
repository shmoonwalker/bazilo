package app.bazilo.navigation

import app.bazilo.ui.audio.Track
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class SoundtrackTest {
    @Test
    fun menusUseTheThemeAndGamesUseTheirOwnLoop() {
        assertEquals(Track.THEME, soundtrack(Route.Home, null))
        assertEquals(Track.THEME, soundtrack(Route.Library, null))
        assertEquals(Track.THEME, soundtrack(Route.Setup("bussen"), "bussen"))
        assertEquals(Track.BUSSEN, soundtrack(Route.Gameplay("now"), "bussen"))
        assertEquals(Track.TIME_BOMB, soundtrack(Route.Pause("now"), "time-bomb"))
        assertEquals(Track.OUTSIDER, soundtrack(Route.Gameplay("now"), "outsider"))
        assertEquals(Track.PANTOMIME, soundtrack(Route.Gameplay("now"), "pantomime"))
        assertEquals(Track.PANTOMIME, soundtrack(Route.Pause("now"), "pantomime"))
    }

    @Test
    fun otherScreensAndUnknownGamesStayQuiet() {
        assertNull(soundtrack(Route.Results("now"), "bussen"))
        assertNull(soundtrack(Route.Results("now"), "pantomime"))
        assertNull(soundtrack(Route.Explore, null))
        assertNull(soundtrack(Route.Settings, null))
        assertNull(soundtrack(Route.Gameplay("now"), "practice"))
        assertNull(soundtrack(Route.Pause("now"), null))
    }
}
