# Habibi Internet Manager

A lightweight, privacy-first Android app concept for per-app network monitoring and speed limits.

## Target features
- Select apps individually (starting with imo).
- Configure separate download and upload limits per app.
- Show live and daily data usage.
- Pause/resume selected app traffic and set daily data caps.
- Persian/Dari interface, with simple controls and low background activity.
- No account, analytics, or remote data collection.

## Technical direction
The planned traffic-control engine uses Android's `VpnService` and per-app routing. Android permits only one active VPN service at a time. The engine must forward traffic correctly before it can be considered usable; a UI or an established VPN interface alone does not throttle traffic.

## Build
The Android project targets Java 17 and Android SDK 35. GitHub Actions runs a debug build on pushes and pull requests.

## Current status
Initial Android project scaffold and CI workflow. **Per-app traffic enforcement is not implemented yet**, so this commit is not an installable bandwidth limiter. The next milestone is integrating and validating a real packet-forwarding/throttling engine, then testing on a physical Android phone.

## Privacy and battery goals
- Keep processing on-device.
- No always-on polling where Android network callbacks or foreground operation can be used.
- Measure VPN CPU and battery overhead on a real device before claiming low power use.
