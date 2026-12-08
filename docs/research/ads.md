# Ads in the app: provider, consent, audience, UX, plan

## Owner decisions — 2026-12-08
These override the recommendations below where they differ.
- **Audience:** 13+ (general/teen). Not in Google Play Families or the Apple Kids category. Ad content capped at **T**.
- **Content:** no adult packs in V1; the base app stays teen-safe.
- **Provider:** option A — Google AdMob only, with the Google UMP SDK for consent. No mediation in V1.
- **iOS tracking:** no App Tracking Transparency prompt and no IDFA in V1.
- **Interstitial frequency:** after results only, at most every 2nd finished game, at least 4 minutes apart, never in the first session or on cold start.
- **Rewarded ads:** **not in V1.** Add them once there is a bonus deck or game worth unlocking (planned reward: a 24-hour unlock).
- **Developer domain:** needed for the privacy policy and `app-ads.txt`; still to be acquired.
- **EU trader status:** likely applies, so store listings show contact details; verify during release work.

Research date: 2026-12-08. Scope: one shared phone, offline party games, Android 8+ / iOS 16+, KMP + Compose Multiplatform, individual developer in the EU, free with ads (interstitial between games + optional rewarded).

**How this was verified.** Direct page fetches of `developers.google.com` and `support.google.com` were blocked by this session's network (DNS refused). Claims below come from web-search results that quote those official pages (titles + snippets), checked on 2026-12-08. They are marked **[search]**. Anything from general knowledge without a source this session is marked **[unverified]**. Re-check every **[search]**/**[unverified]** item against the live page before shipping.

---

## 1. TL;DR recommendation

- **Provider: Google AdMob only (Google Mobile Ads SDK), no mediation in V1.** It is the simplest for an individual developer, has a built-in certified CMP (UMP), test ads, SPM support, and a €70 payout threshold. Mediation can be added later without touching shared code.
- **Consent: Google UMP SDK** (free, Google-certified, IAB TCF) for EEA/UK/Switzerland, plus the UMP "US states" message for US privacy laws. Show the consent form at first launch, before any ad request. Add a "Privacy options" row in Settings when UMP says it is required.
- **If consent is refused, still show ads.** Google serves non-personalised or "limited" ads. Never block play on consent.
- **iOS ATT: do not ask in V1.** Don't link AppTrackingTransparency, don't read the IDFA, and rely on SKAdNetwork and non-IDFA ads. This means one prompt fewer on a phone being passed around, at some cost in eCPM. Revisit if revenue matters.
- **Audience: declare 13+ (or older), general/teen audience, not Families and not the Kids category.** Set the AdMob max ad content rating to **T** (or PG if you want to play it safe). Choose the store age rating from your actual content: 12+/Teen for clean decks, 17+/Mature if you have adult decks.
- **Interstitial:** show it only after the results screen, when the user taps "Next/Back to menu" and before the menu appears. Never during the first session or on cold start. Then at most **one ad every 2 finished games, with at least 4 min between ads**. These numbers are our choice, not a Google figure. Tune them with remote config later if you have it. Otherwise hard-code them.
- **Rewarded ad:** an explicit, opt-in button in the game picker or lobby, never mid-round. The reward is to **unlock one bonus deck or game for 24 h** (or for the current party session). The reward text must appear before the ad. Rewards must not be required to play the base games.
- **Offline / no fill:** `showAfterGameIfDue()` returns immediately. There is no error UI and no retries in a loop. Preload one interstitial and one rewarded after consent; reload after each show; hide the rewarded button when no ad is loaded.
- **Must exist before real ads:** a privacy policy URL, a **developer website on your own domain with `/app-ads.txt`** linked in both store listings, a published app linked in AdMob (AdMob reviews the app for readiness), a published UMP GDPR message, the Data safety form and App Store privacy labels, and an age rating.
- **Integration:** use native SDKs behind your `AdService` interface, with about 150–250 lines per platform. Don't adopt a KMP AdMob wrapper library: they are young (0.x), single-maintainer and lag behind Kotlin/CMP versions. iOS uses **Swift Package Manager**, because Google stops shipping new SDK releases via CocoaPods after 2 Dec 2026 [search].
- **Effort:** about 4–6 dev-days for code, plus 2–4 days of non-code setup (website, policies, store forms, AdMob review wait).

