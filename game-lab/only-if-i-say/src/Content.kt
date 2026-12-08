package app.bazilo.games.onlyifisay

import kotlinx.serialization.Serializable

enum class Classification { FAMILY }

@Serializable
data class Action(
    val id: String,
    val standing: String,
    val seated: String,
    val classification: Classification = Classification.FAMILY,
)

/** Original English pack. Keep IDs and order stable within checkpoint version 1. Separate from game logic. */
object EnglishContent {
    val phrases: List<String> get() = magicPhrases.toList()
    val actions: List<Action> get() = deck.toList()

    private val magicPhrases = listOf(
        "Bazilo says",
        "The captain asks",
        "Only if I say",
        "Party leader says",
        "The circle agrees",
        "Host requests",
        "Table rule says",
        "Caller commands",
        "Quiet coach says",
        "Room referee says",
        "Friendly boss says",
        "Signal keeper says",
    )

    private val deck = listOf(
        Action("touch-nose", "Touch your nose", "Point to your nose"),
        Action("wave-both", "Wave both hands", "Wave one hand"),
        Action("raise-right", "Raise your right hand", "Raise your right finger"),
        Action("raise-left", "Raise your left hand", "Raise your left finger"),
        Action("clap-once", "Clap once", "Tap two fingers together once"),
        Action("clap-twice", "Clap twice", "Tap two fingers together twice"),
        Action("stand-up", "Stand up", "Sit taller in your seat"),
        Action("sit-down", "Sit down", "Settle back in your seat"),
        Action("touch-shoulders", "Touch both shoulders", "Tap both collarbones"),
        Action("touch-knees", "Touch your knees", "Pat your lap"),
        Action("cross-arms", "Cross your arms", "Fold your hands"),
        Action("thumbs-up", "Give a thumbs up", "Show a thumbs-up with one hand"),
        Action("thumbs-down", "Give a thumbs down", "Show a thumbs-down with one hand"),
        Action("cover-eyes", "Cover your eyes", "Rest a hand over your eyes"),
        Action("cover-ears", "Cover your ears", "Rest a hand near one ear"),
        Action("touch-elbow", "Touch your elbow", "Point to your elbow"),
        Action("wiggle-fingers", "Wiggle your fingers", "Wiggle the fingers of one hand"),
        Action("shrug", "Shrug your shoulders", "Give a small seated shrug"),
        Action("nod-yes", "Nod your head yes", "Tilt your chin down once"),
        Action("shake-no", "Shake your head no", "Turn your chin slightly left and right"),
        Action("point-ceiling", "Point at the ceiling", "Point one finger upward"),
        Action("point-floor", "Point at the floor", "Point one finger downward"),
        Action("touch-chin", "Touch your chin", "Rest a finger on your chin"),
        Action("touch-cheek", "Touch your cheek", "Rest a finger on your cheek"),
        Action("make-ok", "Make an OK sign", "Form an OK circle with one hand"),
        Action("peace-sign", "Show a peace sign", "Hold up two fingers"),
        Action("pat-head", "Pat the top of your head", "Lightly tap the top of your head"),
        Action("rub-tummy", "Rub your tummy", "Pat your midsection once"),
        Action("stretch-arms", "Stretch both arms out", "Stretch one arm forward"),
        Action("hands-hips", "Put your hands on your hips", "Rest both hands on your sides"),
        Action("freeze-statue", "Freeze like a statue", "Hold still in your seat"),
        Action("smile-big", "Smile a big smile", "Smile without standing"),
        Action("look-left", "Look to your left", "Glance left without turning your body"),
        Action("look-right", "Look to your right", "Glance right without turning your body"),
        Action("count-three", "Count to three out loud", "Mouth the numbers one, two, three"),
        Action("say-hello", "Say hello", "Wave or mouth hello"),
        Action("tap-table", "Tap the table twice", "Tap your palm twice"),
        Action("spin-finger", "Spin one finger in a circle", "Draw a small circle in the air"),
        Action("reach-high", "Reach both hands high", "Reach one hand as high as you can while seated"),
        Action("touch-toes", "Touch your toes", "Reach toward your shoes or footrest"),
        Action("balance-one-foot", "Balance on one foot", "Lift one heel while staying seated"),
        Action("march-place", "March in place", "Tap alternate heels under your chair"),
        Action("shoulder-roll", "Roll your shoulders", "Roll one shoulder once"),
        Action("blink-twice", "Blink twice", "Blink both eyes twice"),
        Action("whisper-ready", "Whisper the word ready", "Mouth the word ready"),
        Action("point-neighbor", "Point at a neighbor", "Point sideways without standing"),
        Action("hands-behind", "Put both hands behind your back", "Rest both hands behind you on the chair"),
        Action("finger-heart", "Make a heart with your fingers", "Form a small heart with two hands"),
    )
}
