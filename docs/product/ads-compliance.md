# Ads compliance checklist and store disclosures

**Checked: 10 December 2026.** This is an implementation record, not legal advice. Store answers below are a best-effort draft from the pinned SDKs and official disclosures; the developer remains responsible for confirming the final forms against the exact release artifact, SDK manifests and live AdMob configuration. Re-check whenever either SDK, ad feature, age rating or data practice changes.

Scope is the current Android build and the approved V1 decision: general audience age 13+, no Play Families/Apple Kids category, AdMob only, no mediation, no iOS ads yet, no ATT/IDFA, no rewarded ads in V1. `gradle/libs.versions.toml` pins Google Mobile Ads SDK **25.5.0** and UMP **4.0.0**. Android currently uses Google's public test app/unit IDs only. The official Play SDK disclosure describes the latest legacy Mobile Ads SDK and says to check back as it changes; the Android pin is 25.5.0. The official iOS disclosure currently describes GMA 13.12.0, so its categories are a planning guide only until an iOS SDK/version is chosen. Sources checked 2026-12-10: [Google Play Data safety guidance for GMA](https://developers.google.com/admob/android/privacy/play-data-disclosure), [Google App Store disclosure for GMA](https://developers.google.com/admob/ios/privacy/data-disclosure), [Google UMP Android guide](https://developers.google.com/admob/android/privacy), [Google UMP iOS guide](https://developers.google.com/admob/ios/privacy).

## #45 rules and current status

“Done in code” means evidenced in the current repository, not a legal conclusion or proof that the live AdMob configuration is correct. All links were checked 2026-12-10.

