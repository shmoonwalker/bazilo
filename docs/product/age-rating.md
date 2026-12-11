# Target audience and age rating — Bazilo

> **Not legal advice.** This document provides a draft content review and store questionnaire input for Google Play (IARC + Target audience and content) and the Apple App Store (Age Rating), based on official Google Play, Apple App Store Connect, IARC, PEGI, and ESRB documentation checked on **2026-12-10**. Actual store ratings are calculated by IARC and App Store Connect at submission time and may be overridden by independent rating authorities after release.

## 1. Confirmed target audience decision

Recorded on **2026-12-08** in [docs/product/decisions.md](decisions.md) and [issue #49](https://github.com/shmoonwalker/bazilo/issues/49):

- **Target audience:** **13+**, general/teen and adult party groups; **not designed for children** under 13.
- **Children's programs:** **Not** in Google Play Families and **not** in the Apple App Store Kids category.
- **Content scope:** Base app and all V1 games stay teen-safe / family-friendly; no adult packs, no drinking challenges, no real-money or virtual-currency wagering.
- **User input & connectivity:** Offline pass-the-phone only; user-typed player/team names (and local drawings/answers in lab games) stay strictly on one device; no accounts, no chat, no online multiplayer, no location sharing, no in-app purchases in V1.
- **Ads:** Google AdMob full-screen interstitials between games, gated by Google UMP consent in EEA/UK/CH; currently configured with `MAX_AD_CONTENT_RATING_T`, `TAG_FOR_CHILD_DIRECTED_TREATMENT_FALSE`, and `TAG_FOR_UNDER_AGE_OF_CONSENT_FALSE` (`androidApp/.../AdMobAdService.kt`).

### Critical alignment check: `MAX_AD_CONTENT_RATING_T` vs calculated content rating

**Sources checked (2026-12-10):**
- [Google Play Console Help — Content rating requirements for apps, games, and the ads served on both](https://support.google.com/googleplay/android-developer/answer/9859655?hl=en)
- [Google AdMob Help — Google Play Inappropriate Ads policy update](https://support.google.com/admob/answer/15273701?hl=en)

On Google Play, **Content rating (IARC)** and **Target audience and content** are separate axes:
- **IARC** rates only the *in-app content*. Because Bazilo's games have no violence, profanity, sexual themes, alcohol/drugs, or gambling, IARC will almost certainly calculate **PEGI 3 / ESRB Everyone (E) / IARC 3+**.
- **Target audience and content** declares who the app is built for (**13+**, not children) so Families Policy does not apply.

**Important warning:** Google Play's Content Rating & Inappropriate Ads policy explicitly requires that **"Ads and their associated offers (like an ad promoting the download of another app) must be appropriate for your app's content rating."** Serving **Teen (`T`)** ads inside an app rated **ESRB Everyone (E) / PEGI 3** creates an Inappropriate Ads policy mismatch.

- **Do not** misrepresent Bazilo's content in the IARC questionnaire to force a Teen rating (Google Play prohibits misrepresenting content and may suspend or remove the app).
- **Recommended action before shipping live ads:** Lower the AdMob `maxAdContentRating` cap from **`T`** to **`G`** (general audiences, matching PEGI 3 / ESRB Everyone) in both the AdMob UI and `RequestConfiguration` — while keeping Google Play Target Audience at **13–15, 16–17, 18 and over** so Families Policy remains non-applicable. *(Confirm final calculated IARC rating in Play Console first; if an authority ever assigns PEGI 7 / E10+, `PG` would match.)*
- **Note on EU GDPR age of consent (13 vs 16):** See [docs/product/eu-compliance.md](eu-compliance.md) §4 (the Netherlands and 8 other EU states set GDPR Art. 8 consent age at **16**, even though Google Play's under-13 boundary is 13).

---

## 2. Game-by-game content review

Reviewed on **2026-12-10** against all `docs/games/*/game-design.md` files, bundled English prompt packs (`Content.kt`), `composeApp/.../AppContainer.kt`, and [issue #101](https://github.com/shmoonwalker/bazilo/issues/101) (Bussen v2).

### 2.1 Integrated V1 games (`games/`)

| Game | Category | Content & prompt audit | Rating edge cases to watch |
|---|---|---|---|
| **Bussen** (`bussen`) — *v1 & v2 (#101)* | Cards | Standard 52-card deck only (ranks & suits). Zero text prompts, zero drinking rules, zero betting/money/chips. In **Bussen v2** (#101), points are removed; pyramid matches display dots for verbal "asks" that players decide out loud at the table. | **Store copy & rules wording:** Never use the words *"drinking game"*, *"shots"*, *"sips"*, *"bet"*, or *"wager"* in the app UI or store listing, because prominent alcohol or gambling references can raise PEGI to 12/16/18 and Apple to 13+. |
| **Outsider** (`outsider`) | Bluff & Deduction / Trivia & Words | 30 original English everyday/outdoors/making words (e.g. *Umbrella*, *Teapot*, *Acorn*, *Ribbon*); all tagged `FAMILY`. Pass-the-phone role reveal and private plurality vote. | None. Completely benign vocabulary and mechanics. |
| **Pantomime** (`pantomime`) | Acting & Guessing | 36 original English scenes across everyday, wildlife, workshop, and fantasy themes (e.g. *Peeling a long banana*, *A rabbit washing its ears*, *Gathering stars in a jar*); all tagged `FAMILY`. | None. Clean mime prompts, zero mature/violent content. |
| **Time Bomb** (`time-bomb`) | Speed & Reaction / Trivia & Words | 92 original English prompts: categories, letters, rhymes and "something…" (e.g. *Rhymes with CAT*, *Something sticky*); all tagged `FAMILY`, no drink words (tested). The bomb is a round cartoon character with a face; the BOOM is a cartoon burst with smoke puffs and confetti, and the holder only gets a sooty face. No realistic explosive, weapon, injury or violence. | **Title clarity:** Keep the icon, artwork and screenshots clearly cartoon (faced bomb, confetti, sooty face), never a realistic device or explosion. |

### 2.2 Prototype games in `game-lab/` (not yet in V1 `bundledGames`, reviewed proactively)

| Game | Category | Content & prompt audit | Rating edge cases if promoted to V1/V2 |
|---|---|---|---|
| **Broken Picture** (`broken-picture`) | Social & Creative | 42 silly family prompts (e.g. *A cat wearing sunglasses*, *A robot watering flowers*). Alternating local draw and text-guess chain on one phone; `NoScore`. | Drawings and guesses stay strictly on the one shared device for that room session — never uploaded or shared online (not online UGC). |
| **Code Crackers** (`code-crackers`) | Strategy & Logic | Pure numeric digit deduction (0–9, exact/close counts). | None. |
| **Guess Me** (`guess-me`) | Acting & Guessing | 48 everyday nouns (e.g. *apple*, *penguin*, *lighthouse*, *yo-yo*). No celebrity/brand/adult packs. | None. |
| **Hidden Treasure** (`hidden-treasure`) | Bluff & Deduction | Two teams privately stash a virtual treasure and call *Empty* / *Treasure*. Points only; no stakes, chips, or money. | None. |
| **Horse Race** (`horse-race`) | Cards / Dice & Luck | Four suit-aces race along a card track; players privately pick a suit and earn fixed points (3 for 1st, 1 for 2nd). No chips, no odds payout, no virtual currency, no betting/drinks. | **Simulated gambling watch:** Keep all UI labels strictly *"Pick a horse"* and *"Points"*, never *"Bet"*, *"Wager"*, *"Stake"*, or *"Odds payout"*. Any simulated gambling triggers **PEGI 18**, **ACB R 18+ (Australia)**, and **Apple 13+ / Australia R 18+**. |
| **Last Pebble** (`last-pebble`) | Strategy & Logic | Misère pebble-taking subtraction game. Points only. | None. |
| **Mäxchen** (`maexchen`) | Dice & Luck / Bluff & Deduction | Two-dice bluffing game tracked with **lives only** (no drinks, bets, chips, or money). | Keep UI free of drinking/betting framing (same as Bussen and Horse Race). |
| **Only If I Say** (`only-if-i-say`) | Speed & Reaction | 48 simple physical actions with seated alternates (e.g. *Touch your nose*, *Wave both hands*) and 12 benign caller phrases; all tagged `FAMILY`. | None. |
| **Ridiculous Court** (`ridiculous-court`) | Social & Creative | 48 lighthearted everyday "charges" (e.g. *Leaving crumbs in the butter*, *Giving life advice to houseplants*). No real-world crime, violence, or mature topics. | None. Purely comedic family scenarios. |
| **Twin Spot** (`twin-spot`) | Speed & Reaction / Cards | Geometric shape matching (Circle, Triangle, Square, Star, Diamond, Cross). Points only. | None. |
| **Word Categories** (`word-categories`) | Trivia & Words | 12 everyday categories (City, Country, River, Food, Animal, etc.) + A–Z letter draw. Local pass-the-phone answer typing and group judging. | Typed words stay strictly on the local device — never transmitted or shared online. |

---

## 3. Google Play — Draft IARC content rating questionnaire

**Sources checked (2026-12-10):**
- [Google Play Console Help — Content rating requirements for apps, games, and the ads served on both](https://support.google.com/googleplay/android-developer/answer/9859655?hl=en)
- [IARC — FAQ](https://globalratings.com/faq/) and [About IARC](https://globalratings.com/about/)
- [IARC — Ratings Definitions](https://globalratings.com/ratings-definitions/)
- [PEGI — What do the labels mean?](https://pegi.info/what-do-the-labels-mean)
- [ESRB — Ratings Guide](https://www.esrb.org/ratings-guide/)

> **Note:** IARC's exact live question wording is accessible only inside Google Play Console (`Monitor and improve → Policy and programs → App content → Content rating`) ([IARC FAQ](https://globalratings.com/faq/)). The draft answers below cover the standard IARC **Game** category sections documented across Google Play, IARC, PEGI, and ESRB; verify any region-specific or updated follow-up wording when completing the form in Play Console.

### 3.1 Setup fields

| Field | Draft answer | Notes |
|---|---|---|
| Contact email | Dedicated developer email (from Play Console profile) | Used by IARC for rating certificates and authority notices. |
| Category | **Game** | Collection of party, card, word, and bluffing games. *(Select the standard Game category in Play Console.)* |

### 3.2 Content & interactive elements draft answers

| IARC topic | Draft answer | Reasoning for Bazilo |
|---|---|---|
| **Violence** (realistic, cartoon/fantasy, gore, weapons) | **No** | No violent acts, fighting, weapons, or depictions of harm in any game or artwork. (`Time Bomb` uses a cartoon bomb character and a confetti BOOM; nobody is hurt.) |
| **Fear / Horror** | **No** | No scary imagery, jump scares, or horror themes. |
| **Sexuality / Nudity / Suggestive themes** | **No** | Zero sexual content, nudity, or suggestive prompts in V1. |
| **Language** (profanity, swearing, crude humor, hate speech) | **No** | All bundled English strings and prompts are family-safe; no slurs, profanity, or crude humor. |
| **Controlled Substances** (alcohol, tobacco, illegal drugs — use or references) | **No** | Zero alcohol, tobacco, or drug references in-app. Bussen v2 uses verbal "asks" decided by players, not drinking prompts. |
| **Gambling / Simulated Gambling** (real-money wagering, casino-style simulated gambling, prominent gambling themes) | **No** | No real-money gambling, no virtual currency, no chips, no betting mechanics. Bussen is a card-guessing party game; lab games Horse Race and Mäxchen use points/lives only. |
| **Other sensitive content** (suicide/self-harm, criminal instruction, discrimination) | **No** | None present. (`Ridiculous Court` uses harmless domestic jokes.) |
| **Users interact / exchange content online** (chat, messaging, social feeds, online multiplayer, shared UGC) | **No** | Strictly offline pass-the-phone on one shared device. User-typed player/team names (and local guesses/drawings in lab games) stay only in local device storage and are never transmitted or visible to other users online. |
| **Shares user's physical location with other users** | **No** | No location permission, no maps, no user-to-user location sharing. *(AdMob's IP-derived approximate location is disclosed in Play's separate Data safety form, not here.)* |
| **Allows users to purchase digital goods** (in-app purchases, subscriptions, paid random items / loot boxes) | **No** | Free with ads only; no IAP, subscriptions, or paid random items in V1. |
| **Unrestricted web access** (in-app browser) | **No** | No embedded browser. Privacy policy / support links open externally in the user's browser (re-check exact wording of the web-access question in Play Console — `not confirmed` whether external links are excluded in the exact prompt, though IARC targets embedded/unrestricted web browsers). |

*(Separate Play Console declaration under `App content → Ads`: declare **"Yes, my app contains ads"**.)*

### 3.3 Expected Google Play (IARC) calculated ratings

| Authority | Territory | Expected rating | Reasoning (sources checked 2026-12-10) |
|---|---|---|---|
| **PEGI** | Europe & Middle East (incl. NL) | **PEGI 3** | Suitable for all age groups; no violence, fear, bad language, gambling themes/simulation, or in-game purchases ([PEGI](https://pegi.info/what-do-the-labels-mean), [Google Play](https://support.google.com/googleplay/android-developer/answer/9859655?hl=en)). |
| **ESRB** | Americas | **Everyone (E)** | Suitable for all ages; no content descriptors and no Interactive Elements (*Users Interact*, *In-Game Purchases*, *Shares Location*) ([ESRB](https://www.esrb.org/ratings-guide/), [Google Play](https://support.google.com/googleplay/android-developer/answer/9859655?hl=en)). |
| **USK** | Germany | **USK 0 (All ages)** | No youth-protection-relevant content and no unmoderated online user interaction ([Google Play](https://support.google.com/googleplay/android-developer/answer/9859655?hl=en)). |
| **ACB** | Australia (games) | **G (General)** | Very mild / no classifiable impact. *Critical:* keep simulated gambling strictly **No**, because ACB assigns **R 18+** to any game with simulated gambling ([IARC Definitions](https://globalratings.com/ratings-definitions/)). |
| **ClassInd** | Brazil | **All ages (L)** *(not confirmed whether ads affect ClassInd in Play's IARC logic)* | No violent, sexual, language, or substance content ([Google Play](https://support.google.com/googleplay/android-developer/answer/9859655?hl=en)). |
| **GRAC** | South Korea | **All** *(not confirmed until Play Console calculates)* | No objectionable content or simulated gambling. |
| **IARC Generic** | Rest of world | **3+** | No objectionable content ([IARC Definitions](https://globalratings.com/ratings-definitions/)). |

---

## 4. Google Play — Draft "Target audience and content" answers

**Source checked (2026-12-10):**
- [Google Play Console Help — Manage target audience and app content settings](https://support.google.com/googleplay/android-developer/answer/9867159?hl=en)
- [Google Play Console Help — Google Play Families Policies](https://support.google.com/googleplay/android-developer/answer/9893335?hl=en)

**Prerequisites in Play Console before completing this section:**
1. Declare **Contains ads = Yes** (`App content → Ads`).
2. Complete **App access** (all functionality available without login or special access).
3. Add **Privacy policy URL** (`https://bazilo.shadibuilds.dev/privacy`).

| Section / Question | Draft answer | Reasoning |
|---|---|---|
| **Target age group(s)** | Select **`13–15`**, **`16–17`**, and **`18 and over`** | Matches the 2026-12-08 decision (13+ general/teen and adult party audience). **Do NOT select** `5 and under`, `6–8`, or `9–12` — selecting any under-13 group triggers Google Play Families Policy (neutral age screen, Families Self-Certified Ads SDKs, child-directed ads). |
| **Restrict Minor Access (18+ only)** | **No / Not applicable** | Only available when selecting `18 and over` exclusively; Bazilo is teen-safe (13+). |
| **Designed for children / Appeal to children** | **No** | Bazilo is designed for teen and adult party nights, not children under 13. |
| **Google Play Families / Teacher Approved** | **Not enrolled / No** | Not targeting children under 13. |
| **Store listing check (Store presence)** | **Keep listing adult/teen-party oriented** | Google explicitly warns (`answer/9867159`) that if a 13+ app's icon, screenshots, or description contain childish visuals or marketing aimed at under-13s, Google may reject the app and require removing those elements or enrolling in Families. Use Bazilo's welcoming, non-childish party voice ([decisions](decisions.md)). |

---

## 5. Apple App Store Connect — Draft Age Rating questionnaire (2026 schema)

**Sources checked (2026-12-10):**
- [Apple App Store Connect Help — Age ratings values and definitions](https://developer.apple.com/help/app-store-connect/reference/app-information/age-ratings-values-and-definitions/)
- [Apple App Store Connect Help — Set an app age rating](https://developer.apple.com/help/app-store-connect/manage-app-information/set-an-app-age-rating/)
- [Apple App Store Connect Release Notes (19 November 2026 update)](https://developer.apple.com/help/app-store-connect/release-notes/)

> **2026 schema note:** Apple's current age rating tiers (for iOS 26 / iPadOS 26 / macOS Tahoe 26 and later) are **4+, 9+, 13+, 16+, 18+** (legacy devices on OS versions earlier than 26 map to **4+, 9+, 12+, 17+**). On **19 November 2026**, Apple added two mandatory descriptors — **Shared Location** and **Dating and Relationships** — required for all new submissions/updates (and all existing apps by **12 January 2027**).

### 5.1 Complete draft questionnaire answers

| Section | Descriptor | Draft answer | Reasoning for Bazilo |
|---|---|---|---|
| **In-App Controls** | Parental Controls | **No** | No built-in parental restriction tools. |
| **In-App Controls** | Age Assurance | **No** | No Declared Age Range API, age estimation, or ID check in V1. |
| **Capabilities** | Unrestricted Web Access | **No** | No embedded web browser. |
| **Capabilities** | User-Generated Content | **No** | Apple defines this as *"broad distribution of content created by users"*. Player names and local game inputs stay solely on one device with zero distribution. |
| **Capabilities** | Social Media *(+ Disabled for Users Under 13)* | **No** *(N/A)* | No feeds, profiles, likes, comments, or sharing. |
| **Capabilities** | Messaging and Chat | **No** | No text, voice, or video chat. |
| **Capabilities** | Shared Location *(added 19 Nov 2026)* | **No** | No location access or sharing. *(Declaring Yes automatically assigns Brazil **A16**.)* |
| **Capabilities** | Advertising | **Yes** | Google AdMob full-screen interstitial ads. |
| **Mature Themes** | Profanity or Crude Humor | **None** | All bundled English copy is family-safe. |
| **Mature Themes** | Horror/Fear Themes | **None** | None present. |
| **Mature Themes** | Alcohol, Tobacco, or Drug Use or References | **None** | No drinking prompts or substance references (confirm Bussen v2 stays free of alcohol wording). |
| **Mature Themes** | Dating and Relationships *(added 19 Nov 2026)* | **No** | No dating/matching features or romantic companion. *(Declaring Yes automatically assigns **18+** / Brazil **A18**.)* |
| **Medical or Wellness** | Medical or Treatment Information | **None** | None present. |
| **Medical or Wellness** | Health or Wellness Topics | **None** | None present. |
| **Sexuality or Nudity** | Mature or Suggestive Themes | **None** | None present in V1. |
| **Sexuality or Nudity** | Sexual Content or Nudity | **None** | None present. |
| **Sexuality or Nudity** | Graphic Sexual Content and Nudity | **None** | None present. *(Any non-None answer yields Unrated and blocks App Store distribution.)* |
| **Violence** | Cartoon or Fantasy Violence | **None** | None present. |
| **Violence** | Realistic Violence | **None** | None present. |
| **Violence** | Prolonged Graphic or Sadistic Realistic Violence | **None** | None present. |
| **Violence** | Guns or Other Weapons | **None** | None present. |
| **Chance-Based Activities** | Gambling | **No** | No real-money gambling or wagering. |
| **Chance-Based Activities** | Simulated Gambling | **None** | No casino-style wagering or betting even without real money. *(Declaring Infrequent triggers **13+** globally and **R 18+** in Australia.)* |
| **Chance-Based Activities** | Contests | **None** *(confirm in console)* | Apple defines Contests as *"events that allow users to compete with one another for rankings, rewards, or the achievement of personal goals"* (e.g. skill-based competitions, trivia quizzes). Bazilo has no online competitions, leaderboards, or prizes — only local pass-the-phone session scores. Even if **Infrequent** were selected, the global rating remains **4+**. |
| **Chance-Based Activities** | Loot Boxes | **No** | No randomized virtual items for purchase. |
| **Age Categories & Override** | Made for Kids | **No / Not Applicable** | **Do not select Made for Kids** (irreversible once approved; restricts third-party ads under Apple Kids guidelines). |
| **Age Categories & Override** | Override to Higher Age Rating | **Optional: consider `13+`** *(default: Not Applicable)* | See §5.2 below. Required if Bazilo adopts a EULA/Terms with a 13+ minimum age. |

### 5.2 Expected Apple App Store ratings

| Scope | Expected calculated rating | Reasoning (sources checked 2026-12-10) |
|---|---|---|
| **Global (iOS 26+)** | **4+** | All objectionable content descriptors are `None`/`No`. `Capabilities: Advertising` is explicitly permitted at **4+** ([Age ratings values](https://developer.apple.com/help/app-store-connect/reference/app-information/age-ratings-values-and-definitions/)). |
| **Global (OS earlier than 26)** | **4+** | Matches 4+ on legacy Apple OS versions. |
| **Brazil (self-rated, iOS 26+)** | **A12** | Apple's official Brazil self-rated table explicitly places `Capabilities: Advertising` in **A12** (unless overridden higher). |
| **Australia** | **4+** | No loot boxes (`16+`) and no simulated gambling (`R 18+`). |
| **Republic of Korea** | **All** | `Capabilities: Advertising` is listed under `All`. |
| **Vietnam** | **00+** | `Capabilities: Advertising` is listed under `00+`. |

**Should Bazilo use Apple's "Override to Higher Age Rating" → `13+`?**
- Apple explicitly allows choosing **Override to Higher Age Rating** (e.g. `13+`) while preserving accurate content descriptors ([Set an app age rating](https://developer.apple.com/help/app-store-connect/manage-app-information/set-an-app-age-rating/)).
- Apple states you **must** override to match if your app has a EULA/Terms of Service with a minimum age requirement higher than the calculated rating.
- Overriding to **`13+`** on iOS aligns the App Store badge with `site/privacy.html` (*"intended for people aged 13 and older"*), Bazilo's 13+ target audience decision, and teen-level advertising — without misrepresenting any content answers.

---

## 6. Action checklist (maps to issue #49)

- [x] **Target audience decided and recorded:** 13+, general/teen, not designed for children, not in Families/Kids ([decisions.md](decisions.md), 2026-12-08).
- [x] **Draft store questionnaires completed:** Google Play IARC (§3), Google Play Target audience and content (§4), and Apple App Store Connect 2026 Age Rating (§5).
- [x] **All game content reviewed:** All 4 V1 integrated games and all 11 `game-lab` prototypes audited (§2); copy guardrails documented for `Bussen`, `Time Bomb`, `Horse Race`, and `Mäxchen`.
- [ ] **Resolve AdMob ad content rating vs IARC mismatch before launch:** Verify the final IARC rating in Play Console (expected **PEGI 3 / ESRB Everyone**). To comply with Google Play's Inappropriate Ads policy, lower AdMob's `maxAdContentRating` from **`T`** to **`G`** (in both AdMob console blocking controls and `RequestConfiguration` on Android/iOS) so ad content matches the assigned content rating.
- [ ] **Submit questionnaires in both consoles:** Enter the draft answers in Google Play Console and App Store Connect; decide whether to enable Apple's **Override to Higher Age Rating → `13+`** (mandatory if Terms of Service specify a 13+ minimum age).
- [ ] **Re-verify before adding new games or adult packs:** Retake both questionnaires before shipping any future game with mature themes, online interaction, or in-app purchases.
