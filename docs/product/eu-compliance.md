# EU publishing compliance checklist — Bazilo

> **Not legal or tax advice.** This document summarizes official EU, Google Play, Apple App Store, and Dutch public-authority rules checked on **2026-12-10** for planning purposes only. It is not a legal opinion or tax determination. Where an item is marked **Unclear** or depends on income or facts, confirm with a qualified EU/Dutch lawyer or tax adviser (*belastingadviseur*) before launch or before receiving payouts.

## App context

- **App:** Bazilo — free, ad-supported offline party-games app (Android + iOS, Kotlin Multiplatform), English-only, no accounts, no backend, no in-app purchases or subscriptions in V1 ([decisions](decisions.md), [requirements](requirements.md)).
- **Monetization:** Google AdMob full-screen interstitials between games, gated by the Google User Messaging Platform (UMP) SDK in EEA/UK/Switzerland; max ad content rating capped at `T`; no iOS ATT prompt in V1 ([ads research](../research/ads.md)).
- **Audience:** 13+ general/teen audience, not designed for children, not in Google Play Families or Apple Kids ([decisions](decisions.md), issue #49).
- **Publisher:** One individual developer based in the Netherlands, publishing as a free portfolio app using existing personal Google Play and individual Apple Developer accounts — not a registered company ([publisher accounts](../release/publisher-accounts.md)).
- **Public website:** `bazilo.shadibuilds.dev` (already hosting `site/privacy.html` and `site/support.html`; `app-ads.txt` and Terms of Service not yet added).

All external rules below were checked on **2026-12-10**. Anything not verified directly from an official source on that date is marked **not confirmed**.

---

## Verdict summary

| Area | Verdict | Current status | What the developer must do |
|---|---|---|---|
| **Google Play developer identity verification** | **Required now** | Pending owner check | Verify Play personal account status (EEA photo ID + NL proof of address ≤90 days + OTP email/phone + Android device check if new account). No D-U-N-S needed. |
| **Google Play closed test (new personal accounts)** | **Required now** *(if account created after 13 Nov 2023)* | Pending account-date check | Check Play account creation date. If created after **13 Nov 2023**, plan a closed test with **≥12 opted-in testers for ≥14 consecutive days** before production access. |
| **EU DSA trader status (Google Play & App Store)** | **Unclear** *(likely trader if ad-monetized)* | Undecided | Decide with legal advice whether Bazilo is a **trader** (due to AdMob revenue) or **non-trader** (only safe if truly non-commercial hobby — consider removing ads if privacy of home address is critical). Must declare on Google Play by **1 Feb 2027** and on Apple before EU distribution. |
| **Home address privacy under DSA** | **Required before release** *(if trader)* | Not set up | On **Apple**, set up an alternate address or P.O. Box with proof (receipt/bill) plus dedicated display phone & email. On **Google Play** personal accounts, P.O. boxes are **not** allowed and the verified Payments profile address displays worldwide from **1 Mar 2027** — evaluate options in §1.3 before declaring. |
| **GDPR & ePrivacy ad consent (UMP)** | **Required before release** | Android wired (test IDs); iOS & AdMob console pending | Publish GDPR message in AdMob Privacy & messaging, wire UMP on iOS, keep `Settings → Privacy options` working, and verify consent flow in EEA debug geography. |
| **Privacy policy (`site/privacy.html`)** | **Required before release** | Draft live; minor GDPR Art. 13 gaps found | Review and update `site/privacy.html` (under #44/#48): review non-personalised ads legal basis vs ePrivacy Art. 5(3), add third-country transfer info (Art. 13(1)(f)), explicit retention criteria (Art. 13(2)(a)), data portability (Art. 13(2)(b)), and non-retroactivity of withdrawal (Art. 13(2)(c)). |
| **Ad provider data protection terms (AdMob)** | **Required before release** | Pending AdMob account setup | Accept AdMob Terms (which incorporate Google's Controller-Controller Data Protection Terms + SCCs) and save dated confirmation privately. |
| **GDPR Art. 30 Records of Processing (RoPA)** | **Required before release** | Not created | Create a 1-page private electronic record covering AdMob SDK processing and support emails (continuous ad serving is "not occasional", so the <250-employee exemption likely does not apply). |
| **GDPR Art. 8 digital age of consent (13+ vs 16 in NL)** | **Unclear** | 13+ chosen; NL GDPR age is 16 | Confirm with legal advice how 13+ store targeting interacts with GDPR Art. 8's 16-year consent threshold in NL (and 8 other EU states) for personalised ads. Keep store listing and artwork strictly non-child-directed. |
| **EU consumer law & Terms of Service** | **Required before release** *(if trader)* | No Terms of Service page yet | Clearly state "free with ads" on store listings; avoid misleading claims; publish a simple **Terms of Service** URL if declaring trader status on Google Play. |
| **Trademark / brand clearance (#7)** | **Required before release** *(open desk-check items)* | Low risk ([brand clearance](brand-clearance.md)) | Optionally re-run blocked TMview/WIPO searches and have a lawyer review `bàzilo` (UK/Slovenia) and `bzlo.ir` before commercial launch. |
| **Dutch KvK registration & tax (IB / VAT / KOR)** | **Unclear** *(income-dependent)* | Not registered | Not required for a hobby/portfolio app earning €0 or negligible amounts. Confirm with a Dutch *belastingadviseur* before receiving AdMob payouts (especially Box 1 reporting and Google Ireland B2B reverse-charge VAT / ICP rules). |
| **European Accessibility Act (EAA)** | **Not applicable** | Out of scope for V1 | Record conclusion (§5). Revisit only if Bazilo adds e-commerce/IAP *and* ceases to be a microenterprise. |
| **Google Play Families / Apple Kids** | **Not applicable** | Targeting 13+ | Maintain 13+ targeting and teen/adult store presentation so neither store reclassifies Bazilo as child-directed. |
| **EU 14-day withdrawal right (paid digital content)** | **Not applicable** | Free app, no IAP/subscriptions | Revisit only if paid content, subscriptions, or paid "remove ads" are added later. |

---

## 1. EU Digital Services Act (DSA) "trader status"

**Sources checked (2026-12-10):**
- [Regulation (EU) 2022/2065 (Digital Services Act), Articles 3(f), 30 and 31](https://eur-lex.europa.eu/eli/reg/2022/2065/oj/eng)
- [European Commission Notice — Guidance on the Unfair Commercial Practices Directive (OJ C 526/2021, Section 2.2 "Concept of Trader")](https://eur-lex.europa.eu/legal-content/EN/TXT/HTML/?uri=OJ%3AC%3A2021%3A526%3AFULL)
- [Google Play Console Help — Trader status declaration](https://support.google.com/googleplay/android-developer/answer/17594752?hl=en)
- [Google Play Console Help — Required information to create a Play Console developer account](https://support.google.com/googleplay/android-developer/answer/13628312?hl=en)
- [Google Play Console Help — View and manage your developer account information](https://support.google.com/googleplay/android-developer/answer/13634081?hl=en-GB)
- [Google Play Console Help — Resolve payments profile setup issues](https://support.google.com/googleplay/android-developer/answer/7160669?hl=en)
- [Google Play Console Help — Required documents by country and region (Netherlands)](https://support.google.com/googleplay/android-developer/answer/15633622?co=GENIE.CountryCode%3DNL&hl=en)
- [Apple App Store Connect Help — Manage European Union Digital Services Act trader requirements](https://developer.apple.com/help/app-store-connect/manage-compliance-information/manage-european-union-digital-services-act-trader-requirements/)

### 1.1 Is an individual with a free, ad-supported app a "trader"?

Under DSA Article 3(f), a **trader** is *"any natural person, or any legal person irrespective of whether privately or publicly owned, who is acting, including through any person acting in his or her name or on his or her behalf, for purposes relating to his or her trade, business, craft or profession."*

Neither Google nor Apple decides your status for you — both require a self-assessment and cite European Commission guidance factors:
- **Profit-seeking motive / revenue:** Both Google Play and Apple explicitly list **"ad-sponsored apps"** as an example of earning or intending to earn revenue on a regular or commercial basis.
- **Commercial practices:** Advertising or promoting products/services to consumers.
- **Volume, business setup, and legal/VAT status:** Consistent activity, managing publishing as a business, or holding a business/VAT/D-U-N-S registration.
- **Hobbyist contrast:** Both stores state that if you act outside your trade, business, craft, or profession — e.g. a hobbyist who built an app with no intention of commercialising it — you are unlikely to be a trader.

**What this means for Bazilo (Verdict: Unclear — lean trader if ads stay):**
- Even as a solo individual without a registered company, **including Google AdMob ads to generate revenue creates a strong risk that regulators or the stores view Bazilo as a trader**.
- Under the EU Unfair Commercial Practices Directive (Directive 2005/29/EC) and UK DMCCA, falsely claiming non-trader status is strictly prohibited. Google Play explicitly states that misrepresenting trader status violates DDA Section 11.4 and may lead to **global account suspension or termination** under DDA Section 10.3(a), and that Google may challenge a non-trader declaration if it detects commercial activity.
- Both stores allow setting trader status **per app** (after declaring at account level).
- **Decision for the developer:**
  1. **If Bazilo ships with AdMob ads:** consult an EU/Dutch lawyer before declaring non-trader; the conservative default is **trader**, which triggers public contact disclosures below.
  2. **If protecting your home address matters more than small early ad revenue:** shipping V1 as a genuinely **free, ad-free portfolio app** (no monetization at all) makes a **non-trader** hobbyist self-assessment substantially stronger (still confirm with a lawyer; note that EU/UK users will see a non-trader consumer-rights notice).

### 1.2 What gets shown PUBLICLY if declared a trader (vs non-trader)?

| Platform | Deadlines & scope | Publicly shown if **Trader** (individual/personal account) | Publicly shown if **Non-trader** |
|---|---|---|---|
| **Google Play** | All active accounts worldwide must declare by **1 February 2027** (even if not distributing in EEA/UK — if you do not distribute in EEA/UK you may declare non-trader). Failure triggers app update blocks and global removal. Public display changes take effect **1 March 2027**. | Starting **1 March 2027**, shown to **users worldwide** (not just EEA/UK):<br>• Legal name<br>• **Full legal address** (pulled from linked Google Payments profile)<br>• **Verified public phone number** (required for personal traders, OTP-verified)<br>• **Verified developer email address**<br>• **Link to app Terms of Service** (Google states traders will be asked to supply a Terms of Service link per app)<br>• Self-certification of EU/local law compliance<br><br>Additionally, **EEA and UK users** see trader status / consumer-protection info. *(Note: D-U-N-S is only shown for organizations.)* | Legal name, country (not full address unless monetizing via Play Billing), and verified developer email. **EEA and UK users** see a notice that consumer protection laws do not apply to contracts with the developer. |
| **Apple App Store** | **Required now** before distributing any app on the App Store in any of the **27 EU territories** (declaration is still requested even if not distributing in the EU). | Shown on **EU App Store product pages** (27 EU territories):<br>• Seller legal name (from individual Developer Program enrollment)<br>• **Address or P.O. Box** (entered separately for DSA display; does not alter Apple membership info)<br>• **Verified phone number** (2FA or manual verification)<br>• **Verified email address** (2FA)<br>• Optional **Labels and Markings URL**<br><br>Also requires payment account details in App Store Connect (if not entered) and EU-law compliance certification. | Seller legal name (personal legal name). No trader address/phone/email published. **EU users** see a notice that EU consumer protection rights do not apply to contracts with the developer. |

### 1.3 Protecting a home address: exact store rules and options

This is the sharpest practical constraint for a solo individual in the Netherlands:

- **Apple App Store (individual trader) — P.O. Box explicitly allowed:**
  - Apple's official DSA Help page explicitly states that individuals may enter an **"Address or P.O. Box"** for display on EU product pages, separate from their Apple Developer Program membership address.
  - If you display an alternate address such as a P.O. Box, Apple requires uploading a **current document associating you with that alternate address (for example, a receipt or bill)** in addition to verifying your business/identity document.
  - Display email and phone are entered separately for DSA display and verified via 2FA (or manual verification if the phone cannot receive 2FA codes), so you can use a dedicated support email and a dedicated prepaid/VoIP business phone number.

- **Google Play (personal trader) — much stricter, P.O. boxes NOT allowed:**
  - Google Play pulls the displayed legal address **directly from the linked Google Payments profile** (`answer/13628312`, `answer/13634081`). Google Play Console Help does **not** document a separate display-only trader address field for personal accounts.
  - Google's Payments profile setup help (`answer/7160669`) explicitly states: *"Currently, Google lets merchants use only a physical address in their payments profile. We don't allow merchants to use PO boxes as their business address."*
  - For Netherlands personal verification (`answer/15633622`), the address on the Payments profile must **match exactly** an accepted proof-of-address document issued within the last **90 days** (utility bill, insurance statement, or bank/credit card statement; Dutch government photo IDs do not list an address).
  - **Virtual office / commercial business address services on a Google Play personal account:** **not confirmed** as officially supported in Google Play Help documentation. In Google Play Developer Community threads (unverified community guidance, not binding Google policy), Product Experts state that verification passes only if you hold accepted official proof-of-address documentation (such as bank statements or utility bills) in your legal name at that physical street address. Do not assume a mail-forwarding service will pass Google verification without first confirming you can obtain matching bank/utility documentation at that address.
  - **Public phone & email on Google Play:** You can and should use a **dedicated developer email** (e.g. a dedicated mailbox on `bazilo.shadibuilds.dev`, separate from your personal Gmail) and a **dedicated public phone number** (e.g. a separate prepaid SIM or VoIP number able to receive SMS/voice OTP codes) so your personal phone number is not published.

- **Practical privacy options for the developer to weigh:**
  1. **Use Apple's P.O. Box / alternate-address route on iOS**, plus dedicated email and dedicated phone number on both stores.
  2. **For Google Play (if declaring trader):**
     - *Option A:* Accept that your verified physical address will be displayed worldwide from **1 March 2027** (only acceptable if you are comfortable publishing your home address — generally not recommended).
     - *Option B:* Rent a legitimate physical office/coworking space where you can register a business and receive matching bank/utility proof of address (and, if registering a business entity eligible for a Google Play **Organization** account + D-U-N-S, publish the business address instead of your home address — note this adds recurring rent and administrative overhead, disproportionate for a free portfolio app).
     - *Option C:* Publish Bazilo V1 **without ads** (strictly free, non-commercial portfolio app) and — after legal confirmation — declare **non-trader**, avoiding public address and phone disclosure altogether.
     - *Option D:* Distribute on Google Play only outside the EEA/UK and declare non-trader (Google explicitly allows non-trader if you do not distribute in EEA/UK, though this excludes the developer's own home market).
  3. **Dutch KVK address shielding note:** If you later register a Dutch *eenmanszaak*, KVK allows shielding (*afschermen*) your visiting/home address in the Dutch Commercial Register (*Handelsregister*) provided you supply a separate public postal address (Postbus or virtual office contract) ([KVK address shielding](https://www.kvk.nl/over-het-handelsregister/afschermen-van-je-bezoekadres-wat-is-mogelijk/), checked 2026-12-10). However, shielding in KVK **does not** replace Google Play's physical Payments-profile address requirement.

---

## 2. Google Play developer account verification and closed testing (individuals)

**Sources checked (2026-12-10):**
- [Google Play Console Help — Verify your developer identity information](https://support.google.com/googleplay/android-developer/answer/10841920?hl=en)
- [Google Play Console Help — Required information to create a Play Console developer account](https://support.google.com/googleplay/android-developer/answer/13628312?hl=en)
- [Google Play Console Help — Required documents by country and region (Netherlands)](https://support.google.com/googleplay/android-developer/answer/15633622?co=GENIE.CountryCode%3DNL&hl=en)
- [Google Play Console Help — App testing requirements for new personal developer accounts](https://support.google.com/googleplay/android-developer/answer/14151465?hl=en)

### 2.1 Personal account verification (Netherlands)

- **D-U-N-S number:** **Not required** for personal developer accounts. D-U-N-S is only required for organization accounts (except recognized government organizations/agencies).
- **Government photo ID (Netherlands individual):** Valid (unexpired), full-color, clear, well-lit image (not a photocopy) of one of the following EEA or Swiss documents:
  - Passport
  - National ID card
  - Driver's license
  - Residence permit
- **Proof of address (Netherlands individual):** Must show your **exact full name** and **exact complete address** matching your linked Google Payments profile, and must be **issued within the last 90 days**. Accepted documents:
  - Utility bill (electricity, water, gas, internet, or cable TV)
  - Insurance statement (home insurance, health insurance, etc.)
  - Credit card or bank statement
  - *(Government-issued photo ID with address is listed globally, but Dutch passports, ID cards, and driver's licenses do not print an address, so use a bank statement, utility bill, or insurance statement.)*
- **OTP verification:** Contact email and contact phone (internal, for Google) and public developer email (and public phone if declaring trader) must be verified by 6-digit OTP code and kept operational.
- **Android device verification:** New personal accounts must verify access to a real Android mobile device using the **Play Console mobile app** before making an app available (and as a prerequisite before phone number verification).

**What the developer must do:** Check Play Console → Home / Account details for any pending verification tasks or deadlines on the existing personal account, and complete them before app submission.

### 2.2 New personal account closed testing rule

- **Who it applies to:** Personal Google Play developer accounts created **after 13 November 2023**.
- **Current requirement (verified 2026-12-10):** Before Production access is unlocked, you must run a **closed test** with:
  - **At least 12 testers**
  - Opted in **continuously for at least 14 consecutive days** immediately preceding your application for production access.
- **Key details:**
  - If a tester opts out before 14 days, they do not count; opting back in restarts their 14-day consecutive clock.
  - Recruit a buffer (e.g. 15–20 real testers who actively open and test the app), because Google explicitly notes that **insufficient tester engagement** can result in being asked to run additional testing.
  - After meeting the 12-tester / 14-day threshold, you must apply for production access on the Play Console Dashboard and answer questions about your app design, testing process, and production readiness.
- **What the developer must do:** Check the creation date of the existing personal Play account. If created **on or before 13 November 2023**, this gate does not apply; if created **after 13 November 2023**, build the 14-day closed test into the M08 release schedule (tracked under #20 and #47).

---

## 3. GDPR and ePrivacy for ads (Google AdMob + Google UMP)

**Sources checked (2026-12-10):**
- [Regulation (EU) 2016/679 (GDPR), Articles 6, 7, 13 and 30](https://eur-lex.europa.eu/legal-content/EN/TXT/?uri=CELEX:32016R0679)
- [Directive 2002/58/EC (ePrivacy Directive, as amended by Directive 2009/136/EC), Article 5(3)](https://eur-lex.europa.eu/LexUriServ/LexUriServ.do?uri=CONSLEG%3A2002L0058%3A20091219%3AEN%3APDF)
- [Google — EU user consent policy](https://www.google.com/about/company/user-consent-policy/)
- [Google — Help with the EU user consent policy](https://www.google.com/about/company/user-consent-policy-help/)
- [Google AdMob Help — Google consent management requirements for serving ads in the EEA, the UK, and Switzerland](https://support.google.com/admob/answer/13554116?hl=en)
- [Google AdMob Help — About European regulations messages](https://support.google.com/admob/answer/10114014?hl=en)
- [Google AdMob Help — Tools to help publishers comply with the GDPR](https://support.google.com/admob/answer/7666366?hl=en)
- [Google Business Data Responsibility — GDPR Requirements for Businesses](https://business.safety.google/gdpr/)
- [Google Controller-Controller Data Protection Terms](https://business.safety.google/controllerterms/)
- [Google Ads Controller-Controller Data Protection Terms: SCCs](https://business.safety.google/adscontrollerterms/sccs/)

### 3.1 ePrivacy Art. 5(3) & GDPR consent via Google UMP

- **ePrivacy Directive Art. 5(3):** Storing information on, or accessing information stored in, a user's device (such as mobile advertising IDs, cookies, or local ad storage) requires **prior informed consent** unless strictly necessary to transmit a communication or provide an explicitly requested service. **Non-personalised ads that store/access device information (e.g. for frequency capping or ad measurement) are not exempt** from ePrivacy consent.
- **GDPR Art. 6(1)(a) & Art. 7:** Personalised advertising requires freely given, specific, informed, unambiguous consent, with proof of consent retained and withdrawal as easy as giving consent. Refusing consent must not block gameplay (Bazilo already complies: play continues offline or with non-personalised/limited ads).
- **Google EU User Consent Policy & certified CMP:**
  - Since **16 January 2024** (EEA and UK) and **31 July 2024** (Switzerland), AdMob requires a **Google-certified CMP integrated with IAB TCF** to serve personalised ads.
  - **Google UMP SDK** is certified and handles the TCF consent string, consent record storage, and `PrivacyOptionsRequirementStatus` revocation entry point.
  - **August 2026 Google IP-address update:** Google's EU User Consent Policy Help states that beginning in **August 2026**, Google launched IP-based ads measurement and ads personalisation in the EEA, UK, and Switzerland, registering for TCF Feature 3 (*"Identify devices based on information transmitted automatically"*), and reminds publishers to prominently link to Google's disclosure page on how Google processes end-user data.
- **Current Bazilo status:** Android (`androidApp/.../AdMobAdService.kt`) already invokes UMP `requestConsentInfoUpdate`, checks `canRequestAds()`, exposes `Settings → Privacy options`, and sets `MAX_AD_CONTENT_RATING_T` (currently using Google test IDs). iOS UMP + AdMob integration and publishing the live GDPR message in the AdMob console are still pending.

### 3.2 Privacy policy audit (`site/privacy.html`) against GDPR Art. 13

Checked against `site/privacy.html` (last updated 10 December 2026) and `site/support.html`:

| GDPR Art. 13 / Google requirement | Status in `site/privacy.html` | Action needed (under #44 / #48) |
|---|---|---|
| Controller identity & contact (Art. 13(1)(a)) | Present: publisher and controller `Farhad Razaghi` (holder of both store accounts), maker `Shadi Abedinpour`, contact `shadi.abedinpour7@gmail.com` | Consider switching to a dedicated privacy/support mailbox before launch. |
| Purposes & legal basis (Art. 13(1)(c)–(d)) | Present, **with one nuance** | Line 40 states *"Non-personalised ads are based on our legitimate interest in funding a free app."* Clarify that device storage/access for ads in the EEA/UK/CH relies on ePrivacy consent gathered via Google UMP (and limited ads where consent is refused), or confirm exact wording with a lawyer. |
| Recipients / ad partners & Google link (Art. 13(1)(e), Google EU UCP) | Present (names Google AdMob, mentions IP address, links `policies.google.com/technologies/partner-sites`) | Also ensure the live UMP GDPR message lists all enabled ad technology providers; verify after AdMob setup. |
| Third-country data transfers & safeguards (Art. 13(1)(f)) | **Missing** | Add a short paragraph noting that Google may process ad data outside the EEA (e.g. in the US) using safeguards such as Standard Contractual Clauses (linking Google's privacy/partner-sites page). |
| Retention period / criteria (Art. 13(2)(a)) | **Partially missing** | Explicitly state retention criteria: local data stays on-device until the user resets it or uninstalls; ad data retention is governed by Google's policies. |
| Data subject rights & complaint right (Art. 13(2)(b)–(d)) | Mostly present | Add explicit mention of the **right to data portability** (Art. 13(2)(b)) and note that withdrawing consent does **not** affect the lawfulness of processing prior to withdrawal (Art. 13(2)(c)). |
| Right to withdraw consent easily (Art. 7(3)) | Present (`Settings → Privacy options`) | Verify the Settings link is live on both Android and iOS before submission. |

### 3.3 Data protection terms with Google AdMob

- Under Google's published GDPR architecture (`business.safety.google/gdpr/`, `support.google.com/admob/answer/7666366`), for **Google AdMob** both the publisher and Google (**Google Ireland Limited** for EEA personal data) operate as **independent data controllers** under the **Google Controller-Controller Data Protection Terms** (which include Controller-to-Controller Standard Contractual Clauses for third-country transfers).
- Google operates as a **data processor** (under separate processor terms) only for specific optional AdMob processor features.
- **What the developer must do:** Accept the AdMob Terms of Service (incorporating the Controller-Controller Data Protection Terms) when creating the live AdMob account, check whether any processor features are enabled, and save a dated copy/confirmation privately (outside Git).

### 3.4 Records of Processing Activities (GDPR Art. 30)

- GDPR Article 30(1) requires controllers to maintain a written (including electronic) Record of Processing Activities (RoPA) and provide it to a supervisory authority on request.
- Although Article 30(5) exempts organizations with **fewer than 250 employees**, that exemption does **not** apply when processing is **not occasional**. Serving AdMob ads to every online user across sessions is continuous ("not occasional").
- **What the developer must do:** Maintain a brief private electronic RoPA document (1 page, stored outside Git) listing: controller details, processing activities (1. AdMob SDK ad serving/measurement & UMP consent; 2. Support/privacy emails), purposes, data categories, recipients (Google Ireland Ltd / Google LLC), transfer safeguards (SCCs), retention criteria, and security measures.

---

## 4. Age and child protection (13+ audience)

**Sources checked (2026-12-10):**
- [Regulation (EU) 2016/679 (GDPR), Article 8](https://eur-lex.europa.eu/legal-content/EN/TXT/?uri=CELEX:32016R0679)
- [European Commission — Are there any specific safeguards for data about children?](https://commission.europa.eu/law/law-topic/data-protection/information-business-and-organisations/legal-grounds-processing-data/are-there-any-specific-safeguards-data-about-children_en)
- [European Commission study on GDPR implementation (age of consent by Member State)](https://commission.europa.eu/document/download/837d04b9-7e71-4534-8eaa-599902ea28dc_en?filename=)
- [Autoriteit Persoonsgegevens (Dutch DPA) — Legal basis of consent (Consent and children)](https://www.autoriteitpersoonsgegevens.nl/en/themes/basic-gdpr/gdpr-basics/legal-basis-of-consent)

- **Bazilo's current decision ([decisions](decisions.md), issue #49):** Target audience is **13+** (general/teen, not designed for children), not enrolled in Google Play Families or Apple's Kids category; AdMob configured with `MAX_AD_CONTENT_RATING_T`, `TAG_FOR_CHILD_DIRECTED_TREATMENT_FALSE`, and `TAG_FOR_UNDER_AGE_OF_CONSENT_FALSE`.
- **GDPR Article 8 nuance (Verdict: Unclear — confirm with legal advice):**
  - GDPR Article 8(1) sets the default age of digital consent for information society services offered directly to a child at **16 years**. Member States may lower it to as low as **13 years**.
  - According to the European Commission's overview and the Dutch Data Protection Authority (*Autoriteit Persoonsgegevens*), the **Netherlands** (as well as Germany, Croatia, Hungary, Ireland, Luxembourg, Poland, Romania, and Slovakia) kept the threshold at **16 years**. *(Other Member States' current national thresholds: 13–15, individual country changes after 2020 not individually re-confirmed here.)*
  - In the Netherlands, children **under 16** cannot validly consent to online personal-data processing (such as personalised advertising) on their own — verifiable parental consent is required (while children **12+** may withdraw consent themselves).
  - **Practical tension for Bazilo:** Declaring **13+** satisfies Google Play's under-13 boundary (avoiding Play Families), **but** in 16-year Member States including the Netherlands, 13–15-year-olds cannot give valid GDPR consent for personalised ads without parental authorisation if the app is treated as offered directly to them. Because Bazilo has no accounts and no age gate, ask a lawyer whether keeping **13+** (as a general audience app not offered specifically to children) is acceptable, or whether the privacy policy/store guidance should specify **16+** for personalised-ad consent in the EEA (or add a neutral age check / serve non-personalised ads only).
- **Google Play Families & Apple Kids (Verdict: Not applicable):** Neither program applies as long as Bazilo targets 13+ and store metadata, icon, screenshots, and game descriptions do **not** appear targeted at children under 13. (See `docs/product/age-rating.md` under #49 for full store questionnaire details.)

---

## 5. European Accessibility Act (EAA) applicability

**Sources checked (2026-12-10):**
- [Directive (EU) 2019/882 (European Accessibility Act), Articles 2, 3 and 4](https://eur-lex.europa.eu/eli/dir/2019/882/oj/eng)
- [EUR-Lex Summary — Accessibility of products and services](https://eur-lex.europa.eu/legal-content/EN/TXT/?uri=legissum%3A4403933)

The European Accessibility Act applies to listed products and services provided to consumers after **28 June 2025**.

**Conclusion for Bazilo V1: Not applicable**, on **two independent legal grounds**:
1. **Out of service scope (Article 2(2)):** Covered consumer services are strictly enumerated: electronic communications, access to audiovisual media services, specified passenger transport services, consumer banking, e-books and dedicated e-book software (Article 3(41) limits "dedicated software" to e-book reading/navigation software), and **e-commerce services** (Article 3(30): services provided at a distance by electronic means with a view to concluding a consumer contract, i.e. online sales). A free offline party-games app with no in-app purchases, subscriptions, or online shop does not fall into any Article 2(2) category.
2. **Microenterprise exemption for services (Article 4(5) & Article 3(23)):** Even for services within scope, Article 4(5) explicitly exempts **microenterprises** — enterprises employing **fewer than 10 persons** and having an **annual turnover or annual balance sheet total not exceeding EUR 2 million** — from complying with the accessibility requirements in Article 4(3) and all related compliance obligations. One individual developer clearly sits below this threshold (and if acting outside an enterprise, is not an economic operator under the Directive).

**Voluntary commitment & revisit trigger:** Bazilo still voluntarily builds accessible UI (contrast, 48 dp touch targets, screen-reader labels, reduced motion, non-color cues per [requirements](requirements.md)). Re-assess EAA compliance only if Bazilo adds in-app purchases/e-commerce **and** grows beyond microenterprise size.

---

## 6. EU consumer law basics for free apps

**Sources checked (2026-12-10):**
- [Directive 2005/29/EC (Unfair Commercial Practices Directive, consolidated), Articles 5–7](https://eur-lex.europa.eu/legal-content/EN/TXT/?uri=CELEX:32005L0029)
- [Directive 2011/83/EU (Consumer Rights Directive, consolidated as amended by Directive (EU) 2019/2161), Articles 3(1a), 9 and 16(m)](https://eur-lex.europa.eu/legal-content/EN/TXT/?uri=CELEX:32011L0083)
- [Directive (EU) 2019/770 (Digital Content and Digital Services Directive), Article 3(1), Article 3(8) and Recital 25](https://eur-lex.europa.eu/eli/dir/2019/770/oj/eng)

These B2C rules apply if you act as a **trader** (if declared non-trader, the stores notify EU consumers that EU consumer protection laws do not apply).

- **Clear, non-misleading store claims (UCPD Articles 5–7):**
  - State clearly that Bazilo is **free with ads** (declare "Contains ads" on Google Play and mention ad support plainly in descriptions/website).
  - Do not make misleading claims or omit material info (e.g. accurately state English-only, offline play, no online multiplayer, and exact V1 game lineup).
  - Never falsely claim non-trader status.
- **Free apps funded by personal data vs ads (Directive 2019/770 & Directive 2011/83/EU):**
  - Both Directives extend beyond paid apps to contracts where a consumer provides **personal data** that is not processed exclusively to supply the digital service or meet legal obligations (Directive 2019/770 Art. 3(1); Directive 2011/83/EU Art. 3(1a)).
  - **Nuance for ad-supported free apps:** Directive 2019/770 **Recital 25** explicitly states that the Directive should *not* apply where a consumer, without concluding a contract, is exposed to advertisements exclusively to gain access to digital content or where only device metadata is collected — unless national law treats it as a contract. In all cases, GDPR and ePrivacy prevail over consumer contract rules on personal data (Art. 3(8)).
  - **Practical takeaway:** Keep the app functioning as described ("conformity"), provide clear support contact (`site/support.html`), and let users reset local data or withdraw ad consent freely.
- **Right of withdrawal (CRD Articles 9 & 16(m)):** **Not applicable to V1** (no paid app price, no IAP, no subscriptions). If paid content or "remove ads" IAP is added later, the 14-day withdrawal right and Article 16(m) immediate-performance waiver (prior express consent + acknowledgement + confirmation, handled largely through Play/Apple checkout disclosures) will apply.
- **Terms of Service page:** Google Play's trader requirements (`answer/17594752`) state that traders will be asked to provide a link to **Terms of Service** for each app. Bazilo does not currently have a Terms of Service page on `bazilo.shadibuilds.dev` — draft and publish one before release if declaring trader status on Google Play.

---

## 7. Trademark and brand clearance (#7)

- Desk check completed on **2026-12-10**: [docs/product/brand-clearance.md](brand-clearance.md).
- **Summary:** Verdict is **low risk** to keep the name Bazilo in EU/Benelux (0 live hits for Bazilo and close spellings on BOIP, EUIPO, and USPTO; no store app named Bazilo on Play NL or App Store NL/BE/US/GB).
- **Open items before commercial launch:** TMview and WIPO could not be searched (WAF/CAPTCHA); live third-party uses `bàzilo` (UK/Slovenia holiday-let software) and `bzlo.ir` (Iranian Android console-game site) should be reviewed by a lawyer if commercializing, and optional Benelux (BOIP, €352 for 3 classes) or EU (EUIPO, €1,050 for 3 classes) trademark filing can be considered.

---

## 8. Dutch specifics (KvK, income tax, VAT and KOR)

**Sources checked (2026-12-10):**
- [KVK — When do you have a business? (entrepreneur criteria)](https://www.kvk.nl/en/starting/do-you-need-to-register-your-business-with-kvk/)
- [KVK — Frequently asked questions on starting a business (hobby income)](https://www.kvk.nl/en/help-and-contact/starting-a-business/)
- [KVK — Affiliate marketing & publishers](https://www.kvk.nl/en/marketing/affiliate-marketing-explained/)
- [KVK — Shielding your visiting address (*afschermen bezoekadres*)](https://www.kvk.nl/over-het-handelsregister/afschermen-van-je-bezoekadres-wat-is-mogelijk/)
- [Belastingdienst — Inkomsten uit overig werk (2026)](https://www.belastingdienst.nl/wps/wcm/connect/fisin/fisin2026/inkomsten_uit_overig_werk)
- [Belastingdienst — Ondernemer voor de btw](https://www.belastingdienst.nl/wps/wcm/connect/bldcontentnl/belastingdienst/zakelijk/btw/hoe_werkt_de_btw/voor_wie_geldt_de_btw/ondernemer)
- [Belastingdienst — Voorwaarden voor deelname aan de kleineondernemersregeling (KOR)](https://www.belastingdienst.nl/wps/wcm/connect/nl/btw/content/kor-voorwaarden)
- [Belastingdienst — Kleineondernemersregeling (KOR)](https://www.belastingdienst.nl/wps/wcm/connect/bldcontentnl/belastingdienst/zakelijk/btw/hoe_werkt_de_btw/kleineondernemersregeling/kleineondernemersregeling)
- [Belastingdienst — Toelichting bij de aangifte omzetbelasting (opgaaf ICP)](https://download.belastingdienst.nl/belastingdienst/docs/toelichting_bij_btw_aangifte_ob0731t52fd.pdf)
- [KVK — Kleineondernemersregeling (KOR): voordelen, nadelen en voorwaarden](https://www.kvk.nl/geldzaken/kleineondernemersregeling-gebruiken/)

> **Important:** Dutch business registration (KvK), income tax (*inkomstenbelasting*), and VAT (*btw*) use **three separate legal tests**. Passing or failing one does not automatically decide the others. **Confirm your exact situation with a Dutch tax adviser (*belastingadviseur*) or KVK Advice Team before receiving ad payouts.**

### 8.1 KvK registration — hobby/portfolio app vs business

KVK requires registration under the *Handelsregisterwet* when **all three** criteria are met:
1. You supply products or services independently (or are preparing to do so).
2. You charge more than a symbolic amount / earn a commercial income (not a hobby that costs money or yields very little despite significant time spent).
3. You regularly supply to people other than just family and friends.

- **Hobby / portfolio app with €0 or tiny ad income:** KVK explicitly states that if you earn little or no income from a hobby (or spend lots of time earning very little), it is **not** a business and you do **not** have to register (in fact, KVK will not issue a KVK number if you do not meet the criteria).
- **When ad income turns it into a business:** There is **no fixed euro cutoff** in KVK rules. Once the app earns regular, more-than-symbolic ad revenue on an ongoing commercial basis, KVK's online-publisher guidance treats you as a publisher who must register (e.g. as an *eenmanszaak*; one-time KVK registration fee and appointment details are tracked in [publisher accounts](../release/publisher-accounts.md)).

### 8.2 Income tax (*inkomstenbelasting* — Box 1)

- **Depends on whether there is a real source of income:**
  - Belastingdienst states that purely hobby or family-sphere activities (e.g. covering expenses with no realistic profit expectation) do **not** need to be declared.
  - However, if you earn net income from an app without being an income-tax entrepreneur (*ondernemer voor de inkomstenbelasting*), Belastingdienst explicitly lists *"werkzaamheden via internet, bijvoorbeeld opbrengsten uit apps"* (income from apps) under **inkomsten uit overig werk** (*resultaat uit overig werk*, Box 1 — subject to income tax and income-dependent Zvw contribution, after deducting allowable costs).
  - If activity grows into a full business meeting Belastingdienst's entrepreneur criteria, profits shift to *winst uit onderneming*.

### 8.3 VAT (*btw*), €2,200 threshold, KOR, and Google Ireland cross-border trap

- **VAT entrepreneur (*ondernemer voor de btw*):** Belastingdienst evaluates whether you independently perform activities with **regular income** (profit or loss does not matter; even alongside a salaried day job). Regular AdMob payouts can trigger VAT entrepreneur status even without KvK registration.
- **Small registration threshold (≤ €2,200/year, no KvK):** Belastingdienst states you do **not** need to file VAT returns or charge VAT if your annual turnover is **≤ €2,200** **and** you are **not required to register with KVK** (*registratiedrempel voor kleine ondernemers*).
- **KOR (*kleineondernemersregeling*, ≤ €20,000/year):** If registered as a VAT entrepreneur in the Netherlands with annual turnover **≤ €20,000** (in both the current and previous calendar year), you can opt into the KOR VAT exemption (no VAT charged, no regular VAT returns, no VAT input deduction).
- **Critical cross-border nuance to confirm with a tax adviser:** For EEA publishers, AdMob's contracting entity is typically **Google Ireland Limited** (check your actual accepted AdMob Terms). Supplying advertising space to a business in another EU Member State (Ireland) is an **intra-Community B2B service** normally subject to **reverse-charge VAT (*btw verlegd*)** and **opgaaf ICP** reporting. Belastingdienst's KOR conditions state that services taxable in another country do not count toward the Dutch KOR turnover threshold, and KVK warns that KOR participants with foreign/reverse-charge transactions may still need to submit **incidental VAT declarations** (*incidentele btw-aangifte*). **Do not guess here:** confirm with a Dutch *belastingadviseur* before triggering your first AdMob payout (AdMob's EUR payout threshold is €70, per [publisher accounts](../release/publisher-accounts.md)).

---

## 9. Developer action checklist (maps to issue #46)

- [ ] **Trader vs non-trader decision (with legal advice):** Decide whether Bazilo ships with AdMob ads (likely **trader**) or ad-free as a portfolio hobby app (**non-trader**). Record the decision privately and declare in both Google Play (deadline **1 Feb 2027**) and App Store Connect (before EU submission).
- [ ] **Contact & address privacy setup (if trader):** Set up a dedicated public support/developer email and dedicated public phone number. For Apple, arrange a P.O. Box or alternate address with proof document. For Google Play, decide on address strategy before the **1 Mar 2027** worldwide display date.
- [ ] **Google Play account check:** Verify identity/address verification status on the existing personal Play account, confirm account creation date against **13 Nov 2023**, and run the **12 testers / 14 consecutive days** closed test if required.
- [ ] **Privacy policy updates (tracked in #44 / #48):** Update `site/privacy.html` to address the GDPR Art. 13 and ePrivacy nuances in §3.2; add a **Terms of Service** page on `bazilo.shadibuilds.dev` if declaring trader status on Google Play.
- [ ] **AdMob & UMP setup:** Create/configure the individual AdMob account, accept AdMob Terms (Controller-Controller Data Protection Terms + SCCs) and save dated proof privately, publish the UMP GDPR message, finish iOS UMP integration, and test EEA consent & revocation (`Settings → Privacy options`).
- [ ] **GDPR Art. 30 RoPA:** Write and store a 1-page private electronic Record of Processing Activities outside Git.
- [ ] **Age / GDPR Art. 8 confirmation:** Confirm with legal advice whether 13+ targeting needs any EEA/NL (age 16) consent adjustment; ensure store age-rating answers (#49, `docs/product/age-rating.md`) match `docs/product/decisions.md` and AdMob settings.
- [ ] **EAA conclusion recorded:** Done — **Not applicable** for V1 (§5).
- [ ] **Dutch tax/KvK confirmation:** Consult a Dutch *belastingadviseur* (and/or KVK Advice Team) on Box 1 reporting, VAT/€2,200 threshold, KOR, and Google Ireland reverse-charge/ICP obligations before receiving AdMob payouts.
