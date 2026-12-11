# Invite friends via TestFlight (external testing)

Issue #21. Build upload: README, "iOS release" (Actions > iOS release > Run workflow). External testers need one Beta App Review per version; later builds of the same version usually go through without a new review.

1. App Store Connect > Apps > Bazilo > **TestFlight**. Wait until the uploaded build (1.0.0 (3)) shows as ready (processing takes a few minutes; answer the export compliance question if asked: the app uses no encryption beyond the system's).
2. Left sidebar, **External Testing > +** : create a group, e.g. "Friends".
3. In the group, **Builds > +**: add build 1.0.0 (3).
4. Fill **What to Test** (per build), for example: "Play a round of each game with friends on one phone. Tell us anything confusing, broken or boring."
5. **Test Information** (sidebar, once per app): beta app description ("Bazilo: party games for one phone, passed around the group. Offline, no accounts, no ads."), feedback email, and contact details for the reviewer (no sign-in needed).
6. **Submit for Review** (Beta App Review, usually within a day).
7. After approval, in the group either:
   - **Public Link > Enable**, optionally set a tester limit, and send the link; or
   - **Testers > + > Add New Testers** with their emails.

   Friends install the free **TestFlight** app, then open the link or the invite email.
