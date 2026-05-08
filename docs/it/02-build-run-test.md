# 02 — Build, Run, Test

> Vedi anche: [01 — Panoramica](01-overview.md), [11 — Dipendenze](11-dependencies.md).

Un ricettario per chi non ha mai usato Gradle (≈ build tool del mondo JVM, grossomodo
l'equivalente di `npm` + `webpack` ma per Java/Kotlin/Android).

## Prerequisiti

- JDK 11 o superiore (`compileOptions` punta a Java 11 — `app/build.gradle.kts:64-67`).
- Android SDK con piattaforma 36 installata.
- Un device collegato o un emulatore in esecuzione per gli script di install/test strumentati.
- Opzionale: un file `keystore.properties` nella root del repo per firmare la build di release
  (vedi *Firma* sotto). Senza, la release rimane non firmata.

La prima invocazione di `./gradlew` scarica la distribuzione Gradle dichiarata in
`gradle/wrapper/gradle-wrapper.properties`; è normale.

## Comandi Gradle comuni

```bash
./gradlew assembleDebug                      # produce app/build/outputs/apk/debug/app-debug.apk
./gradlew assembleRelease                    # produce l'APK di release (firmato se la keystore è presente)
./gradlew test                               # unit test JVM (nessun device richiesto)
./gradlew connectedAndroidTest               # test strumentati su device/emulatore
./gradlew test --tests "com.davideccia.myvehicles.ExampleUnitTest"   # singola classe di test
./gradlew clean                              # cancella app/build/
./gradlew dependencyUpdates                  # report sulle versioni più recenti
```

## Script di supporto

| Script | Cosa fa |
|--------|---------|
| `scripts/build_and_install.sh` | Build debug, esegue gli unit test, installa sul device collegato. |
| `scripts/no_test_build_and_install.sh` | Come sopra, ma salta i test. |
| `scripts/release.sh` | Bumpa `versionName`/`versionCode`, crea il tag git, builda l'APK release. |

Sono wrapper di comodità: tutto si replica con i comandi Gradle puri qui sopra.

## Firma

`app/build.gradle.kts:9-47` legge quattro chiavi da `keystore.properties` nella root: `storeFile`,
`storePassword`, `keyAlias`, `keyPassword`. Il `signingConfig` di release è registrato **solo se
tutte e quattro** sono presenti e il file esiste. Se mancano, `assembleRelease` produce comunque
un APK ma non firmato. Il file della keystore (`release.jks`) è in repo; il `.properties` con le
password **non** va distribuito.

## Build types

| Tipo di build | Suffisso | Minify | Firma |
|---------------|----------|--------|-------|
| `debug` | `-debug` aggiunto a `versionName` | off | keystore di debug (auto) |
| `release` | nessuno | off (`isMinifyEnabled = false`) | config di release se disponibile |

Le regole ProGuard/R8 stanno in `app/proguard-rules.pro` ma non sono attive in nessuna build.

## BuildConfig

`buildFeatures { buildConfig = true }` (`app/build.gradle.kts:68-71`) genera
`BuildConfig.VERSION_NAME` a compile-time. `BackupRepository` lo legge (riga 46) per negoziare la
compatibilità del payload con l'agente remoto — vedi [09 — Integrazioni esterne](09-external-integrations.md).

## Test

Gli unit test stanno in `app/src/test/`; quelli strumentati in `app/src/androidTest/`. Il
progetto include solo un esempio banale per ciascun gruppo (`ExampleUnitTest`,
`ExampleInstrumentedTest`) — il codice di produzione non è coperto da test e non c'è
configurazione CI nel repo.
