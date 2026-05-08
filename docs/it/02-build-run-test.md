# 02 — Build, esecuzione, test

> Vedi anche: [01 — Panoramica](01-overview.md), [11 — Dipendenze](11-dependencies.md).

Questo capitolo è un ricettario per uno sviluppatore che non ha mai usato Gradle (un build tool
del mondo JVM, all'incirca l'equivalente di npm + webpack lato Node, ma per Java/Kotlin/Android).

## Prerequisiti

- JDK 11 o superiore (le `compileOptions` di Gradle puntano a Java 11 — `app/build.gradle.kts:64-67`).
- Android SDK con la platform 36 installata.
- Un dispositivo collegato o un emulatore in esecuzione per gli script di installazione e
  strumentazione.
- Facoltativo: un file `keystore.properties` nella radice del repository per firmare le build di
  release (vedi *Firma* più sotto). Senza questo file la build di release rimane non firmata.

La prima invocazione di `./gradlew` scarica la distribuzione Gradle dichiarata in
`gradle/wrapper/gradle-wrapper.properties`: è un comportamento normale.

## Comandi Gradle più comuni

```bash
./gradlew assembleDebug                      # produce app/build/outputs/apk/debug/app-debug.apk
./gradlew assembleRelease                    # produce l'APK di release (firmato se il keystore è disponibile)
./gradlew test                               # unit test sulla JVM (non serve un dispositivo)
./gradlew connectedAndroidTest               # test strumentati su dispositivo/emulatore reale
./gradlew test --tests "com.davideccia.myvehicles.ExampleUnitTest"   # singola classe di test
./gradlew clean                              # cancella app/build/
./gradlew dependencyUpdates                  # segnala versioni più recenti delle dipendenze dichiarate
```

## Script di supporto

| Script | Cosa fa |
|--------|---------|
| `scripts/build_and_install.sh` | Build dell'APK di debug, esecuzione degli unit test, installazione sul dispositivo collegato. |
| `scripts/no_test_build_and_install.sh` | Come sopra, ma senza eseguire i test. |
| `scripts/release.sh` | Incrementa `versionName`/`versionCode`, crea un tag git e produce un APK di release. |

Sono semplici wrapper di comodità: tutto ciò che fanno è riproducibile con i comandi Gradle puri
visti sopra.

## Firma

`app/build.gradle.kts:9-47` legge quattro chiavi da `keystore.properties` nella radice del
repository: `storeFile`, `storePassword`, `keyAlias`, `keyPassword`. Il `signingConfig` di
release viene registrato solo se **tutte e quattro** sono presenti e il file esiste. Se manca
qualcosa, il task `assembleRelease` ha comunque successo ma produce un APK non firmato. Il file
del keystore (`release.jks`) è committato nel repository; il file `.properties` contiene le
password e **non deve** essere distribuito.

## Build type

| Build type | Suffisso | Minify | Firma |
|------------|----------|--------|-------|
| `debug` | `-debug` aggiunto al `versionName` | disattivato | keystore di debug (automatico) |
| `release` | nessuno | disattivato (`isMinifyEnabled = false`) | configurazione di release se disponibile |

Le regole ProGuard/R8 stanno in `app/proguard-rules.pro` ma non sono attive in nessuno dei due
build type.

## BuildConfig

`buildFeatures { buildConfig = true }` (`app/build.gradle.kts:68-71`) genera a tempo di
compilazione la costante `BuildConfig.VERSION_NAME`. `BackupRepository` la legge (riga 46) per
negoziare la compatibilità del payload con l'agente remoto — vedi
[09 — Integrazioni esterne](09-external-integrations.md).

## Test

Gli unit test stanno sotto `app/src/test/`, quelli strumentati sotto `app/src/androidTest/`. Il
progetto include un esempio banale per ciascuna categoria (`ExampleUnitTest`,
`ExampleInstrumentedTest`): il codice di produzione non è coperto da test e nel repository non
c'è nessuna configurazione di CI.
