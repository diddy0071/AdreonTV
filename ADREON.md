# Adreon TV

**A simple app, for my family.**

## Foundation alpha 0.1.0-alpha.1

Based on GPL-3.0 NuvioTV upstream commit 644ff62604cd01fd828ca1c47cb1a943afa6ce78 (1.2.0-beta.8). Original source and attribution remain intact. Adreon is independent and not endorsed by NuvioMedia.

- The `dev` branch is reserved for upstream syncing. Develop on `adreon/foundation`.
- Full debug package: com.adreon.tv.debug; intended full release package: com.adreon.tv. Play Store variants have distinct package IDs and are not release-ready.
- Launcher label: Adreon Test (debug) / Adreon (release). Existing artwork, internal namespace and deep links are temporarily unchanged; final original branding and URI migration are pending.
- The in-app updater is available only for explicitly enabled, permanently signed full releases. Upstream support navigation stays disabled. Do not configure Nuvio-hosted account or API credentials. Full service isolation, own OAuth registrations, privacy audit and local-first onboarding remain future work.
- Build using the existing PR Full Debug Build workflow, select branch adreon/foundation. Its ephemeral signing key means the APK is for initial smoke tests only; repeated installations may require removing previous test builds. Establish owner-managed persistent signing before family distribution.
- Test separate installation alongside original Nuvio, launch, basic D-pad navigation, home/search/library/settings, authorized playback if configured, no upstream automatic updates. Do not add or test unauthorized streams.
- No IPTV donor code integrated at this stage. Keep master blueprint unchanged; complete baseline regression before feature import.
- LICENSE includes GPL v3; preserve notices and matching source for any distributed APK.

## Automatic updates (0.1.0, code 2)

- Signed full releases opt in with ADREON_ENABLE_UPDATES=true and the owner's persistent release keystore. Debug and Play Store packages never self-update. Default channel is stable; auto-install is enabled by default for this release, with the inherited Settings toggle to disable it.
- The inherited updater checks GitHub Releases for this repository, downloads in the background and attempts installation when the TV is idle on Android 12+. Grant Adreon permission to install unknown apps once. If system approval is required, the update banner remains available; manually initiated standard installation displays the system Open button. Android 10+ restricts automatic activity launches after replacement, so a silent idle update must not wake the TV or forcibly relaunch the app. Older supported Android versions can reopen after an optimized foreground install. The existing next-launch success banner is retained.
- The app validates package ID, signing certificate and increasing versionCode before caching/installing updates. Android still performs authoritative APK signature validation. Use the same signing key forever; back it up offline. Do not reuse Nuvio's example passwords or key. Do not publish the ephemeral debug artifacts.
- Release assets: one owner-signed universal APK named AdreonTV.apk per stable release. Stable tags must match versionName (v0.1.0, v0.1.1, etc.) and versionCode must increase. The fixed Downloader URL is https://github.com/diddy0071/AdreonTV/releases/latest/download/AdreonTV.apk after a real published stable release exists.
- Before family distribution: test two consecutive signed builds on a physical TV, validate automatic and manual installation, restart/Open and success banner, data preservation, invalid APK/package/signature/downgrade rejection, no interruptions during playback, denied install permission, offline retry and opt-out. Complete branding and service/privacy isolation separately. Administrator-only controls will be moved into administrator mode when that mode is implemented.

### Signed release workflow setup

In GitHub Settings → Secrets and variables → Actions, add repository secrets ADREON_KEYSTORE_BASE64 (base64 of your privately backed-up keystore), ADREON_KEY_ALIAS, ADREON_KEY_PASSWORD and ADREON_STORE_PASSWORD. Add repository variable ADREON_SIGNER_SHA256 (SHA-256 fingerprint of the certificate). Do not put the keystore/passwords in source, chat, or build logs. Use a private owner-controlled keystore with strong unique passwords.

Run Build Android TV Release on adreon/foundation, choose draft, then download the signed artifact and test it. The workflow validates the version, runs updater tests, builds the universal APK, checks the package/version/certificate and creates a draft release. Publish the reviewed draft manually, only when ready to distribute. Never publish a release until the preceding signed-install test and release review passes. The default dev branch retains upstream release tooling and is not an Adreon release branch.

## Optional Android TV Home launcher (0.1.1, code 3)

- The full edition registers a separate HOME activity with a dedicated task; normal Adreon app icons still launch the existing streaming experience. Play Store variants do not register the Home activity or expose its settings.
- Open Settings → Advanced (or the Essential experience settings) → Adreon TV Home → Open. Preview the Obsidian-inspired dashboard and use Watch Adreon TV, TV settings, or the installed-app grid. Make default requests the platform Home role on compatible API 29+ devices; legacy or unsupported devices open the system Home settings when available. Change default opens the system picker or settings to restore another Home app. No launcher is disabled, no ADB or accessibility service is required.
- App discovery uses scoped MAIN/LEANBACK_LAUNCHER and MAIN/LAUNCHER intent visibility, preferring TV entry points and deduplicating by package. Some sideloaded/phone apps may not work well with a TV remote. The Home activity refreshes installed apps on resume. System Home status is rechecked after the role prompt and on resume.
- This is an MVP; pinned favorites, profile-specific launcher customization, feature tiles for future Live TV, and admin-only settings are future work. The TV OEM may lock Home selection or ignore the standard role request; do not bypass restrictions. Final approved pet brand art remains pending.
- Device tests: preview without changing default, set Home with consent, deny/cancel the prompt, press Home from a third-party app, launch streaming and external apps, return from app and from system settings, switch back to original launcher, test D-pad and large text, cold boot and OS/app update, verify Play Store flavor does not offer Home. Test only on a non-critical TV until signed releases and rollback are verified.

