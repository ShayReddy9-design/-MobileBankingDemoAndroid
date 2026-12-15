# MobileBankingDemoAndroid

Android (Kotlin + Jetpack Compose) re-implementation of the iOS **MobileBankingDemoApp**
(Diebold Nixdorf cardless-ATM demo). Built from the compiled iOS bundle only (no source existed),
so behaviour was reconstructed from screen names, class/selector names, config keys and localized strings.

## Open & run
1. Open this folder in **Android Studio (Koala or newer)**; let Gradle sync (it creates the Gradle wrapper).
2. Run on a device/emulator (minSdk 26). Camera + biometrics work best on a real device.
3. Fastest first run: Login screen -> gear icon -> switch on **Demo mode** (no server needed), go back.

## iOS -> Android mapping
| iOS | Android |
|---|---|
| Settings.bundle/Root.plist (same keys + defaults) | `config/AppConfig.kt` + in-app `SettingsScreen` |
| DNOpenIdConnectWrapper / AppAuth-iOS | `auth/OidcManager.kt` + AppAuth-Android, redirect `mbda://localhost/...` |
| TMOMApi + AFNetworking + JSONModel | `data/TmOmApi.kt` (Retrofit/OkHttp/kotlinx.serialization), same `Dn-Tm-Omapi-*` headers |
| DNKeychainWrapper | `security/SecureStore.kt` (Keystore-backed EncryptedSharedPreferences) |
| Touch ID / Face ID | `security/BiometricAuth.kt` (BiometricPrompt) |
| ZXingObjC (generate/scan QR) | ZXing core + CameraX + ML Kit |
| MainStoryboard view controllers | `ui/Screens.kt`, `ui/AppRoot.kt` navigation |
| Localizable.strings en/de/fr | `res/values*/strings.xml` (all 400+ keys converted) |
| Apple Maps directions | `geo:` intent (any maps app) |

## Must verify against your backend
- **REST paths in `TmOmApi.kt` are assumptions** (the binary has operation names, not URL templates). Fix them from your tm-om-api v4 OpenAPI spec, and align request/response field names in `data/Models.kt`.
- `OidcManager` uses the ID token as the session token; switch to the access token if your API expects it.
- Basic-auth login (used when OpenID is off) is a guess at what `createBasicAuthToken` did.
- The OpenID client ID/tenant defaults are copied from the iOS settings; the client secret is intentionally blank.
- Not implemented (present in the iOS binary, not part of the visible flow): BLE transaction list, speech/Siri, push-notification registration (FCM would be needed), diagnostics upload, standing orders, branch/split deposits, transfers, password change, WebSocket (jetfire) channel.
- `android:usesCleartextTraffic="true"` mirrors the iOS ATS exception; turn it off for production.
- The launcher icon is a placeholder (the iOS icon is in Apple's CgBI format); replace it.
