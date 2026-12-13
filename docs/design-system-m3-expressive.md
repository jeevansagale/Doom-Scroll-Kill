# Doomscroller Design System: Material 3 Expressive & Jetpack Compose Styles API

## 1. Design Philosophy Shift (Bauhaus → Material 3 Expressive)

Doomscroller is a **strict but respectful** digital-wellbeing and knowledge-recall tool. Earlier iterations used a Bauhaus brutalist visual system (`BauhausCanvas`, stark `BauhausBlack` borders, `0.dp` square corners, flat primary fills, and all-caps poster labels). While structurally legible, harsh black boxes and sharp edges created unnecessary visual tension across everyday usage tracking, app rule setup, and Recall Library reading.

The **Material 3 Expressive** visual system shifts Doomscroller to a **calm, human-centered, tactile aesthetic** while keeping all product, enforcement, and privacy principles intact:

- **Respectful clarity without visual shouting:** Clear hierarchy, bold expressive headlines paired with calm sentence/title case body and label copy, and zero user shaming.
- **Tactile elevation through tonal surfaces:** Instead of thick black rectangular outlines, depth and grouping come from Material 3 tonal surface containers (`surface`, `surfaceContainerLow`, `surfaceContainer`, `surfaceContainerHigh`, `surfaceContainerHighest`) and subtle `1.dp` `outlineVariant` hairlines.
- **Organic, welcoming geometry:** Friendly rounded corners (`8.dp` to `48.dp` and full pill radii) soften attention boundaries, interruption prompts, and note cards.
- **Responsive physics-based feedback:** Controls respond naturally to touch, selection, focus, and state changes using spring-driven motion (`MotionScheme.expressive()` and `StyleScope.animate(...)`).

---

## 2. Dynamic Color & Expressive Fallback System

### 2.1 Dynamic Color (Android 12+ / API 31+)
When `Build.VERSION.SDK_INT >= Build.VERSION_CODES.S` and `dynamicColor == true`, `DoomscrollerTheme` derives its palette directly from the user's wallpaper using:
- `dynamicLightColorScheme(context)` in light mode
- `dynamicDarkColorScheme(context)` in dark mode

This ensures Doomscroller feels native to the user's Android device across phones, foldables, and tablets.

### 2.2 Expressive Static Fallback Palettes (API 28–30 or Dynamic Color Disabled)
When dynamic color is unavailable (Android 9–11) or disabled (such as deterministic theme previews and tests), `DoomscrollerTheme` falls back to curated light and dark expressive schemes (`ExpressiveLightColorScheme` and `ExpressiveDarkColorScheme`):

- **Primary (Calm Indigo / Cobalt):** Anchors primary actions, active toggles, and key metrics (`primary` `#3454B4` light / `#B7C4FF` dark; `primaryContainer` `#DCE2FF` light / `#1D3B98` dark).
- **Secondary (Soft Slate / Sage-Blue):** Supports tonal filter chips, secondary controls, and selected cards (`secondaryContainer` `#DCE3F2` light / `#3B465E` dark).
- **Tertiary (Warm Amber / Ochre):** Highlights intentional recall cues, reminders, and study moments without alarmism (`tertiaryContainer` `#FDE2B8` light / `#604100` dark).
- **Error / Caution (Restrained Coral-Red):** Used strictly for quota warnings, active penalties, and destructive confirmations (`error` `#B3261E` light / `#F2B8B5` dark; `errorContainer` `#F9DEDC` light / `#8C1D18` dark).
- **Tonal Surface Hierarchy:**
  - Light mode: warm alabaster canvas (`surface` `#FAF9F6`), `surfaceContainerLowest` (`#FFFFFF`), `surfaceContainerLow` (`#F4F2EE`), `surfaceContainer` (`#EEECE6`), `surfaceContainerHigh` (`#E8E6DF`), `surfaceContainerHighest` (`#E2DFD7`), `outlineVariant` (`#C5C5D0`).
  - Dark mode: deep charcoal-slate (`surface` `#121318`), `surfaceContainerLowest` (`#0D0E12`), `surfaceContainerLow` (`#1A1C22`), `surfaceContainer` (`#1E2027`), `surfaceContainerHigh` (`#292B33`), `surfaceContainerHighest` (`#34363F`), `outlineVariant` (`#45464F`).

### 2.3 Semantic Accent Tokens
In addition to `MaterialTheme.colorScheme`, `DoomscrollerSemanticColors` (provided via `LocalDoomscrollerTokens`) supplies light/dark-aware semantic roles for wellbeing states not directly named in `ColorScheme`:
- `positiveContainer` / `onPositiveContainer` (completed permissions, on-track quota status, reviewed notes)
- `cautionContainer` / `onCautionContainer` (approaching daily limit, snoozed reminder, pending acknowledgment)

