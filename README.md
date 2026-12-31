# DualSpace

A personal-use Android app that creates a genuine second Android profile
("Business space") on your phone, so you can run a business account of
WhatsApp/Instagram/Snapchat fully logged in alongside your personal one —
no switching, no re-login — gated behind a 4-digit passcode with optional
fingerprint/face unlock.

This is **not** an app-cloning/virtualization tool. It uses Android's own
official "work profile" mechanism (the same one powering Samsung Dual
Messenger and the open-source Shelter app), so nothing here depends on
hidden APIs that break every Android release.

## Why it's built this way (read this before anything else)

- **WhatsApp**: there is no cloning step at all — Meta's own **WhatsApp
  Business** app (`com.whatsapp.w4b`) *is* the sanctioned second-account
  app. Running two copies of regular WhatsApp via virtualization violates
  its ToS and its anti-fraud system does device/number binding checks —
  real ban risk. DualSpace just helps you install/open WhatsApp Business in
  the Business space like any other app.
- **Instagram / Snapchat**: installed via the **real Play Store running
  inside the work profile** — not a sideloaded or patched APK — so split-APK
  and app-virtualization issues (the kind "Parallel Space"-style apps
  constantly fight) simply don't apply here.
- **Distribution**: this app uses `DevicePolicyManager`/Device Admin APIs,
  which the Play Store scrutinizes heavily for consumer apps. Like Shelter,
  this is meant to be **sideloaded (built + installed via Android Studio,
  or distributed as a plain APK)**, not published to the Play Store.
- **One work profile per device**: Android only allows a single extra
  profile. This gets you personal + business, which is what you asked for —
  it does not scale to "5 separate clones."
- **Uninstalling this app deletes the entire Business space and every
  account logged into it.** This is enforced by Android itself (removing a
  Profile Owner removes its profile), not a choice DualSpace makes — the
  in-app "Remove business space" action deliberately routes through
  Android's own confirmation screen rather than a single in-app tap, for
  exactly this reason.

## Architecture

```
admin/DualSpaceAdminReceiver.kt   — the DeviceAdminReceiver; becomes Profile Owner
lock/
  PasscodeStore.kt                — salted-hash PIN storage inside Keystore-backed
                                     EncryptedSharedPreferences (raw PIN is never stored)
  PasscodeKeypadController.kt     — shared dot-indicator + numeric keypad logic
  SetupPasscodeActivity.kt        — first-run "create passcode" (enter, then confirm)
  LockActivity.kt                 — the actual launcher; PIN + BiometricPrompt gate,
                                     5-attempt lockout with 30s cooldown
  LockState.kt                    — in-memory "re-lock after 30s in background" timer
ui/
  ProvisioningActivity.kt         — triggers ACTION_PROVISION_MANAGED_PROFILE,
                                     routes to dashboard once a profile exists
  MainActivity.kt                 — dashboard: personal/business launch buttons per app
  TargetApp(s).kt / Adapter.kt    — the 3 target apps + their RecyclerView rows
util/
  CrossProfileHelper.kt           — all CrossProfileApps/UserManager calls, with
                                     fallbacks so a missing/removed profile never crashes
  AppPrefs.kt                     — plain (non-secret) "has provisioning finished" flag
```

Flow: `LockActivity` (always the launcher) → if no passcode yet,
`SetupPasscodeActivity` → `ProvisioningActivity` (shows the explainer + triggers
provisioning, or skips straight through if a profile already exists) →
`MainActivity` (the dashboard).

## Opening and building

1. Install **Android Studio** (Ladybug or newer).
2. Open this folder directly — Android Studio will detect the Gradle
   project and offer to sync; let it download the Gradle 8.9 distribution
   and dependencies (needs normal internet access, which this chat sandbox
   doesn't have, so this step has to happen on your machine).
3. Run on a **physical device** — see the next section for why.

## Why you must test on a real device, not just an emulator

Work-profile provisioning requires a **Google Play system image**, not a
plain AOSP one. A stock/"Google APIs" emulator image without Play will
silently fail `isProvisioningAllowed()`, which looks like a bug in the code
when it's actually the test environment. If you do want to use an emulator,
pick a system image explicitly labeled "Google Play" in the AVD manager.

## Manual test checklist (go through all of these — each covers a real failure mode)

- [ ] Fresh install → app opens straight to "Create a passcode" (no profile yet)
- [ ] Enter a 4-digit PIN, confirm with a **different** PIN → see the mismatch
      error, and get sent back to step 1 (not silently accepted)
- [ ] Confirm correctly → lands on the "Create business space" explainer
- [ ] Tap "Create business space" → Android's own provisioning UI appears
      (not a crash or a blank screen) and completes
- [ ] After provisioning completes, app returns to a dashboard (not stuck
      on the explainer, not stuck on a spinner)
- [ ] Force-stop the app, relaunch → passcode/biometric prompt appears again
      before the dashboard (the lock actually gates re-entry)
- [ ] Enter the wrong PIN 5 times → 30-second cooldown appears and actually
      counts down and lets you retry after
- [ ] If the device has a fingerprint/face enrolled, confirm the biometric
      prompt appears automatically on the lock screen and unlocking works
- [ ] Background the app for 30+ seconds, bring it back → re-prompts for
      the passcode (auto-lock actually fires, not just on cold start)
- [ ] Tap "Business" next to an app that isn't installed in the Business
      space yet → Play Store opens in the business profile (check for its
      business-profile badge/banner), not your personal Play Store
- [ ] Install WhatsApp Business there, log in with a different number, then
      tap "Business" again from the dashboard → it opens the already-logged-in
      business app directly
- [ ] Go to Settings and remove the work profile directly (bypassing the
      app) → relaunch DualSpace → it detects the missing profile and sends
      you back to the "Create business space" screen instead of crashing or
      showing a broken dashboard
- [ ] On a Samsung/Xiaomi device specifically: confirm whether the OS
      intercepts this into its own Secure Folder / Second Space UI instead
      of a plain work profile, and that the "provisioning unavailable"
      message appears rather than a cryptic system error if it refuses
      outright
- [ ] On Android 13+: if the app was sideloaded, check Settings → Apps →
      DualSpace for an "Allow restricted settings" option — without this,
      the device admin screen may silently refuse to proceed, which again
      looks like an app bug but is an OS security gate you have to click
      through once

## Known limitations (by design, not oversights)

- Only WhatsApp Business, Instagram, and Snapchat are in the target list
  (`TargetApps.kt`) — add more by adding entries there; the launch/install
  logic is already generic.
- No notification-badge aggregation across profiles yet (Android handles
  per-profile badges on the home screen automatically; a unified "3
  unread" indicator inside DualSpace itself would be a separate feature).
- `openRemoveProfileSettings()` currently opens a generic Settings screen
  as a safe placeholder — point it at your device's actual "Remove work
  profile" settings path once you've confirmed the exact intent action for
  your target OEM/Android version, since this varies by manufacturer.
- PIN length is fixed at 4 digits (`PasscodeKeypadController.PIN_LENGTH`) —
  bump to 6 there if you want longer codes; the dot UI adapts automatically.
