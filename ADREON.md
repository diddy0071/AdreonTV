# Adreon TV

**A simple app, for my family.**

## Foundation alpha 0.1.0-alpha.1

Based on GPL-3.0 NuvioTV upstream commit 644ff62604cd01fd828ca1c47cb1a943afa6ce78 (1.2.0-beta.8). Original source and attribution remain intact. Adreon is independent and not endorsed by NuvioMedia.

- The `dev` branch is reserved for upstream syncing. Develop on `adreon/foundation`.
- Full debug package: com.adreon.tv.debug; intended full release package: com.adreon.tv. Play Store variants have distinct package IDs and are not release-ready.
- Launcher label: Adreon Test (debug) / Adreon (release). Existing artwork, internal namespace and deep links are temporarily unchanged; final original branding and URI migration are pending.
- In-app updater and upstream support navigation are disabled for full flavor. Do not configure Nuvio-hosted account or API credentials. Full service isolation, own OAuth registrations, privacy audit and local-first onboarding remain future work.
- Build using the existing PR Full Debug Build workflow, select branch adreon/foundation. Its ephemeral signing key means the APK is for initial smoke tests only; repeated installations may require removing previous test builds. Establish owner-managed persistent signing before family distribution.
- Test separate installation alongside original Nuvio, launch, basic D-pad navigation, home/search/library/settings, authorized playback if configured, no upstream automatic updates. Do not add or test unauthorized streams.
- No IPTV donor code integrated at this stage. Keep master blueprint unchanged; complete baseline regression before feature import.
- LICENSE includes GPL v3; preserve notices and matching source for any distributed APK.
