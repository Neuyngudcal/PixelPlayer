#!/usr/bin/env bash
# Checks lines ADDED in the current change set against the project standards
# (AGENTS.md §3, docs/standards/*). Existing legacy code is not reported, except for the motion rules:
# those hold for the whole app, so they always check every file.
#
# Usage:
#   scripts/check-standards.sh            # diff vs merge-base with origin/main (or HEAD), incl. uncommitted + untracked
#   scripts/check-standards.sh <base-ref> # diff vs an explicit ref
#
# Suppress a finding on a specific line by adding `// Legacy: <reason>` to that same line
# (`// Motion: <reason>` for an endless loop, or motion that follows the music or a finger).
# Exit code: 1 if any ERROR, 0 otherwise (WARNs do not fail).

set -euo pipefail
cd "$(git rev-parse --show-toplevel)"

base="${1:-}"
if [[ -z "$base" ]]; then
  for candidate in origin/main origin/master main master; do
    if git rev-parse --verify -q "$candidate" >/dev/null; then
      base="$(git merge-base HEAD "$candidate")"
      break
    fi
  done
  base="${base:-HEAD}"
fi

# Collect "path:line-content" for every added line in .kt/.kts (tracked diff + untracked files).
added="$(
  {
    git diff --unified=0 --no-color "$base" -- '*.kt' '*.kts' |
      awk '/^\+\+\+ /{ file = substr($0, 7); next } /^\+/{ print file ":" substr($0, 2) }'
    git ls-files --others --exclude-standard -- '*.kt' '*.kts' |
      while IFS= read -r f; do sed "s|^|${f}:|" "$f"; done
  } | grep -v 'Legacy:' | grep -vE '^[^:]*:[[:space:]]*(//|/?\*)' || true
)"

if [[ -z "$added" ]]; then
  echo "check-standards: no added Kotlin lines vs ${base:0:12}; checking the motion rules only."
fi

errors=0
warnings=0

# check <ERROR|WARN> <message> <regex> [exclude-path-regex]
check() {
  local level="$1" message="$2" regex="$3" exclude="${4:-^$}"
  local hits
  hits="$(printf '%s\n' "$added" | grep -E -- "$regex" | grep -vE -- "^(${exclude})" || true)"
  [[ -z "$hits" ]] && return 0
  local count
  count="$(printf '%s\n' "$hits" | wc -l | tr -d ' ')"
  echo "${level}: ${message} (${count})"
  printf '%s\n' "$hits" | head -n 10 | sed 's/^/    /'
  if [[ "$level" == "ERROR" ]]; then errors=$((errors + count)); else warnings=$((warnings + count)); fi
}

TESTS='[^:]*/src/(test|androidTest)/'
TESTS_OR_BENCH="${TESTS}|baselineprofile/"

# --- Architecture / async -----------------------------------------------------------------------
check ERROR "LiveData is not used — expose StateFlow" '\b(Mutable)?LiveData\b'
check ERROR "Use collectAsStateWithLifecycle() instead of collectAsState()" '\.collectAsState\('
check ERROR "GlobalScope is forbidden — inject @AppScope CoroutineScope" '\bGlobalScope\b'
check ERROR "runBlocking is forbidden outside tests" '\brunBlocking\b' "$TESTS_OR_BENCH"
check ERROR "Thread.sleep is forbidden outside tests — use delay()" '\bThread\.sleep\(' "$TESTS_OR_BENCH"
check ERROR "kapt is not used — use KSP" '(\bkapt\(|kotlin-kapt|id\("kapt"\))'
check ERROR "Hardcoded dependency version — use gradle/libs.versions.toml" '(implementation|api|ksp)\("[^"]+:[^"]+:[0-9]'

# --- Logging / libraries ------------------------------------------------------------------------
check ERROR "Use Timber instead of android.util.Log" 'import android\.util\.Log$'
check WARN  "println in production code — use Timber" ':\s*println\(' "$TESTS"
check ERROR "Compose Material 2 is not used — use material3" 'import androidx\.compose\.material\.([A-Z]|pullrefresh|ripple)'
check ERROR "Unsupported image library (project uses Coil 2 via SmartImage)" 'import (coil3\.|com\.bumptech\.glide|com\.squareup\.picasso)'
check WARN  "Gson for new code — prefer kotlinx.serialization (Gson only in backup/Retrofit/Room converters)" 'import com\.google\.gson\.'
check WARN  "New SharedPreferences usage — use a DataStore *PreferencesRepository" 'getSharedPreferences\('
check WARN  "Type-safe navigation routes are not used — add a Screen entry" 'composable<'

