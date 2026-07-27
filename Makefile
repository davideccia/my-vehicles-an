# NB: macOS ships GNU Make 3.81 — no .ONESHELL, no .SHELLFLAGS.
# Multi-line logic therefore lives in a `define` block run as one `bash -c`.
SHELL := /bin/bash
.DEFAULT_GOAL := help

.PHONY: help debug release-apk test connected-test install clean deps-updates build-install quick-install release

help: ## Show this help
	@grep -hE '^[a-z-]+:.*?## ' $(MAKEFILE_LIST) | awk -F':.*?## ' '{printf "  \033[0;36m%-16s\033[0m %s\n", $$1, $$2}'

debug: ## Build debug APK
	./gradlew assembleDebug

release-apk: ## Build release APK
	./gradlew assembleRelease

test: ## Run unit tests
	./gradlew test

connected-test: ## Run instrumented tests (requires device)
	./gradlew connectedAndroidTest

install: ## Install debug APK on connected device
	./gradlew installDebug

clean: ## Clean build outputs
	./gradlew clean

deps-updates: ## Check for dependency updates
	./gradlew dependencyUpdates

build-install: test debug connected-test install ## Test, build and install on device
	@echo "==> Done."

quick-install: debug install ## Build and install, skipping tests
	@echo "==> Done."

release: ## Interactive release: bump version, test, signed APK, git tag [SKIP_TESTS=1] [NO_TAG=1]
	@bash -c "$$RELEASE_SCRIPT"

define RELEASE_SCRIPT
set -euo pipefail

BUILD_GRADLE="app/build.gradle.kts"
KEYSTORE_PROPS="keystore.properties"
RED='\033[0;31m'; GREEN='\033[0;32m'; YELLOW='\033[1;33m'; CYAN='\033[0;36m'; NC='\033[0m'

info()    { echo -e "$${CYAN}==>$${NC} $$*"; }
success() { echo -e "$${GREEN}✓$${NC} $$*"; }
warn()    { echo -e "$${YELLOW}⚠$${NC} $$*"; }
error()   { echo -e "$${RED}✗ ERRORE:$${NC} $$*" >&2; exit 1; }
get_version_code() { grep 'versionCode' "$$BUILD_GRADLE" | grep -oE '[0-9]+' | head -1; }
get_version_name() { grep 'versionName' "$$BUILD_GRADLE" | grep -oE '"[^"]+"' | tr -d '"' | head -1; }

echo ""
echo -e "$${CYAN}┌────────────────────────────────┐$${NC}"
echo -e "$${CYAN}│     MyVehicles Release Tool    │$${NC}"
echo -e "$${CYAN}└────────────────────────────────┘$${NC}"
echo ""

# 1. Git status
if [[ -n "$$(git status --porcelain)" ]]; then
    warn "Ci sono modifiche non committate:"
    git status --short
    echo ""
    read -rp "Continuare comunque? [s/N]: " FORCE
    [[ "$$FORCE" =~ ^[sS]$$ ]] || exit 0
fi

# 2. Keystore
if [[ -f "$$KEYSTORE_PROPS" ]]; then
    success "keystore.properties trovato."
else
    warn "keystore.properties non trovato. Configurazione richiesta."
    echo ""
    read -rp "Percorso del file keystore (es. /path/to/release.jks): " KS_FILE
    [[ -z "$$KS_FILE" ]] && error "Percorso keystore obbligatorio."
    if [[ ! -f "$$KS_FILE" ]]; then
        echo ""
        warn "File keystore non trovato. Vuoi crearne uno nuovo? [s/N]"
        read -rp "> " CREATE_KS
        if [[ "$$CREATE_KS" =~ ^[sS]$$ ]]; then
            read -rp "Key alias (es. mykey): " NEW_ALIAS
            keytool -genkey -v -keystore "$$KS_FILE" -alias "$$NEW_ALIAS" \
                -keyalg RSA -keysize 2048 -validity 10000 \
                || error "Impossibile creare il keystore."
            success "Keystore creato: $$KS_FILE"
        else
            error "Keystore non trovato: $$KS_FILE"
        fi
    fi
    read -rp "Store password: " -s KS_STORE_PASS; echo ""
    read -rp "Key alias: " KS_ALIAS
    read -rp "Key password: " -s KS_KEY_PASS; echo ""
    printf 'storeFile=%s\nstorePassword=%s\nkeyAlias=%s\nkeyPassword=%s\n' \
        "$$KS_FILE" "$$KS_STORE_PASS" "$$KS_ALIAS" "$$KS_KEY_PASS" > "$$KEYSTORE_PROPS"
    success "keystore.properties creato."
fi

