# 02 — Build, Esecuzione e Test

> Vedi anche: [01 — Panoramica](01-overview.md) | [11 — Dipendenze](11-dependencies.md)

## Prerequisiti

- **Android Studio Meerkat (2024.1)** o versione successiva, oppure un terminale con l'Android SDK installato.
- **JDK 11** nel `PATH` (o configurato in Android Studio).
- Un dispositivo o emulatore Android con **API 35 o superiore** per i test strumentali e l'installazione.

## Comandi Gradle

Gradle (≈ il build tool del mondo JVM che compila, pacchettizza e testa i progetti Android) viene invocato tramite lo script wrapper `./gradlew` nella radice del repository. Non è necessario installare Gradle separatamente.

| Comando | Cosa fa |
|---------|---------|
| `./gradlew assembleDebug` | Compila e pacchettizza un APK debug |
| `./gradlew assembleRelease` | Compila e pacchettizza un APK release firmato (richiede `keystore.properties`) |
| `./gradlew test` | Esegue tutti i test JVM unitari |
| `./gradlew test --tests "com.davideccia.myvehicles.ExampleUnitTest"` | Esegue una singola classe di test |
| `./gradlew connectedAndroidTest` | Esegue i test strumentali su dispositivo connesso o emulatore |
| `./gradlew installDebug` | Installa l'APK debug sul dispositivo connesso |
| `./gradlew clean` | Elimina tutto l'output di build |
| `./gradlew dependencyUpdates` | Controlla se esistono versioni più recenti delle dipendenze |

## Makefile

Il `Makefile` nella root raccoglie i flussi di lavoro più comuni. `make help` elenca tutti i target.

| Target | Scopo |
|--------|-------|
| `make build-install` | Test unitari → build APK debug → test strumentali → installazione su dispositivo |
| `make quick-install` | Build APK debug → installazione su dispositivo (salta tutti i test) |
| `make release` | Rilascio interattivo: bump versione, test, build APK firmato, tag git |
| `make debug` / `make release-apk` | `assembleDebug` / `assembleRelease` |
| `make test` / `make connected-test` | Test unitari / test strumentali |
| `make install` / `make clean` / `make deps-updates` | Wrapper diretti su `./gradlew` |

### `make release`

Il target di rilascio è interattivo. Esegue:

1. Avvisa se ci sono modifiche non committate e chiede se continuare.
2. Configura `keystore.properties` se non esiste (chiede percorso keystore e password, e può generarne uno nuovo con `keytool`).
3. Chiede se aggiornare la versione (patch / minor / major / manuale / nessuno).
4. Esegue i test unitari e, se è connesso un dispositivo, anche i test strumentali. Entrambi si saltano con `SKIP_TESTS=1`.
5. Esegue `assembleRelease` e rinomina l'APK in `my-vehicles_<versione>.apk`.
6. Crea un tag git annotato `v<versione>` (si salta con `NO_TAG=1`).

## Firma del Release

Le build di rilascio richiedono un file `keystore.properties` nella radice del repository (non versionato):

```
storeFile=/percorso/al/release.jks
storePassword=…
keyAlias=…
keyPassword=…
```

`app/build.gradle.kts` legge questo file e lo collega alla configurazione di firma `release`. Se il file è assente, le build release sono non firmate.

## Configurazione di Build

`app/build.gradle.kts` abilita `BuildConfig` (≈ un oggetto Kotlin generato a tempo di build che espone costanti come `VERSION_NAME` al codice a runtime):

```kotlin
// app/build.gradle.kts, lines 69-72
buildFeatures {
    compose = true
    buildConfig = true
}
```

`BuildConfig` è abilitato in modo che costanti come `VERSION_NAME` siano accessibili a runtime. Nota: la negoziazione della versione con l'agente di backup usa `DB_SCHEMA_VERSION` (il numero intero dello schema Room) anziché `VERSION_NAME`. Vedi [09 — Integrazioni Esterne](09-external-integrations.md).

## Tipi di Test

| Tipo | Comando | Note |
|------|---------|------|
| Test unitari | `./gradlew test` | Eseguiti sulla JVM; non serve un dispositivo Android. Coprono la logica dei ViewModel e i calcoli dei repository. |
| Test strumentali | `./gradlew connectedAndroidTest` | Eseguiti su dispositivo reale o emulatore. Testano i DAO Room e i repository con un database in memoria. Include `AttachmentRepositoryTest` (copia file, sostituzione single-file, cancellazione, esportazione) e `AttachmentViewModelTest` (delega add/remove/export, emissione errori). |

## Debug vs Release

La build debug aggiunge `-debug` al `versionName` (es. `1.4.0-debug`). La minimizzazione (`isMinifyEnabled`) è attualmente disabilitata per le build release. Usa l'APK debug per lo sviluppo quotidiano; usa l'APK release per la distribuzione agli utenti.
