# WiFi Lab Security Tester

Android learning app for inspecting nearby Wi-Fi networks' broadcast security information.

## Phase 1 — Foundation
- Kotlin and Jetpack Compose dashboard
- Nearby scan display: SSID, signal strength and advertised security type
- Android permission handling
- GitHub Actions debug APK build

## Phase 2 — Wi-Fi Security Learning Lab
The Phase 2 workflow is designed to demonstrate password-security concepts without attempting logins against real access points.

- Select a nearby network and view its broadcast SSID, signal level and advertised security type.
- Open a clearly labelled **Local Lab Simulation** for password-testing demonstrations.
- Load a bundled set of 23,333+ synthetic sample strings (not a real-world credential dump).
- Run a 60-second local benchmark against a toy verifier and show attempts/second, progress and elapsed time.
- Demonstrate a simulated match only against a locally generated sample verifier; never use the selected Wi-Fi network as the verifier.
- Show password-strength guidance and a report explaining WPA2/WPA3, open networks and safer router settings.
- Keep the scanner and simulation visibly separate so users cannot mistake a simulated result for a real Wi-Fi password.

## Phase 3 — Quality and Release
- Device testing, permission and scan-state handling
- Crash and performance fixes
- Exportable learning report
- GitHub Actions APK build and artifact verification

## Safety and technical limits
Android Wi-Fi scan results expose broadcast network information such as SSID, signal level and advertised security capabilities; they do not reveal the network password. This app does not guess passwords against access points, perform authentication attempts, bypass security or automatically connect using guessed credentials. For a real forgotten home-router password, use the router owner's official recovery/reset process or ask the network administrator.

## Build
The GitHub Actions workflow builds the debug APK and uploads the `student-lab-debug-apk` artifact.