# --- UI ------------------------------------------------------------------------------------------
check ERROR "Hardcoded UI text — use stringResource(R.string.…)" '\bText\(\s*"' "$TESTS"
check WARN  "Hardcoded color — use MaterialTheme.colorScheme roles" '\bColor\(0x' "$TESTS|[^:]*/ui/theme/|[^:]*WearThemePalette"
check WARN  "isSystemInDarkTheme() in a component — use LocalPixelPlayDarkTheme.current" 'isSystemInDarkTheme\(\)' "$TESTS|[^:]*/ui/theme/"
check WARN  "New AbsoluteSmoothCornerShape instance — prefer ShapeCache.smoothXX" 'AbsoluteSmoothCornerShape\(' "[^:]*/ui/theme/ShapeCache\.kt"
check WARN  "Direct AsyncImage — use SmartImage" '\bAsyncImage\(' "[^:]*/SmartImage\.kt"
check WARN  "Direct performHapticFeedback — use performAppHapticFeedback(LocalAppHapticsConfig.current, …)" '\.performHapticFeedback\(' "[^:]*/presentation/utils/AppHaptics\.kt"

# --- Motion (whole app, not only added lines) -----------------------------------------------------
# Every duration, easing and spring comes from AppMotion, MaterialTheme.motionScheme or a helper in
# ContentTransitions.kt / Transitions.kt (docs/standards/UI_UX_STANDARDS.md §6). These files are exempt
# because they define those values or follow a finger, a fling or the music.
APP_SRC='app/src/main/java/com/theveloper/pixelplay'
MOTION_EXEMPT="$APP_SRC/(ui/theme/AppMotion|presentation/components/(RoundedParallaxCarousell|lyrics/MornyeLyricsMotion|snapping/LazyListSnapper|scoped/(SheetMotionController|[A-Za-z]*GestureHandler)))\.kt"

# check_motion <message> <regex>: one line each. `// Motion: <reason>` on the line allows it.
check_motion() {
  local message="$1" regex="$2" hits count
  hits="$(git grep --untracked -nE -e "$regex" -- "$APP_SRC" |
    grep -vE 'Motion:|Legacy:' | grep -vE '^[^:]*:[0-9]+:([[:space:]]*(//|/?\*)|import )' |
    grep -vE "^(${MOTION_EXEMPT}):" || true)"
  [[ -z "$hits" ]] && return 0
  count="$(printf '%s\n' "$hits" | wc -l | tr -d ' ')"
  echo "ERROR: ${message} (${count})"
  printf '%s\n' "$hits" | head -n 10 | sed 's/^/    /'
  errors=$((errors + count))
}

check_motion "Hand-written duration — use AppMotion.DURATION_* / AppMotion.emphasized()" '\btween(<[^(]*>)?\([[:space:]]*[0-9]|\b(durationMillis|delayMillis)[[:space:]]*=[[:space:]]*[0-9]'
check_motion "Hand-written easing — use AppMotion.Easing*" '\bCubicBezierEasing\(|\b(FastOutSlowIn|LinearOutSlowIn|FastOutLinearIn)Easing\b'
check_motion "Hand-written spring — use MaterialTheme.motionScheme.*Spec() or AppMotion.headerSnap()" '\bspring(<[^(]*>)?\(|\bdampingRatio[[:space:]]*=[[:space:]]*(Spring|[0-9])'
check_motion "Crossfade overlaps old and new content — use AnimatedContent with contentSwitch()" '\bCrossfade\('

# AnimatedContent without its own transitionSpec falls back to Compose's default, which overlaps.
no_spec="$(git ls-files --cached --others --exclude-standard -- "$APP_SRC" | grep '\.kt$' | xargs awk '
  function flush() { if (open && !found) print file ":" start ": AnimatedContent("; open = 0 }
  FNR == 1 { flush(); file = FILENAME }
  /^[[:space:]]*\/\// { next }
  !open && /(^|[^A-Za-z.])AnimatedContent(<[^(]*>)?\(/ && !/Motion:|Legacy:|^import/ { open = 1; found = 0; depth = 0; start = FNR }
  open {
    if (/transitionSpec/) found = 1
    line = $0; opened = gsub(/\(/, "", line); line = $0; closed = gsub(/\)/, "", line)
    depth += opened - closed
    if (depth <= 0) flush()
  }
  END { flush() }
' || true)"
if [[ -n "$no_spec" ]]; then
  count="$(printf '%s\n' "$no_spec" | wc -l | tr -d ' ')"
  echo "ERROR: AnimatedContent without transitionSpec — pick a helper from ContentTransitions.kt (${count})"
  printf '%s\n' "$no_spec" | head -n 10 | sed 's/^/    /'
  errors=$((errors + count))
fi

# --- Tests ---------------------------------------------------------------------------------------
check ERROR "Mockito is not used — use MockK" 'import org\.mockito'
check WARN  "New JUnit 4 test — use JUnit 5 (org.junit.jupiter.api.Test)" 'import org\.junit\.Test$'

echo
echo "check-standards: ${errors} error(s), ${warnings} warning(s) in lines added since ${base:0:12}."
[[ "$errors" -eq 0 ]]