| Rule / source | Status | Code evidence or remaining work |
|---|---|---|
| Before personalised ads in EEA/UK/Switzerland, use a Google-certified CMP integrated with IAB TCF. [Google requirement](https://support.google.com/admob/answer/13554116) | Pending | Android uses UMP: [AdMobAdService.kt](../../androidApp/src/main/kotlin/app/bazilo/AdMobAdService.kt) calls `requestConsentInfoUpdate` and `loadAndShowConsentFormIfRequired`; Android UMP 4.0.0 is pinned. But the live AdMob GDPR/European regulations message and TCF configuration are not in code and are **not confirmed**. iOS CMP is absent. [Google UMP guide](https://developers.google.com/admob/android/privacy) says update consent each launch and present required forms. |
| A refusal must not block play; request ads only where UMP permits, and use eligible non-personalised/limited ads or no ads. [UMP Android](https://developers.google.com/admob/android/privacy) · [Google EU consent paths](https://support.google.com/admob/answer/9752853) | Done in code (Android path); verify serving configuration | `onConsent` returns unless `consent.canRequestAds()` in [AdMobAdService.kt](../../androidApp/src/main/kotlin/app/bazilo/AdMobAdService.kt); no-consent UI path leaves play available. Which ad mode Google actually serves after each refusal choice depends on the configured message/consent string and is **not confirmed** by repository code. |
| Let users revisit privacy choices where UMP requires it. [UMP Android guide](https://developers.google.com/admob/android/privacy) | Done in code (service hook); verify visible Settings entry | Service exposes `privacyOptionsRequired` and `showPrivacyOptions()` in [AdService.kt](../../composeApp/src/commonMain/kotlin/app/bazilo/ads/AdService.kt) and implements the UMP form in [AdMobAdService.kt](../../androidApp/src/main/kotlin/app/bazilo/AdMobAdService.kt). Confirm the Settings UI visibly renders and routes to this hook on the release build. |
| ATT is required if iOS tracking / IDFA access is used; approved V1 chooses no tracking prompt and no IDFA. [Apple tracking explanation](https://developer.apple.com/app-store/user-privacy-and-data-use/) · [App Review 5.1.2](https://developer.apple.com/app-store/review/guidelines/#data-use-and-sharing) | Not applicable to current iOS build; pending before iOS ads | No iOS ad SDK or ATT code exists. V1 decision is no ATT; it does not permit cross-app/site tracking or IDFA access. Reassess if SDK behavior or targeting changes. |
| Provide accurate app privacy disclosures covering third-party SDK behavior. [Google Play Data safety](https://support.google.com/googleplay/android-developer/answer/10787469) · [Apple App Privacy](https://developer.apple.com/help/app-store-connect/manage-app-information/manage-app-privacy/) | Pending | Use the tables below at store submission. Play form not evidenced in repo. App Store has no current iOS ad implementation, and Apple label responses cannot be finalized until an iOS archive/SDK manifest is inspected. |
| Apple privacy manifest for app and included SDKs; Apple requires manifests/signatures for listed SDKs and app privacy declarations must include third parties. [Apple SDK requirements](https://developer.apple.com/support/third-party-SDK-requirements/) · [privacy manifests](https://developer.apple.com/documentation/bundleresources/privacy-manifest-files) | Pending | No `PrivacyInfo.xcprivacy` and no iOS AdMob/UMP dependencies are present. A draft follows. Include Google’s own SDK manifest when ads ship; inspect the merged Xcode privacy report. |
| Ad content rating capped to match the app age rating. [Google targeting](https://developers.google.com/admob/android/targeting) · [Apple guideline 2.5.18](https://developer.apple.com/app-store/review/guidelines/#software-requirements) | Done in code (Android); pending account/store checks | Android sets `MAX_AD_CONTENT_RATING_T` and age-treatment false in [AdMobAdService.kt](../../androidApp/src/main/kotlin/app/bazilo/AdMobAdService.kt). Confirm AdMob account-level cap is also T and Apple inventory policy is aligned. |
| Users can report inappropriate/age-inappropriate ads; ads must not trick users or resemble controls. [Apple guideline 2.5.18](https://developer.apple.com/app-store/review/guidelines/#software-requirements) · [Play ads policy](https://support.google.com/googleplay/android-developer/answer/18265346) | Pending | No ad-reporting entry point is evidenced in current code. Verify SDK report-ad affordance and provide a clear reporting path before iOS ads ship; inspect layouts for separation from game controls. |
| Ad frequency and placement: natural break, no deceptive or control-adjacent ads. [Play ads policy](https://support.google.com/googleplay/android-developer/answer/18265346) · [Apple guideline 2.5.18](https://developer.apple.com/app-store/review/guidelines/#software-requirements) | Done in code (placement/cap); verify on device | [AdPolicy.kt](../../composeApp/src/commonMain/kotlin/app/bazilo/ads/AdPolicy.kt) limits to results exit, after launch 1, every 2 completed games and 4 minutes apart. [AdService.kt](../../composeApp/src/commonMain/kotlin/app/bazilo/ads/AdService.kt) has only full-screen interstitials (no banners). Review actual presentation and close behavior on device. |
| Respect age/audience and ad SDK restrictions for children. [Play Families](https://support.google.com/googleplay/android-developer/answer/9893335) · [Apple Kids category](https://developer.apple.com/app-store/review/guidelines/#kids-category) | Not applicable to declared V1 audience; verify classification | Decision says 13+ and not Families/Kids. [AdMobAdService.kt](../../androidApp/src/main/kotlin/app/bazilo/AdMobAdService.kt) tags child-directed and under-age-of-consent treatment false. If age targeting changes or children become a target audience, this row must be redone before ads. |
| Publish `app-ads.txt` at the developer website root and list that developer website in store listing. [AdMob setup](https://support.google.com/admob/answer/9363762) | Pending | The requested URL is planned at `https://bazilo.shadibuilds.dev/app-ads.txt`; publication and AdMob verification are not confirmed. Add the domain as Play listing **Developer contact → Website** and App Store Connect **App Information → Developer Website**. |
| Keep privacy policy accurate, accessible in-app and in store listing. [Apple 5.1.1](https://developer.apple.com/app-store/review/guidelines/#data-collection-and-storage) · [Play User Data policy](https://support.google.com/googleplay/android-developer/answer/10144311) | Pending update | Live [privacy policy](../../site/privacy.html) names Google and broad data categories but omits app launch/taps, SDK diagnostics, app-set/account identifiers, retention/deletion limits, third-party sharing, no iOS tracking, and the distinction between offline ad requests and local counters. Suggested edits are below. |
| GDPR consent must be withdrawable; GDPR consent withdrawal and ePrivacy device storage/access rules apply as relevant. [GDPR Article 7](https://eur-lex.europa.eu/eli/reg/2016/679/oj/eng/) · [ePrivacy Directive Article 5(3)](https://eur-lex.europa.eu/eli/dir/2002/58/oj/eng/) | Pending legal/configuration review | UMP has a privacy-options hook; confirm visible entry point and configured message lets a user change/refuse without losing game access. Which consent legal bases apply to each processing operation is **not confirmed** by these engineering sources; do not infer that every non-personalised request is automatically covered by legitimate interests. |
| No rewarded ads in V1; no reward disclosure/implementation required. [Google rewarded ad policy](https://support.google.com/admob/answer/7313578) | Not applicable | Decision [Ads — 2026-12-08](decisions.md#ads--2026-12-08) postpones rewarded ads until bonus content exists. Revisit before adding any rewarded format. |

## Google Play Data safety: Android release answers

These are the answers for the current Android app **with GMA 25.5.0 and UMP 4.0.0**, assuming no optional GMA reporting/testing features and no mediation. Google says GMA automatically collects and shares the four rows below for advertising, analytics and fraud prevention; TLS is used in transit. Google's disclosure does not specify per-field retention/deletion for publishers, so do not claim a deletion window. [Official GMA data disclosure](https://developers.google.com/admob/android/privacy/play-data-disclosure), checked 2026-12-10. The SDK's disclosure page changes over time: re-check at release.

| Data type (Play form) | Collected? | Shared? | Purpose | Optional? | Encrypted in transit? | Deletion |
|---|---|---|---|---|---|---|
| Approximate location (estimated from IP address) | Yes | Yes, SDK disclosure says collected and shared | Advertising, analytics, fraud prevention | No, automatic IP processing; exact IP/location handling beyond Google's stated estimate is **not confirmed** | Yes (TLS) | Retention/deletion by Google **not confirmed** in disclosure; user can request applicable rights from Google |
| App interactions (app launch, taps, video views / product interactions) | Yes | Yes | Advertising, analytics, fraud prevention | No, automatic | Yes (TLS) | Retention/deletion by Google **not confirmed** |
| Diagnostics (crash logs, launch time, hang rate, energy use) | Yes | Yes | Advertising, analytics, fraud prevention | No, automatic | Yes (TLS) | Retention/deletion by Google **not confirmed** |
| Device or other IDs (Android advertising ID, App Set ID, and applicable account identifiers) | Yes | Yes | Advertising, analytics, fraud prevention | Advertising ID collection is optional to the developer/user in the sense Google documents controls; **current manifest does not remove it**, so answer Yes for this build. App Set ID/other identifier collection is not documented as optional here. | Yes (TLS) | User can reset/delete Android Advertising ID through Android settings. Other IDs’ retention/deletion **not confirmed** by disclosure. |
| UMP consent-message state / consent signals | UMP SDK is present; separate Play data-type disclosure for UMP 4.0.0 was **not confirmed** in the official GMA disclosure | Network requests to fetch consent configuration/forms are part of the UMP flow; exact personal-data fields/sharing for pinned UMP 4.0.0 are **not confirmed** by the sources checked | Consent/privacy choices | Not confirmed | TLS details for UMP-specific data **not confirmed** by cited UMP setup guide | UMP cache reset behavior is not a user-facing deletion guarantee; retention **not confirmed** |
| Bazilo game data, roster, settings, app-launch counter | No (on-device only; not transmitted by Bazilo) | No | App functionality / local ad pacing | User-provided names/settings are optional to use corresponding features; local launch count is automatic | N/A (not transmitted by Bazilo) | Reset all local data or uninstall; see [Library.kt](../../core/src/commonMain/kotlin/app/bazilo/core/Library.kt) and [privacy policy](../../site/privacy.html). |

For Play form controls, set data collected/shared to **Yes**, declare the four automatic GMA categories, and declare purposes as above. The app itself has no account or first-party server; local-only game data does not become “collected” by the developer merely because it is stored on the device. Confirm Play Console’s exact data-type mapping and whether its then-current form asks separate “ephemeral”, account-linked, or deletion questions. [Play form guidance](https://support.google.com/googleplay/android-developer/answer/10787469), checked 2026-12-10. Mark “Contains ads” in Play Console. Do not select a Families audience for the current 13+ decision.

**UMP uncertainty:** Google's linked UMP setup guides describe consent update/form APIs, but do not provide a UMP 4.0.0 Data safety field-by-field disclosure. Do not assume it collects nothing. Before submission, inspect UMP 4.0.0 SDK Index disclosure or obtain Google’s current UMP privacy/data disclosure; update the row if it identifies additional collection or sharing.

## Apple App Privacy and future iOS manifest

No iOS ad SDK is currently linked, and the app currently uses `NoOpAdService` on iOS. Consequently App Store answers for an ads-enabled iOS build are **not applicable today**. For a future build using GMA, Apple's labels must include partner collection too. Google's current iOS disclosure describes GMA 13.12.0, not a selected Bazilo iOS version; use this only as a planning draft and repeat against the chosen SDK's bundled manifest and archive report. [Google disclosure](https://developers.google.com/admob/ios/privacy/data-disclosure), [Apple App Privacy](https://developer.apple.com/help/app-store-connect/manage-app-information/app-privacy-details/), checked 2026-12-10.

Expected App Store Connect label draft (if the SDK's own manifest confirms these data practices):

| Label data category | Collected by SDK? | Linked to user? | Used for tracking? | Purpose(s) |
|---|---|---|---|---|
| Location → Coarse Location | Yes (IP-derived coarse location may be collected) | Not confirmed by current disclosure; verify manifest | No under approved no-ATT/no-cross-app-tracking plan; re-evaluate actual SDK behavior | Third-party advertising; possibly Analytics |
| Identifiers → Device ID | Yes (advertising or app/developer-bounded ID) | Not confirmed; verify SDK manifest | No only if configured and used without cross-company linkage; otherwise tracking requires ATT and explicit opt-in | Third-party advertising, Analytics |
| Usage Data → Product Interaction | Yes (launches, taps, video views) | Not confirmed | No under approved V1 plan; verify | Third-party advertising, Analytics |
| Usage Data → Advertising Data | Yes (ads viewed) | Not confirmed | No under approved V1 plan; verify | Third-party advertising, Analytics |
| Diagnostics → Crash Data | Yes (Google describes non-user-related crash logs) | No if truly non-user related; verify implementation/manifest | No | App Functionality; SDK diagnostics |
| Diagnostics → Performance Data | Yes (launch time, hang rate, energy use) | Google says user-associated performance data can be collected | Verify manifest/linkage; do not infer | Third-party advertising, Analytics, App Functionality |

Apple defines tracking by cross-company linkage or data-broker sharing; an identifier can still be “collected” while the “used for tracking” answer is No only if the real configuration and behavior support that answer. No ATT prompt is a product decision, not an exemption if the SDK tracks. Google's “may collect” categories are not the completed app label: inspect the SDK privacy manifest and Xcode-generated privacy report before filling App Store Connect. [Apple tracking guidance](https://developer.apple.com/app-store/user-privacy-and-data-use/), checked 2026-12-10.

### `PrivacyInfo.xcprivacy` draft (documentation only)

Do **not** copy this as a final manifest without inspecting the iOS dependency tree and merged Xcode privacy report. App's own code currently uses `NSFileManager` to locate Application Support in [BaziloStores.ios.kt](../../data/src/iosMain/kotlin/app/bazilo/data/BaziloStores.ios.kt); it does not call `UserDefaults` or file-timestamp APIs in the repository search. DataStore/Okio or other linked binaries may use required-reason APIs internally: exact use is **not confirmed**. Apple requires a permitted reason for each required-reason API used by app code or a third-party SDK; the SDK should also ship its own manifest. [Apple required-reason APIs](https://developer.apple.com/documentation/technotes/tn3183-adding-required-reason-api-entries-to-your-privacy-manifest), [manifest format](https://developer.apple.com/documentation/bundleresources/privacy-manifest-files), checked 2026-12-10.

If archive inspection confirms this app target collects no data itself and uses no required-reason API directly, a minimal app manifest draft is:

```xml
<?xml version="1.0" encoding="UTF-8"?>
<!DOCTYPE plist PUBLIC "-//Apple//DTD PLIST 1.0//EN" "http://www.apple.com/DTDs/PropertyList-1.0.dtd">
<plist version="1.0">
<dict>
    <key>NSPrivacyTracking</key>
    <false/>
    <key>NSPrivacyTrackingDomains</key>
    <array/>
    <key>NSPrivacyCollectedDataTypes</key>
    <array/>
    <key>NSPrivacyAccessedAPITypes</key>
    <array/>
</dict>
</plist>
```

This empty app manifest does not replace Google SDK declarations; Xcode merges the SDK's own privacy manifest and the app must disclose SDK data in App Store Connect. If inspection finds app/KMP direct `UserDefaults` use, add `NSPrivacyAccessedAPICategoryUserDefaults` with the exact Apple-approved reason code matching the actual operation. If inspection finds direct file timestamp APIs, add `NSPrivacyAccessedAPICategoryFileTimestamp` with the exact applicable reason. Do not guess reason codes or list APIs that aren't used. Do not add ATT strings or tracking-domain declarations under the approved no-tracking plan unless implementation changes. The final manifest belongs in the iOS app target only when iOS ads ship; this PR intentionally adds no file.

## `app-ads.txt`

AdMob’s required seller line format is:

```text
google.com, pub-<YOUR_ADMOB_PUBLISHER_ID>, DIRECT, f08c47fec0942fa0
```

Replace the placeholder with the numeric publisher ID from AdMob (omit the `ca-app-pub-` prefix; retain `pub-`). The record must be plain text and served at the developer website root:

`https://bazilo.shadibuilds.dev/app-ads.txt`

The full URL is not entered in the stores. Set `https://bazilo.shadibuilds.dev/` as the **Google Play developer contact Website** and the **App Store Connect Developer Website**. AdMob discovers the file from the hostname in those store listings, so both listing fields must use the same domain. Then wait for AdMob to crawl and verify it in the account. [AdMob app-ads.txt instructions](https://support.google.com/admob/answer/9363762), checked 2026-12-10. Publisher ID and live file are not yet confirmed.

## Live privacy policy: concrete edits needed

Review target: [`site/privacy.html`](../../site/privacy.html), as served in this repository on 2026-12-10. Do not treat this list as a legal review; have the policy owner approve the final wording.

1. In “Ads”, replace the generic “device and app information” phrase with the disclosed categories: IP address/approximate location, app interactions (launches, taps, video views), diagnostics/performance (crash logs, launch time, hang rate, energy use), device/account identifiers (Advertising ID, App Set ID and applicable account IDs), and ad exposure data. Identify Google as the recipient that collects/shares data for ads, analytics and fraud prevention. Link Google’s [partner-sites explanation](https://policies.google.com/technologies/partner-sites) and SDK data disclosure.
2. Add that ad SDK requests may send data while online even when ads are not personalized, and that “offline” means the SDK cannot make a network request; Bazilo’s local app-launch counter remains on device. The current “When your device is offline, no ads load and no data is sent” is too broad as a general promise unless verified against every SDK/UMP network path.
3. Clarify that UMP also requests consent configuration and may store consent status locally; the specific UMP 4.0.0 data categories and retention are **not confirmed** by the public setup guide and should not be stated more specifically until Google disclosure is obtained.
4. Replace “you can change your choice at any time in Settings” with a conditional statement accurate to UMP's required privacy-options status, and verify Settings visibly provides the entry point when required. For EEA/UK/CH, state that refusal does not block the base game and ad serving may be limited or unavailable; do not promise a particular personalized/non-personalized result for every refusal path.
5. Add retention and deletion limits: Google SDK disclosure does not confirm publisher-specific retention/deletion periods. Say users can reset/delete their Android Advertising ID in system settings, while Google controls other ad-data retention/rights requests; do not imply “Reset all local data” deletes Google's data. Add the relevant Google privacy controls/contact path after owner verification.
6. State explicitly that Bazilo does not receive player names, teams, favorites, history, settings, saved sessions or local ad-pacing counters; these remain on-device. Current on-device text is broadly consistent, but “the only data that leaves it is what our ad provider needs” should acknowledge UMP/consent traffic and possible diagnostics/measurement.
7. Under children and platform differences, keep the 13+ / not child-directed statement aligned with Play/App Store declarations; add that iOS V1 has no ads/ATT only if that remains true at launch. Current Android tags under-age false; that does not make the product's age rating or store audience declaration by itself.
8. Revisit legal-basis text. “Non-personalised ads are based on our legitimate interest” is a legal conclusion not established by SDK documentation. Confirm the basis for each operation and whether any device storage/access requires consent before retaining that sentence.

Apple requires a policy describing collection, use, sharing, retention/deletion and how consent can be revoked; Google Play requires accurate third-party SDK disclosures. [Apple 5.1.1](https://developer.apple.com/app-store/review/guidelines/#data-collection-and-storage) · [Play Data safety](https://support.google.com/googleplay/android-developer/answer/10787469), checked 2026-12-10.

## Before real ads go live

- [ ] Approved AdMob account; Bazilo app registered and linked; complete AdMob readiness review.
- [ ] Replace public test app/unit IDs with the correct production IDs via release configuration; keep tests on Google's test IDs. Never commit account credentials.
- [ ] In AdMob Privacy & messaging, publish a Google-certified IAB TCF message for EEA/UK/CH and configure all allowed ad technology partners; verify the exact refusal/limited-ad behavior. Add US-state messaging if serving those jurisdictions.
- [ ] Test UMP with registered test devices and forced EEA/UK/CH geography; test accept, reject, close, reopen privacy options, stale consent/offline, and ensure the game remains playable.
- [ ] Verify max content rating **T** in both AdMob account settings and requests; re-check store age/audience questionnaires and Apple ad report/close affordances.
- [ ] Confirm app-ads.txt publisher ID, live HTTPS response, store website fields, and AdMob’s verified status.
- [ ] Submit the Play Data safety form and App Store privacy answers against release SDK binaries/manifests; update the policy and link it in app and both store listings.
- [ ] Confirm no real ad can show during startup, setup, gameplay, pause or private phases; check frequency cap, natural-break placement and inappropriate-ad reporting path on actual devices.
- [ ] For iOS ads, select pinned GMA/UMP versions, inspect their privacy manifests and Xcode’s merged report, verify no tracking/IDFA use, then add only evidenced app `PrivacyInfo.xcprivacy` entries. Revisit ATT if any tracking is introduced.
- [ ] Confirm AdMob account/ad request content rating T and that the ad content itself matches the declared app rating.

