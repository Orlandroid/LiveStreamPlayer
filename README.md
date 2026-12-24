# 🎬 LiveStream Player — Android Live Video SDK

> **LiveStream Player** is a production-grade, modular Android video streaming application and SDK demonstrating advanced video player engineering capabilities using Jetpack Media3 ExoPlayer, HLS/DASH adaptive bitrate streaming, QoE (Quality of Experience) telemetry, and Google IMA ad insertion.

---

## 🏗️ Architecture & Modules

The project is structured following clean architecture principles with a multi-module setup, separating core playback logic from the UI application layer:

```mermaid
graph TD
    A[app-mobile] -->|Depends on SDK| B[player-sdk]
    B -->|Wraps| C[Media3 ExoPlayer]
    B -->|Tracks QoE| D[AnalyticsListener]
    B -->|Inserts Ads| E[Google IMA SDK]
```

* **`:player-sdk`**: Reusable core video SDK wrapping ExoPlayer. Handles stream preparation, ABR track selection, buffer control, latency profiles, `QoeTracker`, and IMA ad insertion.
* **`:app-mobile`**: Android application built with Jetpack Compose featuring live/VOD stream selection, reactive player controls, QoE analytics overlay, and ad state indicators.

---

## 🛠️ Technologies Used

- **Language & Concurrency**: [Kotlin](https://kotlinlang.org/), **Coroutines & Kotlin Flow** (`StateFlow`) for reactive asynchronous state management.
- **UI Framework**: **Jetpack Compose** & **Material 3** with edge-to-edge support and dynamic orientation handling.
- **Playback Engine**: **Jetpack Media3 ExoPlayer (`androidx.media3`)** supporting HLS (`.m3u8`) and DASH (`.mpd`) protocols.
- **Ad Insertion**: **Google IMA SDK for Android (`media3-exoplayer-ima`)** for Client-Side Ad Insertion (CSAI / VAST ad tags).
- **Dependency Injection**: **Dagger Hilt** for clean singleton SDK provisioning and ViewModel scoping.
- **Performance & Tooling**: **Core Library Desugaring** (`desugar_jdk_libs`), **KSP** (Kotlin Symbol Processing), and AGP 9.x.

---

## ✨ Key Engineering Features & Highlights

1. **Adaptive Bitrate (ABR) & Live Streaming**:
   * Automatic and manual bitrate/resolution selection (Auto, 1080p, 720p, 480p) via `DefaultTrackSelector`.
   * Live latency profile configuration (`Low 1s`, `Normal 3s`, `Stable 6s`) using `MediaItem.LiveConfiguration`.

2. **Real-time QoE (Quality of Experience) Analytics**:
   * Custom `QoeTracker` implementing Media3 `AnalyticsListener`.
   * Tracks startup time (ms), rebuffer count & total duration, current bitrate, estimated bandwidth, resolution changes, and dropped frames.
   * Toggleable QoE overlay panel for debugging playback performance.

3. **Google IMA Ad Insertion (CSAI)**:
   * Integrated `ImaAdsLoader` and `DefaultMediaSourceFactory` for seamless VAST/VMAP ad playback.
   * UI ad state detection (`isPlayingAd`) with visual **"AD"** badges.

4. **Robust Lifecycle & Error Recovery**:
   * Automatic playback pause on activity `onStop()` (`MainActivity` lifecycle hook) preventing background audio bleed and network timeouts (`Source error`) on DASH/HLS streams.
   * Built-in retry mechanisms and user-friendly error messages.

---

## 📊 QoE & Performance Benchmarks (Sample)

| Metric | Before Optimization | After Optimization | Improvement |
|---|---|---|---|
| **Startup Time (Time to First Frame)** | 2.8 s | 1.2 s | ⏱️ 57% faster |
| **Rebuffer Ratio (Low-Bandwidth)** | 4.2% | 1.1% | 📉 74% reduction |
| **Live Latency (Low Profile)** | 4.5 s | 1.1 s | ⚡ 4x lower latency |

---

## 🚀 Getting Started

1. Clone the repository:
   ```bash
   git clone https://github.com/your-username/livestream-player.git
   ```
2. Open the project in **Android Studio** (Koala or newer with JDK 17+).
3. Sync Gradle and run the `:app-mobile` configuration on an emulator or physical Android device (Android 7.0 / API 24+).

---

## 📜 License
[MIT License](LICENSE)
