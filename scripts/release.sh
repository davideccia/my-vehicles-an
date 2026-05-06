#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"

BUILD_GRADLE="app/build.gradle.kts"
KEYSTORE_PROPS="keystore.properties"

# ─── Colori ───────────────────────────────────────────────────────────────────
RED='\033[0;31m'; GREEN='\033[0;32m'; YELLOW='\033[1;33m'; CYAN='\033[0;36m'; NC='\033[0m'
info()    { echo -e "${CYAN}==>${NC} $*"; }
success() { echo -e "${GREEN}✓${NC} $*"; }
warn()    { echo -e "${YELLOW}⚠${NC} $*"; }
error()   { echo -e "${RED}✗ ERRORE:${NC} $*" >&2; exit 1; }

# ─── Keystore ─────────────────────────────────────────────────────────────────
setup_keystore() {
    if [[ -f "$KEYSTORE_PROPS" ]]; then
        success "keystore.properties trovato."
        return
    fi

    warn "keystore.properties non trovato. Configurazione richiesta."
    echo ""

    read -rp "Percorso del file keystore (es. /path/to/release.jks): " KS_FILE
    [[ -z "$KS_FILE" ]] && error "Percorso keystore obbligatorio."

    if [[ ! -f "$KS_FILE" ]]; then
        echo ""
        warn "File keystore non trovato. Vuoi crearne uno nuovo? [s/N]"
        read -rp "> " CREATE_KS
        if [[ "$CREATE_KS" =~ ^[sS]$ ]]; then
            read -rp "Key alias (es. mykey): " NEW_ALIAS
            keytool -genkey -v \
                -keystore "$KS_FILE" \
                -alias "$NEW_ALIAS" \
                -keyalg RSA -keysize 2048 -validity 10000 \
                || error "Impossibile creare il keystore."
            success "Keystore creato: $KS_FILE"
        else
            error "Keystore non trovato: $KS_FILE"
        fi
    fi

    read -rp "Store password: " -s KS_STORE_PASS; echo ""
    read -rp "Key alias: " KS_ALIAS
    read -rp "Key password: " -s KS_KEY_PASS; echo ""

    cat > "$KEYSTORE_PROPS" <<EOF
storeFile=$KS_FILE
storePassword=$KS_STORE_PASS
keyAlias=$KS_ALIAS
keyPassword=$KS_KEY_PASS
EOF
    success "keystore.properties creato."
}

# ─── Versione corrente ─────────────────────────────────────────────────────────
get_version_code() { grep 'versionCode' "$BUILD_GRADLE" | grep -oE '[0-9]+' | head -1; }
get_version_name() { grep 'versionName' "$BUILD_GRADLE" | grep -oE '"[^"]+"' | tr -d '"' | head -1; }

# ─── Bump versione ─────────────────────────────────────────────────────────────
bump_version() {
    local current_code; current_code=$(get_version_code)
    local current_name; current_name=$(get_version_name)

    echo ""
    echo -e "Versione attuale: ${YELLOW}${current_name} (code: ${current_code})${NC}"
    echo ""
    echo "Seleziona il tipo di bump:"
    echo "  1) patch  → ${current_name%.*}.$((${current_name##*.} + 1))"
    echo "  2) minor  → ${current_name%%.*}.$(($(echo "$current_name" | cut -d. -f2) + 1)).0"
    echo "  3) major  → $((${current_name%%.*} + 1)).0.0"
    echo "  4) manuale"
    echo "  5) nessun bump (mantieni ${current_name})"
    echo ""
    read -rp "Scelta [1-5]: " BUMP_CHOICE

    case "$BUMP_CHOICE" in
        1)
            local patch="${current_name##*.}"
            NEW_NAME="${current_name%.*}.$((patch + 1))"
            ;;
        2)
            local major minor
            major=$(echo "$current_name" | cut -d. -f1)
            minor=$(echo "$current_name" | cut -d. -f2)
            NEW_NAME="${major}.$((minor + 1)).0"
            ;;
        3)
            local major
            major=$(echo "$current_name" | cut -d. -f1)
            NEW_NAME="$((major + 1)).0.0"
            ;;
        4)
            read -rp "Nuova versione name (es. 1.2.3): " NEW_NAME
            [[ -z "$NEW_NAME" ]] && error "Versione name obbligatoria."
            ;;
        5|"")
            NEW_NAME="$current_name"
            ;;
        *)
            error "Scelta non valida."
            ;;
    esac

    NEW_CODE=$(echo "$NEW_NAME" | tr -d '.')

    if [[ "$NEW_NAME" != "$current_name" || "$NEW_CODE" != "$current_code" ]]; then
        sed -i '' "s/versionCode = $current_code/versionCode = $NEW_CODE/" "$BUILD_GRADLE"
        sed -i '' "s/versionName = \"$current_name\"/versionName = \"$NEW_NAME\"/" "$BUILD_GRADLE"
        success "Versione aggiornata → ${NEW_NAME} (code: ${NEW_CODE})"
    else
        success "Versione invariata → ${NEW_NAME} (code: ${NEW_CODE})"
    fi
}