---

## 2. Plan options

| | **A. AdMob + UMP, no mediation** (recommended) | **B. AdMob + UMP, AdMob mediation later** | **C. AppLovin MAX (+ AdMob as a network)** |
|---|---|---|---|
| What | 1 SDK per platform plus UMP | A, then add bidding adapters (e.g. Meta, AppLovin, Unity, Liftoff) via AdMob mediation groups | MAX SDK as mediator; AppLovin + AdMob + others as networks |
| Accounts | Google AdMob only | AdMob + each network account | AppLovin + each network (incl. AdMob) |
| Consent | UMP (certified CMP) | UMP; each partner must be in the UMP ad partners list or gets no consent | MAX can launch Google UMP itself [search] |
| Code in our app | Smallest | Same as A; only Gradle/SPM adapter deps added | Different SDK API; same `AdService` interface |
| Fill / eCPM, low volume | Good fill from Google demand; usually fine at small scale (qualitative) | Higher fill/eCPM once traffic is meaningful | Strong for games at scale; overhead at small scale |
| Child/Families | AdMob blocks non-certified sources for child-directed traffic [search] | Mediation groups must be limited to Families-certified SDKs if kids are targeted [search] | AppLovin has **left** the Play Families self-certified program [search], so it is a poor fit for kids |
| Payout | €70 threshold, monthly ~21st, SEPA [search] | Each network pays separately with its own thresholds | AppLovin $100, NET 15 via Tipalti [search]; others separate |
| Extra privacy work | 1 SDK in Data safety / privacy labels | +1 disclosure set per adapter | MAX + every adapter |
| Pick when | V1, low traffic, solo dev | Real traffic in many countries (e.g. >~5–10k DAU, a rough rule of thumb) and you want +eCPM | Monetisation is a main income source and you'll actively manage waterfalls/bidding |

Other providers considered:
- **Unity LevelPlay (ironSource).** A good games mediator, but account approval is reported to take weeks [search, anecdotal], and it is Unity-engine-first. It offers no gain over A/B for a native KMP app.
- **Meta Audience Network.** Bidding-only since 2021, so it is useful only as a mediation adapter in B or C [search]. It is not a standalone option.
- **Liftoff/Vungle, Pangle, Mintegral, InMobi, Amazon.** Use them as mediation adapters only (option B/C), not as the primary SDK. Pangle and Mintegral are China-based companies, which adds GDPR transfer questions [unverified].
- **Yandex Mobile Ads.** Only relevant for CIS markets. Skip, because the app is English-only.
- **KMP wrapper libs** found (2026): Meet-Miyani/admob-compose-multiplatform, LexiLabs basic-ads, MultiAds, KAdmob, corneloaie admob 0.1.0 [search]. Don't recommend them. Our interface needs 2–3 methods, and a wrapper pins Kotlin/CMP versions and adds a bus-factor risk.

---

## 3. Decisions the owner must make

