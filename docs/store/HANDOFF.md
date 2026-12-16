# Store listing assets (#50): handoff

- [x] Raw app screens: `./gradlew :composeApp:storeShots` (StoreShotsTest) writes `screenshots/raw/phone` (412 x 915 dp at 2x) and `screenshots/raw/tablet` (834 dp wide, 2064 x 2752 px). Light theme, players Mia, Leo, Sara, Omid, Nina, Kai.
- [x] Framed screenshots: `python3 scripts/store-screenshots.py` (Pillow) writes `iphone-6.9`, `ipad-13`, `play-phone` and `feature-graphic.png`.
- [x] Listing text: `listing.md`.
- [ ] PR with `Closes #50`, label `release`, milestone, assignee.

Checks run: `ktlintCheck`, `:composeApp:jvmTest --tests '*StoreShots*' --tests '*PlaythroughTest.shellTour'` (pass). StoreShotsTest is a no-op in plain `jvmTest` (it only captures when `bazilo.storeShots` is set by the `storeShots` task).

Upload: App Store Connect takes `iphone-6.9` and `ipad-13`; Play Console takes `play-phone` and `feature-graphic.png`. Text is in `listing.md`.