### 2.4 System Bars & Window Chrome
- `MainActivity` configures `enableEdgeToEdge` with `SystemBarStyle.auto(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)` for both status and navigation bars so system icon contrast adapts cleanly to light and dark themes.
- `res/values/themes.xml` (`android:Theme.Material.Light.NoActionBar`) and `res/values-night/themes.xml` (`android:Theme.Material.NoActionBar`) align native window backgrounds prior to first Compose frame.

---

## 3. Rounded Geometry & Shape Scale

All sharp `0.dp` corners (`RoundedCornerShape(0.dp)`, `RectangleShape`, `ZeroCornerSize`) are prohibited across Doomscroller UI. `ExpressiveShapes` maps Material 3 `Shapes` to a cohesive rounded scale:

| Token | Radius | Usage |
|---|---|---|
| `extraSmall` | `8.dp` | Compact status badges, inline metadata tags |
| `small` | `12.dp` | Filter chips, input fields, compact icon containers, small tiles |
| `medium` | `16.dp` | Standard cards, selectable option rows, dialogs, app list items |
| `large` | `24.dp` | Feature cards, dashboard quota summary panels, guidance cards |
| `largeIncreased` | `28.dp` | Bottom/modal sheets, intention capture dialog |
| `extraLarge` | `32.dp` | Hero showcase panels (onboarding hero, interruption/cooldown banner) |
| `extraLargeIncreased` | `36.dp` | Oversized focal containers on tablet/desktop |
| `extraExtraLarge` | `48.dp` | Full-bleed expressive hero frames |
| `PillShape` | `RoundedCornerShape(50)` | Primary/tonal/outlined buttons, status pills, progress bar track & fill |

---

## 4. Typography & Physics-Based Motion System

### 4.1 Expressive Typography (`ExpressiveTypography`)
- **High-contrast display & headlines:** `displayLarge` (`44.sp`, Bold, `-0.5.sp` tracking) and `displayMedium` (`34.sp`, Bold, `-0.25.sp` tracking) for hero timers, cooldown counters, and usage summaries; `headlineMedium` / `headlineSmall` (`SemiBold` / `Bold`) for screen headers.
- **Calm, legible body copy:** `bodyLarge` (`16.sp` / `24.sp` line height) and `bodyMedium` (`14.sp` / `20.sp` line height) for clear, non-shaming explanations and note reading.
- **Restrained labels:** `labelLarge` (`14.sp`, SemiBold, `0.1.sp` tracking) and `labelMedium` (`12.sp`, Medium) replace aggressive `1.5.sp` all-caps tracking.

### 4.2 Physics-Based Motion (`DoomscrollerMotion`)
`DoomscrollerTheme` wraps content in `MaterialExpressiveTheme(..., motionScheme = DoomscrollerMotion.expressiveness)` where `DoomscrollerMotion.expressiveness = MotionScheme.expressive()`.

Reusable spring specs for Compose Styles (`StyleScope.animate(...)`) and Compose state animations:
- `DoomscrollerMotion.pressSpring`: `spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium)` — tactile press compression (`scale(0.97f)` / `scale(0.98f)`) on buttons, selectable cards, filter chips, and icon buttons.
- `DoomscrollerMotion.selectionSpring`: `spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMediumLow)` — smooth selection expansion/color/border transition on choice cards and filter chips.
- `DoomscrollerMotion.stateColorSpring`: `spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium)` — crisp, non-bouncy alpha/color/border transitions for hover, focus, and disabled states.
- **Screen & state transitions:**
  - `NavHost` uses smooth `fadeIn`/`fadeOut` + subtle horizontal slide (`slideInHorizontally`/`slideOutHorizontally`) transitions.
  - Dynamic banners, permission completion states, cooldown timers, and learning gate questions animate via `AnimatedVisibility`, `AnimatedContent`, and `animateFloatAsState(animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec())`.

---

## 5. Jetpack Compose Styles API Architecture

Doomscroller adopts the experimental Jetpack Compose Styles API (`androidx.compose.foundation.style.*`) across its custom design system components (`ComposeFoundationFlags.isInheritedTextStyleEnabled = true` is enabled in `MainActivity.onCreate` and `DoomscrollerTheme`).

### 5.1 Four-Layer Architecture

