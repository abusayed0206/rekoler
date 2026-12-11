# Rekoler handover

State on 2026-12-11, at the first alpha (`v2.0.0-alpha01`). Read
[CLAUDE.md](CLAUDE.md) first for the module layout and architecture.

## Where things are

- **Repo:** `github.com/abusayed0206/rekoler` (renamed from the `koler` fork of
  `Chooloo/koler`). Default branch `master`.
- **Branches:** `master` holds everything released. `phase3` was the
  integration branch for the revamp and is now merged into `master`. Old
  worker branches (`abusayed0206/revamp-*`, `worktree-agent-*`) are merged and
  can be deleted.
- **App:** module `koler`, application ID `dev.abusayed.rekoler`, label
  "Rekoler" (string `rekoler_app_name` in `koler/src/main/res/values/strings.xml`,
  untranslated on purpose). Version `2.0.0-alpha01`, versionCode 83. The code
  namespace is still `com.chooloo.www.koler`; that is internal and does not need
  to change.
- **Kontacts** (module `kontacts`) still ships as `com.chooloo.www.kontacts`,
  named "Kontacts". It was not part of the rename.

## Build, test, release

- **Do not rely on local Gradle.** Every push runs `.github/workflows/build.yml`:
  `assembleDebug testDebugUnitTest lintDebug`, with debug APKs and reports as
  artifacts. Use `gh run list -R abusayed0206/rekoler --branch <branch>` and
  `gh run view <id> --log-failed`.
- Unit tests are JVM/Robolectric tests in `chooloolib/src/test` (21 files),
  covering adapters, interactors, utils and the call caller-initial rule.
- **Release:** push a tag `vX.Y.Z-alphaNN`. `.github/workflows/release.yml`
  publishes a GitHub pre-release. With no signing secrets it attaches
  **debug-signed** `rekoler-<tag>-debug.apk` and `kontacts-<tag>-debug.apk`.
  With the secrets `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`
  set it builds, signs and verifies release APKs instead.
- Debug builds share `debug.keystore` from the repo root, so CI debug APKs
  install over each other.

## What changed in this revamp (phase3)

- **Platform (T4):** AGP 9, Kotlin 2, KSP, compileSdk 37, Material 1.14, Coil 3,
  CallStyle notifications, Activity Result dialer-role request, guarded
  versioned APIs, release lint fatal again.
- **Main screens (T2):** M3 tabs and FAB, edge-to-edge insets, tab kept across
  rotation; M3 list rows; tinted letter avatars; recents grouped by
  Today/Yesterday/date with call-type icons and a call-back button; a
  double-tap guard on the contact card; a redesigned contact card; a full-size
  person avatar for unknown numbers.
- **Dialpad and settings (T3):** M3 Expressive dialpad keys and call FAB;
  grouped M3 settings; settings sheet opens expanded; dialpad SIM choice
  left to Telecom unless overridden.
- **Call screen:** labelled controls, red and green call colours kept under
  dynamic colour, caller avatar fallback (`ui/call/CallerInitial.kt`), unused
  landscape scene removed.

## Testing rules

- **Test calls only to the Recents entry shown as `04..90`.** Never call the
  contact Pravat Khan TUDa. Calls that end on their own during tests were the
  owner hanging up, not a bug.
- The test phone is a Pixel (adb serial `69251JEA316162`). Its default dialer is
  Google Phone; Rekoler asks for the default-dialer role on launch.

### Device check list for the alpha

1. Install the APK from the release and launch from the launcher. Accept or
   cancel the default-phone-app prompt.
2. Main screen: switch tabs, rotate on Recents (it must stay on Recents), and
   search a name.
3. Contacts: scroll, use the fast scroller, check favourites first and
   coloured letter avatars. Double-tap a contact: exactly one card opens.
   Close it with back and with a tap outside.
4. Contact card: Message, Edit and More. Use Call only on 04..90.
5. Recents: Today/Yesterday/date headers; call-type icons with missed calls in
   red; unknown numbers (04..90) show a full 40dp grey person avatar; the
   call-back button on 04..90 places the call.
