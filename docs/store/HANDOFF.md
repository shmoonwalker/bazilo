# Store listing assets (#50): handoff

- [x] Raw app screens: `./gradlew :composeApp:storeShots` (StoreShotsTest) writes `screenshots/raw/phone` (412 x 915 dp at 2x) and `screenshots/raw/tablet` (834 dp wide, 2064 x 2752 px). Light theme, players Mia, Leo, Sara, Omid, Nina, Kai.
- [ ] Framed screenshots: `python3 scripts/store-screenshots.py` (Pillow) writes `iphone-6.9`, `ipad-13`, `play-phone` and `feature-graphic.png`.
- [ ] Listing text: `listing.md`.
- [ ] PR with `Closes #50`, label `release`, milestone, assignee.
