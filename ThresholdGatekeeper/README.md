# Threshold — Offline AI Gatekeeper for Android

**Threshold** (`com.threshold.gatekeeper`) is a 100% offline, zero-API-key native Android digital-wellbeing and app-blocking application built with **Kotlin, Jetpack Compose, Material 3, Room, and DataStore**.

Instead of harsh alarm-style blockers, Threshold uses a deterministic, personality-aware offline AI Gatekeeper (**May** by default) that audits your stated intent, calls out *faltu* / aimless time-wasting excuses, and enforces anti-bypass friction when loosening limits.

---

## Highlights
- **100% Offline & Private:** Zero `INTERNET` permission in `AndroidManifest.xml`, zero cloud SDKs, zero LLM downloads.
- **AI-Observer Gatekeeper Engine (`GatekeeperEngine.kt`):**
  - 8 distinct AI personalities (`Gentle`, `Blunt`, `Playful`, `Witty`, `Encouraging`, `Reflective`, `Sceptical`, `Concise`).
  - 5-level Strictness scale (`1` Lenient → `5` Firm) with bounded pass durations (`1..25m`) and hold cooldowns (`5..30m`).
  - Automatic **Faltu / Low-Effort Guard** that catches gibberish, filler, and timepass prompts with a direct reality check before issuing a `HOLD`.
  - Custom instructions keyword rules (`allow <word>`, `never allow <word>`, `extra strict`) and optional swearing toggle (always respectful on serious topics).
- **Anti-Bypass Friction (`AntiBypassManager.kt`):**
  - Tighten anytime (adding rules, lowering budgets, raising strictness, starting Focus Sessions) takes effect immediately.
  - Loosening (raising limits, deleting rules, ending sessions early, lowering strictness) starts a configurable cooldown (`5m`, `15m`, `1h`, `24h`) followed by a **5-minute confirmation window**.
  - Scoped Settings & Uninstall Shield (`AppMonitorService`) + optional Device Admin (`ThresholdDeviceAdminReceiver`).

---

## Build & Install in Android Studio

1. **Unzip** `ThresholdGatekeeper.zip` and open the `ThresholdGatekeeper` folder in **Android Studio Ladybug (2024.2+)** or newer (JDK 17 required).
2. Let Gradle sync automatically (uses Kotlin `2.0.21`, AGP `8.7.3`, Compose BOM `2024.12.01`, KSP `2.0.21-1.0.28`, `minSdk 26`, `targetSdk 35`).
3. Run unit tests to verify the offline engine and anti-bypass cooldown state machine:
   ```bash
   ./gradlew testDebugUnitTest
   ```
4. Build and install the debug APK to a connected Android device or emulator:
   ```bash
   ./gradlew installDebug
   ```

---

## Granting Required Android Permissions (Android 13–16)

On first launch, Threshold opens the **Onboarding & Permissions Wizard**:

1. **Usage Access:** Tap *Grant Usage Access* → enable **Threshold**.
2. **Accessibility Service (Android 13–16 Restricted Settings Note):**
   - On sideloaded APKs, Android 13+ may initially show *"Restricted setting"* for Accessibility.
   - To unlock it: open **Settings → Apps → Threshold → ⋮ (top-right menu) → Allow restricted settings**, then return to **Settings → Accessibility → Threshold Gatekeeper Shield** and toggle it on.
3. **Battery Optimization Exemption:** Tap *Allow Background Run* so Android does not kill monitoring overnight.
4. **Uninstall Guard (Optional):** Tap *Enable Uninstall Guard* to activate `ThresholdDeviceAdminReceiver`.

---

## Safely Disabling Device Admin Before Uninstalling

If you enabled the optional **Uninstall Guard**:
1. Open **Settings → Security & privacy → More security settings → Device admin apps** (or search *"Device admin apps"* in Settings).
2. Select **Threshold Uninstall Guard** → tap **Deactivate this device admin app**.
3. Uninstall **Threshold** normally from App Info or the Play Store/launcher.