| # | Decision | Recommended answer | How it changes the plan |
|---|---|---|---|
| D1 | Target audience / age | **13+** (Play target age groups 13–15, 16–17, 18+), not Families, not the Apple Kids category | If you include **under 13**, you need Play Families: a neutral age screen, ads to kids only from self-certified SDKs, no personalised ads, child-directed tagging, max rating G/PG [search]. Apple Kids category effectively bans 3rd-party ads unless the network documents human-reviewed kids ads [search]. That brings lower revenue, more work and review risk. If you choose **18+ only** (adult decks), raise the max ad rating to MA and set a 17+/18+ store rating. |
| D2 | Adult content in decks? | Keep the base app teen-safe; mark any adult deck clearly in-app | Decides the store rating (12+/Teen vs 17+/Mature) and the ad rating cap (T vs MA) |
| D3 | Ad provider | AdMob, no mediation (A) | See section 2 |
| D4 | Consent tool | Google UMP | A 3rd-party certified CMP (paid) is only needed if you want custom UI |
| D5 | iOS ATT prompt | **No** in V1 | If yes: add `NSUserTrackingUsageDescription`, show the prompt after UMP, declare "tracking" in privacy labels. You can't gate features on it (guideline 5.1.2) [search] |
| D6 | Interstitial cap | After results only, first session free, then ≤1 per 2 games and ≥4 min apart | Lower cap means less revenue but better reviews |
| D7 | Rewarded reward | Unlock 1 bonus deck/game for 24 h | Needs a "locked bonus content" concept; see section 5 |
| D8 | Developer website | Own domain (e.g. a GitHub Pages site on a custom domain), hosting privacy policy + `app-ads.txt` | AdMob needs app-ads.txt at the **root** of the domain listed in the store; subdomain limits apply [search] |
| D9 | EU trader status | Monetised with ads, so you are probably a "trader" under the DSA, and stores will show your address/phone/email publicly [unverified: confirm in Play Console/App Store Connect] | Consider a business address/PO box or a sole-proprietor registration |

---

## 4. Compliance checklist

