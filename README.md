# CNC Techno Cart

Android app (Kotlin, Jetpack Compose, Firebase) for buyers and machine-shop suppliers.

## Local setup and secrets

Secrets are **not** in the repo. Create a `local.properties` file in the project root (it is
gitignored) by copying `local.properties.example`, then fill in:

| Key | What it is |
|---|---|
| `CTI_RELEASE_STORE_FILE` | Full path to your release keystore (`.jks`), e.g. `C:/path/to/release-key.jks` |
| `CTI_RELEASE_STORE_PASSWORD` | Keystore password |
| `CTI_RELEASE_KEY_ALIAS` | Key alias inside the keystore |
| `CTI_RELEASE_KEY_PASSWORD` | Key password |
| `MAPS_API_KEY` | Google Maps SDK for Android API key |

Android Studio normally adds `sdk.dir=...` to the same file by itself; leave it there.

Each key can instead be set as an environment variable with the same name (useful on CI).
`local.properties` wins when both are set.

If the values are missing the app still builds: debug builds are unaffected, **release builds are
signed with the debug key** (Gradle prints a warning), and Google Maps shows no tiles until
`MAPS_API_KEY` is set.

Build: `./gradlew assembleDebug` (or `assembleRelease` once the signing values are in place).

## Firebase rules

See [FIREBASE_RULES.md](FIREBASE_RULES.md) for how to publish the Firestore and Storage rules.
