# Indradhanush

Indradhanush is a modern, spectrum-crafted Android home screen launcher built with **Kotlin**, **Jetpack Compose**, **Material You (Material 3)**, **Hilt**, **Room**, **DataStore**, **BiometricPrompt**, and **WorkManager**.

## Key Features

- **Real Android Home Launcher**: Configured with `ACTION_MAIN` + `CATEGORY_HOME` + `CATEGORY_DEFAULT`, `singleTask` launch mode, `RoleManager.ROLE_HOME` onboarding, and predictive back support.
- **Frosted Glassmorphism & Material You UI**: Translucent glass surfaces across the App Drawer, Folders, Search Bar, Dock, and customization sheets with automatic Material You dynamic colors adapted to your wallpaper.
- **At-a-Glance Home Screen**: Minimalist Clock & Date header paired with a live Android Battery status pill (`ACTION_BATTERY_CHANGED`) and 1-tap Weather launcher.
- **Native Multi-Widget Hosting**: Uses Android's official `AppWidgetManager`, `AppWidgetHost`, and custom `NovaAppWidgetHostView` to host multiple resizable third-party widgets across multiple home pages—supporting bind consent (`ACTION_APPWIDGET_BIND`), configuration activities (`startAppWidgetConfigureActivityForResult`), dynamic dp resizing (`updateAppWidgetSize`), touch/scroll passthrough, and failure fallbacks.
- **Smart App Drawer**: Vertical scrolling drawer with instant top search, automatic **Smart App Categories** (Social, Games, Productivity, Communication, Media & Photo, Tools & System), Frequently Used & Recently Installed strips, sorting (A–Z, Z–A, Most Used, Recently Installed), A–Z fast scroller rail, and Hide/Unhide apps.
- **Third-Party Icon Packs & Shapes**: Discovers installed ADW, Nova, and GO Launcher icon packs via `appfilter.xml` parsing, plus Squircle, Circle, Rounded Square, and Teardrop shapes and customizable grid sizes (3×4 to 6×7).
- **Privacy Shield (App Hide & App Lock)**: Lock sensitive apps behind native Android Fingerprint/Biometric authentication (`BiometricPrompt`) and a salted SHA-256 4-digit PIN, or hide apps completely from the drawer.
- **Unified Compose `pointerInput` Gestures**: Swipe up for App Drawer, swipe down for Notifications/Search, double-tap to lock screen, two-finger pinch for Settings, and long-press to customize.
- **Universal Search & Backup**: Search installed apps, Android Settings shortcuts, optional Contacts (opt-in `READ_CONTACTS`), and web search engines, plus full JSON Backup & Restore and automatic WorkManager snapshots.

## Architecture

- **UI Layer** (`com.example.ui.*`): Jetpack Compose screens, `FrostedGlassSurface`, `LauncherGestures`, `PrivacyShieldPinOverlay`, and stateful `LauncherViewModel` (`@HiltViewModel`) exposing reactive `StateFlow` streams.
- **Domain Layer** (`com.example.domain.*`): Immutable domain models and pure `GridPlacementEngine` for collision detection and widget resizing.
- **Data Layer** (`com.example.data.*`): Room (`NovaSphereDatabase`, `LauncherDao`), Jetpack DataStore (`SettingsDataStore`), repositories (`InstalledAppsRepository`, `HomeLayoutRepository`), and JSON `BackupManager` + `LayoutBackupWorker`.
- **Android Platform Integration** (`com.example.launcher.*`): `WidgetHostManager`, `IconPackManager`, `PrivacyShieldManager`, `AppIconCache`, `SystemActionHelper`, and optional `NovaDeviceAdminReceiver`.

## Permissions & Android Limitations

- **No Root Required**: All launcher, widget, biometric, and wallpaper features rely exclusively on supported Android SDK APIs.
- **Zero Storage Permissions**: Custom wallpaper picking uses Android's `PickVisualMedia` Photo Picker, and Backup/Restore uses Storage Access Framework (`CreateDocument` / `OpenDocument`).
- **Package Visibility**: Uses scoped `<queries>` declarations in `AndroidManifest.xml` for launchable activities, AppWidget providers, and third-party icon packs instead of `QUERY_ALL_PACKAGES`.
- **Optional Permissions**:
  - `READ_CONTACTS`: Requested at runtime only if the user opts into Contacts Search.
  - Device Administrator (`force-lock`): Disabled by default; only enabled if the user explicitly opts into Double-Tap-to-Lock in **Settings → Gestures**.
- **Android Platform Notes**:
  - App Shortcuts (`LauncherApps.getShortcuts`) become available once Indradhanush is set as the device's default Home app.
  - Real-time GPU wallpaper blur requires Android 12 (API 31+).
  - Android security restricts restoring third-party AppWidget IDs across fresh installs or different devices; layouts, apps, folders, and settings restore completely.

## Build Instructions

- **Minimum SDK**: Android 8.0 (API 26)
- **Target / Compile SDK**: API 36
- **Build Debug APK**:
  ```bash
  gradle :app:assembleDebug
  ```
- **Run Unit Tests**:
  ```bash
  gradle :app:testDebugUnitTest --tests com.example.GridPlacementEngineTest
  ```