# 3. Bump versione
current_code=$$(get_version_code)
current_name=$$(get_version_name)
major=$$(echo "$$current_name" | cut -d. -f1)
minor=$$(echo "$$current_name" | cut -d. -f2)
patch=$$(echo "$$current_name" | cut -d. -f3)
echo ""
echo -e "Versione attuale: $${YELLOW}$${current_name} (code: $${current_code})$${NC}"
echo ""
echo "Seleziona il tipo di bump:"
echo "  1) patch  → $${major}.$${minor}.$$((patch + 1))"
echo "  2) minor  → $${major}.$$((minor + 1)).0"
echo "  3) major  → $$((major + 1)).0.0"
echo "  4) manuale"
echo "  5) nessun bump (mantieni $${current_name})"
echo ""
read -rp "Scelta [1-5]: " BUMP_CHOICE
case "$$BUMP_CHOICE" in
    1) NEW_NAME="$${major}.$${minor}.$$((patch + 1))" ;;
    2) NEW_NAME="$${major}.$$((minor + 1)).0" ;;
    3) NEW_NAME="$$((major + 1)).0.0" ;;
    4) read -rp "Nuova versione name (es. 1.2.3): " NEW_NAME
       [[ -z "$$NEW_NAME" ]] && error "Versione name obbligatoria." ;;
    5|"") NEW_NAME="$$current_name" ;;
    *) error "Scelta non valida." ;;
esac
NEW_CODE=$$(echo "$$NEW_NAME" | tr -d '.')
if [[ "$$NEW_NAME" != "$$current_name" || "$$NEW_CODE" != "$$current_code" ]]; then
    sed -i '' "s/versionCode = $$current_code/versionCode = $$NEW_CODE/" "$$BUILD_GRADLE"
    sed -i '' "s/versionName = \"$$current_name\"/versionName = \"$$NEW_NAME\"/" "$$BUILD_GRADLE"
    success "Versione aggiornata → $${NEW_NAME} (code: $${NEW_CODE})"
else
    success "Versione invariata → $${NEW_NAME} (code: $${NEW_CODE})"
fi

# 4. Test
if [[ -z "$${SKIP_TESTS:-}" ]]; then
    info "Esecuzione unit test..."
    ./gradlew test || error "Unit test falliti. Usa SKIP_TESTS=1 per saltarli."
    success "Unit test superati."

    devices=$$(adb devices 2>/dev/null | grep -c "device$$" || true)
    if [[ "$$devices" -eq 0 ]]; then
        warn "Nessun dispositivo connesso, test strumentali saltati."
        warn "Collega il telefono via USB e riprova, oppure usa SKIP_TESTS=1."
        echo ""
        read -rp "Continuare senza test su dispositivo? [s/N]: " SKIP_DEVICE
        [[ "$$SKIP_DEVICE" =~ ^[sS]$$ ]] || exit 0
    else
        info "Dispositivo trovato. Esecuzione test strumentali..."
        ./gradlew connectedAndroidTest || error "Test strumentali falliti. Usa SKIP_TESTS=1 per saltarli."
        success "Test strumentali superati."
    fi
else
    warn "Test saltati (SKIP_TESTS=1)."
fi

# 5. Build APK firmato
info "Build Release APK..."
./gradlew assembleRelease
success "APK generato."

# 6. Rinomina APK
version_name=$$(get_version_name)
apk_src="app/build/outputs/apk/release/app-release.apk"
apk_path="app/build/outputs/apk/release/my-vehicles_$$(echo "$$version_name" | tr '.' '-').apk"
[[ -f "$$apk_src" ]] && mv "$$apk_src" "$$apk_path" || true

# 7. Git tag
tag="v$${version_name}"
if [[ -z "$${NO_TAG:-}" ]]; then
    if git rev-parse "$$tag" &>/dev/null; then
        warn "Tag $$tag esiste già, saltato."
    else
        git add "$$BUILD_GRADLE"
        git commit -m "chore(release): bump version to $${version_name}" 2>/dev/null || true
        git tag -a "$$tag" -m "Release $${version_name}"
        success "Tag git creato: $$tag"
        echo ""
        warn "Per pubblicare il tag: git push origin $$tag"
    fi
fi

# 8. Riepilogo
echo ""
echo -e "$${GREEN}┌─── Release completata ─────────────────────────────┐$${NC}"
echo -e "$${GREEN}│$${NC} Versione: $${YELLOW}$${version_name}$${NC}"
[[ -f "$$apk_path" ]] && echo -e "$${GREEN}│$${NC} APK:      $${apk_path}" || true
echo -e "$${GREEN}└────────────────────────────────────────────────────┘$${NC}"
echo ""
endef
export RELEASE_SCRIPT
