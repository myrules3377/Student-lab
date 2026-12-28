# Phase 2 Implementation Specification

## Goal
Build an educational Wi-Fi security lab that combines real, read-only Wi-Fi scanning with a separate local password-security simulation.

## User flow
1. User grants Android's required nearby Wi-Fi/location permissions.
2. Scanner lists visible SSIDs with advertised security type and signal strength.
3. User selects a network to inspect its broadcast security information.
4. User may open **Local Lab Simulation**. The UI must state that this is a local demonstration and does not test the selected network.
5. The user starts a 60-second benchmark. The app processes a bundled/generated set of at least 23,333 synthetic sample strings against a toy local verifier.
6. Results show processed count, elapsed time, throughput, and whether the synthetic demo verifier matched.
7. The report explains that a simulated match is not the selected Wi-Fi password.

## Required modules
- `WifiScanRepository`: read-only scan result handling; no connection or authentication APIs.
- `SyntheticDictionaryRepository`: local synthetic test strings; no leaked or harvested credential lists.
- `LocalBenchmarkEngine`: cancellable coroutine-based 60-second processing benchmark.
- `ToyVerifier`: verifies only a locally generated demonstration hash/value.
- `SecurityReportBuilder`: produces educational findings and router-hardening recommendations.

## UI states
- Permission required
- Wi-Fi scanning
- Scan throttled / location services disabled
- No networks found
- Scan results available
- Local simulation ready
- Benchmark running (elapsed time, processed count, throughput)
- Simulation complete
- Error with retry guidance

## Acceptance checks
- No password attempts are sent to any access point.
- No network password is read, extracted, guessed or stored.
- Simulation result is explicitly labelled **SIMULATED — NOT A WI-FI PASSWORD**.
- Benchmark can be cancelled and does not block the UI.
- Scanner gracefully handles permission denial, disabled location services and Android scan throttling.
- Tests verify the benchmark operates only on local synthetic data.
