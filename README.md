# WiFi Lab Security Tester

Android learning app for inspecting nearby Wi-Fi networks' broadcast security information.

## Phase 1 — Foundation
- Kotlin and Jetpack Compose dashboard
- Nearby scan display: SSID, signal strength and advertised security type
- Android runtime permission handling
- GitHub Actions debug APK build

## Phase 2 — Implemented Safe Learning Lab
- Request the Android permissions needed for a read-only nearby Wi-Fi scan.
- Wait for Android's scan-results broadcast instead of immediately reading stale results.
- Handle Wi-Fi disabled, Location services disabled, permission denial, scan throttling and cached results.
- Select a discovered network to inspect its advertised security type and signal level.
- Run a local-only toy-verifier demonstration using generated DEMO-xxxxx sample values.
- Display sample progress, count, elapsed time and a clearly marked simulated match.
- The selected access point is displayed for learning context only; the simulation never uses it as a verifier.

## Phase 3 — Institute Demonstration Mode (implemented; verification pending)
- Keep the live nearby Wi-Fi scan read-only: show visible network names, signal levels and advertised security types.
- Select a network as the subject of the classroom explanation; selection does not authorize or initiate a connection.
- Run the existing local synthetic password-lab simulation on the phone, clearly labelled as simulated and unrelated to the selected access point.
- Export a shareable plain-text educational report containing observed broadcast details, selected network, simulation limitations and router-hardening recommendations.
- Physical-device QA, accessibility review and successful APK artifact verification remain pending.

## Safety and technical limits
Android Wi-Fi scan results expose broadcast information such as SSID, signal level and advertised security capabilities; they do not reveal the network password. This app does not send password guesses to access points, perform authentication attempts, bypass security or automatically connect using guessed credentials. The generated demo token is not a Wi-Fi password and cannot connect to any network. For a forgotten router password, use the router owner's official recovery/reset process or ask the network administrator.

## Build
The GitHub Actions workflow builds the debug APK and uploads the student-lab-debug-apk artifact.