| Layer | File(s) | Responsibility |
|---|---|---|
| **1. Subsystem Tokens** | `Color.kt`, `Shape.kt`, `Type.kt`, `Motion.kt`, `Theme.kt` | Colors (dynamic + light/dark expressive fallbacks + semantic tokens), `ExpressiveShapes`, `ExpressiveTypography`, `DoomscrollerMotion`, exposed via `LocalDoomscrollerTokens` and `StyleScope` extensions (`StyleScope.colors`, `typography`, `shapes`, `semanticColors`). |
| **2. Atomic Styles** | `ComponentStyles.kt` | Single-responsibility composable style building blocks (`pillShapeAtomic`, `touchTargetMinHeightAtomic`, `pressScaleAtomic`, `disabledFadeAtomic`, `cardBorderAtomic`). |
| **3. Component Styles** | `ComponentStyles.kt` (`DoomscrollerStyles`) | Complete component styles composed with `then` and exposed statically via `DoomscrollerTheme.styles` (`primaryButtonStyle`, `tonalButtonStyle`, `outlinedButtonStyle`, `destructiveButtonStyle`, `cardStyle`, `tonalCardStyle`, `heroCardStyle`, `alertCardStyle`, `selectableOptionStyle`, `filterChipStyle`, `badgeStyle`, `iconButtonStyle`, `progressTrackStyle`, `progressIndicatorStyle`). |
| **4. Styleable Components** | `ui/components/DoomscrollerComponents.kt` | Reusable components (`ExpressiveText`, `ExpressiveButton`, `ExpressiveCard`, `ExpressiveSelectableCard`, `ExpressiveFilterChip`, `ExpressiveStatusBadge`, `ExpressiveProgressBar`, `ExpressiveIconButton`). Every component accepts `style: Style = Style` (exact `Style` default), creates/updates `MutableStyleState` via `rememberUpdatedStyleState`, and applies `Modifier.styleable(styleState, baseStyle, style)`. |

### 5.2 Styles vs. Modifiers Boundary
- **Use `Style` (`ComponentStyles.kt` / `style = { ... }`):** visual appearance (background, foreground, border width/color, rounded shape, drop/inner shadow), internal `contentPadding`, minimum touch-target dimensions (`minHeight(48.dp)`, `minSize(48.dp, 48.dp)`), inherited `textStyle`/`contentColor`, and state-driven spring animations (`pressed`, `hovered`, `focused`, `selected`, `disabled`).
- **Use `Modifier`:** layout placement (`fillMaxWidth`, `weight`, `padding` between siblings, `windowInsetsPadding` / `safeDrawingPadding`), interaction mechanics (`clickable`, `selectable`, `toggleable`), and accessibility semantics (`Role`, `contentDescription`, `testTag`, `SemanticsProperties.Selected`).

### 5.3 Text & Icon Inheritance Contract
Because Material 3 `Text` passes explicit resolved `LocalTextStyle`/`LocalContentColor` arguments to `BasicText` (which would override parent `Style` inheritance), `ExpressiveText` wraps `androidx.compose.foundation.text.BasicText` with `Modifier.styleable(...)`. This allows text inside `ExpressiveButton`, `ExpressiveCard`, `ExpressiveSelectableCard`, `ExpressiveFilterChip`, and `ExpressiveStatusBadge` to inherit `textStyle` and animated `contentColor` directly from parent `Style` definitions. For Material `Icon` children inside styleable containers, components provide `LocalContentColor` matching the container's foreground role (`onPrimary`, `onSecondaryContainer`, `onErrorContainer`, `onSurface`) so icons remain high-contrast in light, dark, and dynamic themes.

---

## 6. Screen-by-Screen Mapping & Accessibility

### 6.1 Screen Mapping