6. Dialpad: open it from the FAB, type, delete, long-press 0 for +, call
   04..90. Also run the stuck check below.
7. In-call: mute, speaker, hold, keypad, end. Incoming call notification
   (CallStyle) answer and decline.
8. Settings: open, change default page and group-similar-recents, and confirm
   both apply.
9. Repeat 2 to 6 at 200% font size and with TalkBack.

## Known issues and open work

### 1. Dialpad gets stuck when opening (reported, not fixed)

The owner reports that the dialpad sheet sometimes freezes while it opens.

What I saw on the phone (Koler 2.0.0-alpha01 debug build installed at 22:25):

- The first FAB tap after launch started the system prompt "Allow Koler to make
  and manage phone calls?" (`PermissionRequestActivity` -> `GrantPermissionsActivity`)
  above the half-open dialpad sheet. Permissions at the time: `CALL_PHONE`
  granted, `READ_PHONE_STATE` and `READ_CALL_LOG` not granted.
- A few seconds later one frame showed the whole window shifted left in
  mid-animation. The phone was being used by hand at the same moment, so that
  frame may have been a back or home gesture.
- Frame stats over that open: 103 frames, 5 janky, p99 40ms. That is not a hang
  of the UI thread.
- Opening the dialpad again later worked normally.

Most likely lead, unconfirmed: `DialerViewState.requiredPermissions = [CALL_PHONE]`
makes the dialer a `PermissionedFragment` inside a `BottomFragment`. When the
permission is not yet granted it swaps its content for the permission fragment
and launches the system dialog. After the result, `PermissionedFragment.showMainFragment`
re-adds the content view, but the bottom sheet is not re-measured or expanded,
so it can stay half open and look frozen. A second lead is that the system
groups `READ_PHONE_STATE` with `CALL_PHONE`, so the "phone calls" prompt can
appear even when `CALL_PHONE` is already granted.

To reproduce: revoke the phone permissions
(`adb shell pm revoke dev.abusayed.rekoler android.permission.CALL_PHONE` and the
same for `android.permission.READ_PHONE_STATE`), launch, cancel the
default-dialer prompt, tap the dialpad FAB, then grant or deny the prompt.
Record the screen (`adb shell screenrecord`), and capture `adb logcat`,
`dumpsys gfxinfo` and `dumpsys activity top`. Also try it as the default
dialer, where Telecom grants the phone permissions.

Possible fixes to try: request permissions before showing the sheet (in
`MainViewState.onDialpadFabClick`) instead of inside it, or set the sheet to
`STATE_EXPANDED` and call `requestLayout()` after the permissioned content swaps.

### 2. Other open items

- **Release signing:** no keystore yet, so releases are debug-signed. Create a
  release keystore, back it up, and add the four secrets. Users must reinstall
  once when the signing key changes.
- **Search bar** is still the custom `ui/widgets/SearchBar`, only restyled.
  Moving to Material `SearchBar` + `SearchView` is open.
- **Lists stop above the navigation bar** instead of drawing behind it
  (MainActivity pads the root for all system bars).
- The double-tap guard covers the contact card from Contacts only, not the
  recents history sheet opened from `ui/recent/RecentFragment`.
- `ListItemHolder.setImageIcon` still pads `ShapeableImageView`, which clears
  the circle. Recents no longer uses it, but other lists may.
- Lint is report-only for debug (`abortOnError = false`, "Phase 5 lint cleanup").
- Store metadata in `fastlane/metadata/android/` and the localized `app_name`
  values in `chooloolib` still say Koler. Upstream Weblate links were removed
  from the README; translation sync for Rekoler is not set up.
- Kontacts was not renamed or revamped.

## Next steps, in order

1. Run the device check list on the alpha and file what fails.
2. Fix the dialpad stuck issue (above).
3. Add release signing and cut `v2.0.0-alpha02`.
4. Update the fastlane metadata, screenshots and icon for Rekoler, and decide
   on F-Droid submission.
5. Lint cleanup, then set `abortOnError = true`.