| Requirement | Source | When |
|---|---|---|
| Google-certified CMP integrated with IAB TCF to serve **personalised** ads in EEA/UK (since 16 Jan 2024) and Switzerland (since 31 Jul 2024); otherwise only non-personalised/limited ads | https://support.google.com/admob/answer/13554116 [search] | Before release |
| UMP: call `requestConsentInfoUpdate` on every launch; load the form; check `canRequestAds` before any ad request; show a privacy options entry point when `privacyOptionsRequirementStatus == REQUIRED` | https://developers.google.com/admob/android/privacy , https://developers.google.com/admob/ios/privacy [search] | Before release |
| Publish the GDPR message (and the US-states message) in AdMob → Privacy & messaging | same as above [search] | Before release |
| US state laws: AdMob US-states settings / RDP, or a UMP GPP message (supports US National, CA, CO, CT, FL, VA strings); a CMP is not mandatory | https://support.google.com/admob/answer/9561022 , https://developers.google.com/admob/android/privacy/us-states [search] | Before release (cheap via UMP) |
| app-ads.txt at the root of the developer website; the site must be in the Play contact details and the App Store **Marketing URL** field; crawl takes ≤24 h to about 1 week; apps created after Jan 2025 that are unverified get limited serving | https://support.google.com/admob/answer/9363762 , https://developers.google.com/admob/ios/app-ads [search] | Before real ads |
| AdMob app readiness review: the app must be published on a supported store and linked; limited serving until approved (2–3 days typical) | https://support.google.com/admob/answer/10564477 [search] | After the first store release |
| Interstitials only at natural breaks; not unexpected, not at app launch or start of a level, not after a tap that expected something else | https://support.google.com/googleplay/android-developer/answer/12271244 , https://support.google.com/admob/answer/6066980 [search] | Design |
| Full-screen interstitials must be closable within 15 s (Play Better Ads, from 30 Sep 2022) | Play policy above; 15 s figure from secondary coverage [search, partly unverified] | The SDK handles this; don't wrap it |
| Interstitial guidance also covers the Back action (don't show an ad when the user presses back expecting to leave) | https://support.google.com/admob/answer/6066980 [search] | Design |
| Rewarded: user must affirmatively opt in; clear disclosure of action and reward before each ad; reward must be delivered; user can skip/dismiss | https://support.google.com/admob/answer/7313578 [search] | Design |
| Ads must not look like or be placed next to app controls (accidental clicks) | AdMob program policies https://support.google.com/admob/answer/6128543 [unverified this session] | Design |
| Play Data safety: GMA SDK collects/shares device or other IDs (Ad ID, App set ID), IP-derived approx. location, app interactions, diagnostics for advertising, analytics and fraud prevention | https://developers.google.com/admob/android/privacy/play-data-disclosure [search] | Before release |
| Play: declare "Contains ads"; Advertising ID declaration (keep the `AD_ID` permission that GMA merges in, or remove it if you want no Ad ID) | https://play.google.com/about/monetization-ads/ads/ad-id [search] | Before release |
| App Store privacy labels: follow Google's App Store data disclosure for GMA; the SDK ships a privacy manifest (since 11.2.0) | https://developers.google.com/admob/ios/privacy/data-disclosure [search] | Before release |
| iOS Info.plist: `GADApplicationIdentifier`, the `SKAdNetworkItems` list from Google | https://developers.google.com/admob/ios/quick-start , https://developers.google.com/admob/ios/privacy/strategies [search] | Integration |
| Families (only if D1 includes kids): neutral age screen, self-certified SDKs only, no personalised ads, TFCD/age treatment, rating ≤ G/PG | https://support.google.com/googleplay/android-developer/answer/9893335 , /12918983 , https://support.google.com/admob/answer/6223431 [search] | Only if D1 = kids |
| Max ad content rating (G/PG/T/MA) set in the AdMob UI or per request (request overrides UI) | https://developers.google.com/admob/android/targeting [search] | Before release |
| Privacy policy naming Google as an ad partner, plus consent and data info; linked in stores, the website and the app Settings | general store requirement [unverified this session] | Before release |
| Store age rating questionnaires (IARC on Play, Apple's questionnaire); say "Yes, contains ads" | [unverified this session] | Before release |

---

## 5. Ad UX for a pass-the-phone party app

**Interstitial**
- Trigger: on the results screen the user taps "Next" or "Menu". At that point, if an ad is due and loaded, show it, then navigate. This is a natural break, and the tap's intent ("leave the game") is honoured right after the ad. Never show it on Back from results, because Back should just navigate.
- Never show ads during setup, rounds, pause, secret/hand-over screens, cold start, the first session, or right after onboarding/consent.
- Cap (our choice): the first ad is after the 2nd completed game of the 2nd session or later. After that, ≥2 games **and** ≥4 min since the last ad. No more than one ad per tap. Store `gamesSinceAd`, `lastAdAt` and `sessionsCount` locally (settings store).
- If not loaded, offline or no consent info: skip silently and don't reset counters, so the next eligible break tries again.
- Pause audio/timers while the ad is up (Google: "pause the action") [search]. The SDK owns the ad's accessibility. Don't add your own countdown overlays or "ad in 3…" animations. Respect reduced motion in your own transitions only.

**Rewarded**
- Placement: a button on the game picker / deck list ("Watch an ad to unlock *Bonus Deck* for 24 h"). Show it only when an ad is loaded and the device is online. Add a confirm step ("Hand the phone to whoever is in charge — this plays a ~30 s ad"). That gives an explicit opt-in, which satisfies the policy.
- Reward ideas, ranked:
  1. **Unlock one bonus deck or game for 24 h.** Recommended: it is clear, not pay-to-win (there is no competition against other devices), and the value is easy to explain.
  2. Unlock all bonus content for the current party (until the app is killed). Simpler, but "session" is fuzzy to users.
  3. Cosmetic themes. Low value for a party group.
  4. Skip a cooldown. Bad fit: we have no cooldowns, and inventing friction to sell it hurts UX.
  5. Extra prompts in a deck mid-game. Not allowed, because ads never appear mid-game.
- Grant the reward only in the SDK's "user earned reward" callback. If the ad closes early, grant nothing and show no error. No server-side verification is needed (local unlock; cheating only cheats yourself).

**Loading**
- Initialise the SDK after UMP finishes and `canRequestAds` is true. Preload 1 interstitial and 1 rewarded. Reload after each show or on failure, with backoff (e.g. retry at the next results screen, not in a loop).
- Ads are the only network use. If offline, `load` fails quietly, and that is the whole offline story.

---

## 6. Implementation outline (our architecture)

Shared (`commonMain`, an ads module or core):
```kotlin
interface AdService {
    fun onGameFinished()                       // counts games, no UI
    fun showAfterGameIfDue(onDone: () -> Unit) // always calls onDone (shown, skipped, failed)
    val rewardedAvailable: StateFlow<Boolean>
    fun showRewarded(onResult: (earned: Boolean) -> Unit)
    val privacyOptionsRequired: Boolean; fun showPrivacyOptions()
}
```
- Keep the frequency-cap policy (`AdPacing`: counters and clock) as **pure Kotlin in commonMain** with unit tests. Platform code only loads and shows.
- `NoOpAdService` for tests/previews. Game modules never see the service. Only navigation from results/menu and the Settings privacy row call it.
- Callbacks rather than `suspend` keep the Swift side trivial (Kotlin `suspend` bridges to Swift as completion handlers or async, which also works).

Android (`androidApp`):
- Add the Gradle deps `com.google.android.gms:play-services-ads` and `com.google.android.ump:user-messaging-platform` (pin the latest stable). Google also documents a "next-gen" GMA Android SDK [search]; check its GA status before choosing and prefer the stable classic SDK if in doubt.
- Add the manifest `com.google.android.gms.ads.APPLICATION_ID` meta-data.
- `AdMobAdService(activity)`: on start, run the UMP flow, then `MobileAds.initialize`, then preload. Use `RequestConfiguration` with `maxAdContentRating = T`. Pass it into the Compose root.

iOS (`iosApp`, no CocoaPods today, so stay that way):
- Add SPM packages: `https://github.com/googleads/swift-package-manager-google-mobile-ads.git` and Google's UMP SPM package (exact URL not verified this session: take it from the UMP iOS docs).
- In Info.plist: `GADApplicationIdentifier` and `SKAdNetworkItems`. No `NSUserTrackingUsageDescription` (D5 = no ATT).
- `final class AdMobAdService: NSObject, AdService` in Swift implements the Kotlin interface exported by the shared framework. Pass it into the Compose host, e.g. `MainViewControllerKt.MainViewController(adService: AdMobAdService(...))`. Present ads from the host `UIViewController` (the root VC).

Test IDs: use Google's public sample ad unit IDs, or register your device as a test device. Never click your own live ads. Use UMP debug geography (EEA) to test the consent form. [Sample IDs are on the per-format docs pages; not re-fetched this session.]

Effort (rough, one dev):
| Task | Days |
|---|---|
| `AdService` + `AdPacing` + tests + wiring into results/menu/Settings | 1 |
| Android impl (UMP, interstitial, rewarded, preload) | 1–1.5 |
| iOS SPM setup + Swift impl + host wiring | 1.5–2 |
| Rewarded unlock (24 h bonus content state, UI copy) | 0.5–1 |
| Device testing (EEA consent, offline, no-fill, rotation, process death) | 0.5–1 |
| Non-code: website + app-ads.txt, privacy policy, AdMob account/apps/units/messages, Data safety, privacy labels, ratings | 2–4 (plus waiting time for review/crawl) |

---

## 7. Risks and open questions

- **Invalid traffic / account ban.** AdMob disables accounts for invalid clicks, including your own and your friends' at test parties. Always use test devices. Don't encourage clicks. An individual has no appeal leverage [general knowledge, unverified]. This is the biggest practical risk.
- **Shared phone vs consent.** Consent is per device, not per person. Accept this: it is the standard model. Mention it in the privacy policy.
- **Low revenue at small scale.** Expect very little until there are thousands of daily players. Don't over-invest in mediation early.
- **Audience drift.** If store screenshots or the name look kid-oriented, Google may treat the app as child-appealing and require Families compliance [search]. Keep marketing teen/adult-party oriented if D1 = 13+.
- **No-ATT revenue hit on iOS.** The size is unknown. Measure before deciding to add the prompt.
- **Version churn.** GMA iOS minimum Xcode/iOS versions conflicted across doc versions [search]. Verify at integration time. iOS 16 minSdk is fine either way.
- **EU tax/VAT and trader-status disclosure** for ad income as an individual: confirm with a local accountant [unverified].
- **Open:** the exact UMP SPM URL, the current Families self-certified SDK list (the program is currently closed to new applicants [search]), and whether Google's 15 s close rule is still current wording.

---

## 8. Sources (all checked 2026-12-08 via web search; direct fetch blocked for google.com hosts)

- AdMob certified CMP requirement (EEA/UK/CH): https://support.google.com/admob/answer/13554116
- Ad Manager copy of the same: https://support.google.com/admanager/answer/13554116
- UMP setup / privacy options / canRequestAds: https://developers.google.com/admob/ios/privacy , https://developers.google.com/admob/android/privacy
- US states: https://support.google.com/admob/answer/9561022 , https://developers.google.com/admob/android/privacy/us-states
- Play Better Ads / unexpected interstitials: https://support.google.com/googleplay/android-developer/answer/12271244 ; https://gamedeveloper.com/business/new-guidelines-will-prohibit-google-play-devs-from-using-unexpected-advertising (secondary)
- AdMob interstitial guidance: https://support.google.com/admob/answer/6066980 ; https://developers.google.com/admob/android/interstitial
- Rewarded ads policy: https://support.google.com/admob/answer/7313578 ; https://support.google.com/admanager/answer/7496282
- Families policy / self-certified SDKs: https://support.google.com/googleplay/android-developer/answer/9893335 , /12918983 , /12955712 ; AdMob families: https://support.google.com/admob/answer/6223431
- Ad content rating / child tags: https://developers.google.com/admob/android/targeting ; https://support.google.com/admob/answer/10477886
- Play data disclosure for GMA: https://developers.google.com/admob/android/privacy/play-data-disclosure
- App Store data disclosure / privacy manifest / SKAdNetwork: https://developers.google.com/admob/ios/privacy/data-disclosure ; https://developers.google.com/admob/ios/ios14
- iOS SPM + CocoaPods deprecation (Dec 2, 2026): https://developers.google.com/admob/ios/quick-start ; https://developers.google.com/ads/blog/posts/2026/11/prepare-for-cocoapods-read-only-mode
- app-ads.txt: https://support.google.com/admob/answer/9363762 ; https://developers.google.com/admob/ios/app-ads
- App readiness / limited serving: https://support.google.com/admob/answer/10564477
- AdMob payments (€70, ~21st, SEPA): https://support.google.com/admob/answer/2772208
- AppLovin payments ($100, NET 15, Tipalti): https://support.applovin.com/en/max/max-dashboard/account/payments
- AppLovin MAX consent flow (UMP built in): https://support.applovin.com/en/max/android/overview/terms-and-privacy-policy-flow
- Unity LevelPlay account: https://docs.unity.com/en-us/grow/levelplay/platform/get-started/create-account ; approval delay anecdote: https://discussions.unity.com/t/levelplay-pending-approval-for-30-days/1720472
- Meta Audience Network bidding via AdMob: https://developers.google.com/admob/android/mediation/meta
- Apple ATT / user privacy: https://developer.apple.com/app-store/user-privacy-and-data-use/ ; Kids category 1.3: https://developer.apple.com/app-store/review/guidelines/
- KMP AdMob wrappers: https://klibs.io/project/Meet-Miyani/admob-compose-multiplatform ; https://klibs.io/project/LexiLabs-App/basic-ads
