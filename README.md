# مدیر اینترنت حبیبی | Habibi Internet Manager

An Android per-app internet control application.

## Current implementation

The Android build uses the packet-forwarding and traffic-shaping engine from
[RAN-GAN/app-throttler](https://github.com/RAN-GAN/app-throttler), pinned to commit
`19decc52bab7e7b41d548ffa4fa08db190bfd232`. The upstream project is licensed under GPL-3.0;
its license and copyright notice are included in this repository's build output/source checkout.

The engine provides:
- Select individual installed apps for traffic control.
- Separate upload and download speed limits.
- Per-app throttle profiles and presets.
- Pause/block selected apps.
- Live session traffic statistics and connection diagnostics.
- Saved profiles and network simulation scenarios.

## Important limitations

- Android permits only one active VPN service at a time. This app cannot run alongside another VPN.
- VPN forwarding and packet shaping can use additional battery. Actual battery impact must be measured on the target phone.
- Android's per-app usage reporting can be delayed by the operating system.
- A configurable daily data quota with automatic blocking is not yet implemented.
- The APK built by GitHub Actions is a debug build. It must be tested on a physical Samsung Galaxy A34 running Android 17 before it can be described as device-verified.

## Build

GitHub Actions fetches the pinned upstream source, applies the Habibi package and app-name branding, runs JVM unit tests, builds the debug APK, and uploads it as an artifact.

Workflow: https://github.com/khaled1368habibi-design/Habibi-Internet-Manager/actions
