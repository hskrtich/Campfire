# Handoff: server address field (spaces + Enter)

Branch `fix/server-address-input` on the fork (`origin`). Drop this file (its own commit) before
opening an upstream PR. Not yet tried on a device past the first two builds.

## Asks

1. Spaces could be typed into the login screen's server address. They're never valid, so drop
   them as they're typed.
2. Enter in the server address jumped the cursor up to the server name. It should check the
   server and leave the cursor where it is.
3. Follow-ups agreed after two `/code-review` passes:
   - An Enter-started check that finds the server keeps the cursor in the address. Enter again
     moves on to Username.
   - Typing and pausing still auto-advances to Username, as before.
   - Never move toward a username field that doesn't exist. Servers without password login
     (OpenID-only) don't show one.

## Root causes

- **Spaces:** `ServerCard`'s `onValueChange` and `LoginPresenter`'s `ServerUrl` handler passed text
  through unfiltered.
- **Enter:** the field used `ImeAction.Next` with `focusProperties { next = usernameFocus }`. The
  username field is only composed on `ConnectionState.Success` with `passwordAuthEnabled`. With no
  attached target, focus fell back to the server name. The same fallback hit the existing
  `LaunchedEffect(connectionState)` auto-advance on OpenID-only servers.
- **Test-only ordering bug:** the presenter tests recompose after every state write. The probe
  `LaunchedEffect` restarted on `checkServerRequests++` before `serverCheckRequested = true`
  landed, so it ran with a stale flag. Fixed by keying the effect on `skipTypingDelay` and
  writing the flag first in each handler.

## What the change does

- `ServerUrlInput.kt` (new) has `String.withoutWhitespace()` and `TextFieldValue.withoutWhitespace()`.
  The second keeps the cursor and selection relative to the remaining text.
- `ServerCard`:
  - Strips whitespace in `onValueChange`.
  - `KeyboardActions.onNext`, by state:
    - Username field exists: focus it.
    - Success without password login: do nothing.
    - Otherwise: `onCheckServer()`.
  - The auto-advance on Success is gated on `hasUsernameField && !focusPassword &&
    !serverCheckRequested`.
- `LoginUiState` has a new `serverCheckRequested: Boolean = false` and a new event
  `LoginUiEvent.CheckServer`.
- `LoginPresenter`:
  - Strips whitespace on `ServerUrl`.
  - `CheckServer` sets `serverCheckRequested` and bumps `checkServerRequests`. The counter makes a
    repeat Enter after an error re-probe.
  - `ServerUrl`, `ChangeNetworkSettings` and `SelectRestorableAccount` clear the flag.
    Scheme auto-resolution (`onUrlResolved`) doesn't.
  - `connectionState()` skips `PING_DELAY` when `skipTypingDelay`.
- `CHANGELOG.md`, two Fixed lines: spaces in the server address, and Enter jumping to the server
  name.

## Tests (all 100 in `:features:auth:ui:jvmTest` pass, ktlint clean)

- `ServerUrlInputTest`: cursor and selection after stripping.
- `ServerCardFocusTest` (9 tests):
  - Enter keeps focus and requests a check.
  - Enter moves to Username once found.
  - Found after Enter: focus stays.
  - Found while typing: focus advances.
  - OpenID-only: no jump, on Enter or on auto-advance.
  - Address changed after Enter: advance again.
- `LoginPresenterTest`:
  - Whitespace dropped.
  - Check skips the delay.
  - Typing waits 500 ms, including typing after an Enter.
  - Flag cleared by address, network settings and restored account.
  - Flag kept across the scheme rewrite.

## Open items

- Install the latest build on the Pixel 9 and try the flows. adb lost the phone; turn wireless
  debugging back on. No OpenID-only server has been tested on a device.
- Desktop hardware Enter is untested. It depends on Compose Desktop routing Enter in a
  single-line field to `onNext`.
- Unaddressed standards judgement calls from review:
  - Whitespace is stripped twice (UI and presenter).
  - The cursor helper might belong on `ServerUrlFieldState` (`ServerUrlAssistBar.kt`).
  - `LoginPresenterTest` hard-codes `500L` for the private `PING_DELAY`.
  - `String.withoutWhitespace()` is general-purpose but lives in `ServerUrlInput.kt`.
  - The `onNext` and auto-advance focus rules live in two places in `ServerCard`.
- The keyboard key still reads "Next" while the server is unknown. It was left unchanged because
  switching `imeAction` mid-typing can restart the Android IME.
- Upstream PR: not opened, by request.