## Permanent Downloader installation link

- Downloader app code: **7476999**
- Short URL: https://aftv.news/7476999
- Code information page: https://aftv.news/7476999+
- Destination: https://github.com/diddy0071/AdreonTV/releases/latest/download/AdreonTV.apk
- Code was created by the project owner and supplied in a screenshot of the AFTVnews URL Shortener. The code is assigned, but the destination will serve an APK only once a stable release containing the signed universal `AdreonTV.apk` asset is published. Retain the exact asset filename across releases. Do not use this shortcut for development builds; future installed releases use the in-app updater.

## 0.1.2 — Local-first setup

The initial signed build had no Adreon-owned Supabase backend or device-login service. Inherited QR login needs a real server-generated, expiring session and a verification URL, so it could not generate a valid QR code. An unconfigured build now shows a local-first welcome with Continue without an account, not a broken sign-in prompt. The optional compatible custom server menu remains accessible, and supported configured remote sign-in modes remain intact. Continuing locally does not call destructive sign-out. Account cloud sync and real Adreon QR pairing remain future work requiring a separately deployed and authorized account service. Test fresh onboarding, local profile selection, resume after restart, optional server settings, and upgrade from v0.1.1 without deleting local data.


## v0.2.0 (versionCode 5) — Branding and Phase 1 start

- Owner-approved five-pet artwork is bundled locally. The app icon, TV banner, native launch splash, in-app loading splash, wordmark and default profile selector background use the original artwork. Custom assigned profile backgrounds remain supported. The old Nuvio Lottie intro is no longer launched; the Android splash and existing loading overlay are retained. Theme choices are preserved; brand artwork is consistent across theme aliases.
- Added reusable physical-RAM policy; conservative allocation on unknown/small devices, reduced image decode parallelism and cache share, and physical-memory-aware playback buffer chunk budget. Existing catalog prefetch/deduplication and update channels are retained. No selected features removed. Independent edition packaging, new catalog caching and other Phase 1 features are pending.
- Test signed install over 0.1.2, native/icon/banner (all themes), first startup, profile picker/pin/navigation, custom profile background, playback and updater. Compare resource use on constrained TV hardware. Publish only after review.

- Removed inherited hardcoded signing password defaults. CI and owner-signed releases continue to use the existing secret environment variables; no signing identity or secret values changed.


## v0.2.1 (versionCode 6) — Build 5 device-test corrections

- Repackaged the approved wordmark from a wider crop with safe margins, for every theme.
- Long-press a profile, then choose Profile background. Choose a local image or restore the original background. Images are validated and copied into private app storage (24 MB, at most 8192 pixels per side and 32 MP). A system document/image picker must be available. No membership or cloud service is needed; existing assigned catalog backgrounds, membership checks and profile sync are unchanged. Local images take precedence on this device and are removed when the profile is deleted. 
- Home preview opens in its own Android task. The default status now reflects the actual HOME activity resolved by Android, not simply the Home role. If the role is already held but the system still resolves another launcher, open the platform Home settings. App discovery supplements package-manager queries with LauncherApps; empty lists offer a retry. Guard first focus. No manufacturer launcher is disabled.
- NVIDIA Shield Pro regression: open Home preview; verify grid, focus and external app launch; choose Adreon as Home; press Home from another app and after restart; restore stock launcher. Android firmware can restrict replacement; if Home still resolves stock, leave stock intact and collect logs. 
- Validate wordmark at all app locations and themes, local image import/reset and persistence, another profile retaining its own background, update-in-place and previous Build 5 passing checks. Playback checks remain outstanding; this build does not add the planned Live TV or one-click playback features.


## v0.2.2 (versionCode 7) — Branding regression correction

- Native splash and application icon assets use a feathered transparent surround, retaining the owner's original five-pet artwork. Android/Google TV may draw a system-owned icon tile or mask; the app does not control the system's decoration.
- The in-app loading screen shows the family artwork at television scale with softened edges that blend into the existing full-screen profile background. The loading indicator is positioned separately below. Existing custom profile backgrounds and the profile selector are retained.
- Primary regression device is now onn. 4K Pro (Google TV); retain device-adaptive hardware policies and compatibility across Android TV.
- Live TV/IPTV, Xtream, M3U and XMLTV remain pending implementation; inherited settings are not yet the planned Adreon settings redesign.
- Verify cold launch, profile switch, custom background readability, icons at all launcher sizes, absence of rectangular matte, all five pets, slogan and loading indicator. Native launcher chrome remains under system control.