# ─── Flags ────────────────────────────────────────────────────────────────────
SKIP_TESTS=false
GIT_TAG=true

parse_args() {
    while [[ $# -gt 0 ]]; do
        case "$1" in
            --skip-tests) SKIP_TESTS=true ;;
            --no-tag)     GIT_TAG=false ;;
            *) warn "Opzione sconosciuta: $1" ;;
        esac
        shift
    done
}

# ─── Main ──────────────────────────────────────────────────────────────────────
main() {
    parse_args "$@"

    echo ""
    echo -e "${CYAN}┌────────────────────────────────┐${NC}"
    echo -e "${CYAN}│     MyVehicles Release Tool     │${NC}"
    echo -e "${CYAN}└────────────────────────────────┘${NC}"
    echo ""

    # 1. Verifica git status
    if [[ -n "$(git status --porcelain)" ]]; then
        warn "Ci sono modifiche non committate:"
        git status --short
        echo ""
        read -rp "Continuare comunque? [s/N]: " FORCE
        [[ "$FORCE" =~ ^[sS]$ ]] || exit 0
    fi

    # 2. Keystore
    setup_keystore

    # 3. Versione
    bump_version

    # 4. Unit test
    if [[ "$SKIP_TESTS" == false ]]; then
        info "Esecuzione unit test..."
        ./gradlew test || error "Unit test falliti. Usa --skip-tests per saltarli."
        success "Unit test superati."
    else
        warn "Unit test saltati (--skip-tests)."
    fi

    # 5. Test su dispositivo fisico
    if [[ "$SKIP_TESTS" == false ]]; then
        local devices
        devices=$(adb devices 2>/dev/null | grep -v "List of" | grep "device$" | wc -l | tr -d ' ')
        if [[ "$devices" -eq 0 ]]; then
            warn "Nessun dispositivo connesso, test strumentali saltati."
            warn "Collega il telefono via USB e riprova, oppure usa --skip-tests."
            echo ""
            read -rp "Continuare senza test su dispositivo? [s/N]: " SKIP_DEVICE
            [[ "$SKIP_DEVICE" =~ ^[sS]$ ]] || exit 0
        else
            info "Dispositivo trovato. Esecuzione test strumentali..."
            ./gradlew connectedAndroidTest || error "Test strumentali falliti. Usa --skip-tests per saltarli."
            success "Test strumentali superati."
        fi
    fi

    # 5. Build APK firmato
    info "Build Release APK..."
    ./gradlew assembleRelease
    success "APK generato."

    # 6. Rinomina APK
    local version_name; version_name=$(get_version_name)
    local apk_src="app/build/outputs/apk/release/app-release.apk"
    local apk_name="my-vehicles_$(echo "$version_name" | tr '.' '-').apk"
    local apk_path="app/build/outputs/apk/release/${apk_name}"
    [[ -f "$apk_src" ]] && mv "$apk_src" "$apk_path"

    # 7. Git tag
    local tag="v${version_name}"

    if [[ "$GIT_TAG" == true ]]; then
        if git rev-parse "$tag" &>/dev/null 2>&1; then
            warn "Tag $tag esiste già, saltato."
        else
            git add "$BUILD_GRADLE"
            git commit -m "chore(release): bump version to ${version_name}" 2>/dev/null || true
            git tag -a "$tag" -m "Release ${version_name}"
            success "Tag git creato: $tag"
            echo ""
            warn "Per pubblicare il tag: git push origin $tag"
        fi
    fi

    # 8. Riepilogo
    echo ""
    echo -e "${GREEN}┌─── Release completata ─────────────────────────────┐${NC}"
    echo -e "${GREEN}│${NC} Versione: ${YELLOW}${version_name}${NC}"
    [[ -f "$apk_path" ]] && echo -e "${GREEN}│${NC} APK:      ${apk_path}"
    echo -e "${GREEN}└────────────────────────────────────────────────────┘${NC}"
    echo ""
}

main "$@"