| Screen | M3 Expressive Surfaces & Components | Motion & Visual Highlights |
|---|---|---|
| **OnboardingScreen** | `surface` canvas, `ExpressiveCard` (`Hero` & `Tonal`) explaining boundaries & Recall Library, `ExpressiveButton` (`Primary`) | Rounded `extraLarge` hero showcase, pill CTA, calm onboarding hierarchy |
| **PermissionSetupScreen** | `ExpressiveCard` (`Tonal` / `Standard`) for Usage Access & Notifications, `ExpressiveStatusBadge` (`Positive` / `Caution`), `ExpressiveButton` | Animated status badge transitions when permissions are granted |
| **DashboardScreen** | `ExpressiveCard` (`Hero` summary + `AppUsageCard`), `ExpressiveProgressBar` (`PillShape`), `ExpressiveButton` / `ExpressiveIconButton`, quick-navigation cards | Animated progress fills via `MotionScheme`, tonal status indicators for active penalties vs healthy usage |
| **ChooseAppsScreen** | Search `OutlinedTextField` (`shapes.small`), `ExpressiveFilterChip` filters, `ExpressiveSelectableCard` app rows with switch/check state | Spring selection feedback, rounded app containers |
| **AppRuleEditorScreen** | `ExpressiveCard` (`Tonal`) for quota & interval controls, M3 `Slider` + `Switch`, `ExpressiveStatusBadge`, `ExpressiveButton` (`Primary` & `Destructive`) | Distinct quota vs global reminder interval sections with clear tonal separation |
| **HistorySettingsScreen** | Grouped `ExpressiveCard` sections (Strictness, Learning Gate, Reminders, History), `ExpressiveSelectableCard` strictness tiers, `ExpressiveButton` | Calm, grouped settings hierarchy with `1.dp` `outlineVariant` dividers |
| **InterruptionScreen** | `ExpressiveCard` (`Alert` / `Hero`) with cooldown timer, `ExpressiveProgressBar`, `ExpressiveButton` (`Primary`, `Tonal`, `Outlined`), `BackHandler` to home | Respectful, non-shaming intervention copy, animated cooldown progress |
| **LearningGateScreen** | `ExpressiveCard` (`Hero` prompt), `ExpressiveSelectableCard` answer options, `ExpressiveStatusBadge` feedback, `ExpressiveButton`, `BackHandler` to home | `AnimatedContent` question transitions, spring selection on answers |
| **RecommendationGuidanceScreen** | `ExpressiveCard` (`Hero` & `Standard`) with intentional alternative actions, `ExpressiveButton` | Warm, constructive exit choices toward Recall Library or Discovery |
| **NotesScreen** | `ExpressiveFilterChip` note type filters, `ExpressiveCard` note rows, `ExpressiveStatusBadge` due/reviewed chips, `ExpressiveButton` / FAB | Smooth list/filter transitions, accessible attachment & reminder indicators |
| **NoteDetailScreen** | `ExpressiveCard` body & attachment viewer, `ExpressiveStatusBadge`, `ExpressiveButton` (Review, Snooze, Open Attachment, Delete) | Clear Quick Read layout with `FileProvider` attachment actions |
| **DiscoveryScreen / ContentItemCard / IntentionModal** | `ExpressiveFilterChip` platform/topic filters, `ContentItemCard` (`ExpressiveCard`), `IntentionModal` (`largeIncreased` `28.dp` dialog with `ExpressiveSelectableCard` time pills) | Spring-animated filter & time-duration chips, rounded modal container |

### 6.2 Accessibility & Contrast Rules
- **Minimum touch target:** Every interactive control (`ExpressiveButton`, `ExpressiveSelectableCard`, `ExpressiveFilterChip`, `ExpressiveIconButton`, switches, list actions) enforces at least `48.dp` height (`minHeight(48.dp)` / `minSize(48.dp, 48.dp)`).
- **Selection semantics:** Single-choice and multi-choice selectable components expose `SemanticsProperties.Selected` via `Modifier.selectable` or `Modifier.semantics { selected = ... }` so TalkBack and UI tests reliably read selection state.
- **Contrast pairing:** Every container pairs strictly with its matching `on*` token (`primary` → `onPrimary`, `primaryContainer` → `onPrimaryContainer`, `secondaryContainer` → `onSecondaryContainer`, `errorContainer` → `onErrorContainer`, `surface*` → `onSurface`/`onSurfaceVariant`).
- **Explicit states:** Loading, empty, permission-missing, and error states use dedicated `ExpressiveCard` / `ExpressiveStatusBadge` presentations rather than blank screens or silent failures.

### 6.3 Explicit Bauhaus Deprecation Rules
The following prior Bauhaus constructs are permanently deprecated and prohibited in production UI and tests:
1. All `Bauhaus*` color constants (`BauhausCanvas`, `BauhausBlack`, `BauhausRed`, `BauhausBlue`, `BauhausYellow`, `BauhausMuted`, `BauhausBorder`).
2. Zero-radius square geometry (`RoundedCornerShape(0.dp)`, `RectangleShape`, `ZeroCornerSize`).
3. Heavy `1.5.dp`–`3.dp` solid black framing borders and dividers (`BorderStroke(2.dp, BauhausBlack)`).
4. Hardcoded `Color.White` / `Color.Black` surfaces, borders, or text colors in screens or components.
5. Aggressive all-caps poster-style copy and `1.5.sp`–`2.sp` label letter-spacing where calm sentence/title case improves readability.
