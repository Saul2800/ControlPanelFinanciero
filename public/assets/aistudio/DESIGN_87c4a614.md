---
name: Sovereign Gold
colors:
  surface: '#131313'
  surface-dim: '#131313'
  surface-bright: '#393939'
  surface-container-lowest: '#0e0e0e'
  surface-container-low: '#1b1b1b'
  surface-container: '#1f1f1f'
  surface-container-high: '#2a2a2a'
  surface-container-highest: '#353535'
  on-surface: '#e2e2e2'
  on-surface-variant: '#c0cab3'
  inverse-surface: '#e2e2e2'
  inverse-on-surface: '#303030'
  outline: '#8a947f'
  outline-variant: '#404a38'
  surface-tint: '#82dd43'
  primary: '#8ee94e'
  on-primary: '#173800'
  primary-container: '#73cc33'
  on-primary-container: '#245200'
  inverse-primary: '#326b00'
  secondary: '#86d0f7'
  on-secondary: '#003549'
  secondary-container: '#006688'
  on-secondary-container: '#aae0ff'
  tertiary: '#c5d2f6'
  on-tertiary: '#23304d'
  tertiary-container: '#aab6da'
  on-tertiary-container: '#3b4765'
  error: '#ffb4ab'
  on-error: '#690005'
  error-container: '#93000a'
  on-error-container: '#ffdad6'
  primary-fixed: '#9dfa5d'
  primary-fixed-dim: '#82dd43'
  on-primary-fixed: '#0a2000'
  on-primary-fixed-variant: '#245100'
  secondary-fixed: '#c2e8ff'
  secondary-fixed-dim: '#86d0f7'
  on-secondary-fixed: '#001e2c'
  on-secondary-fixed-variant: '#004d68'
  tertiary-fixed: '#d9e2ff'
  tertiary-fixed-dim: '#b9c6ea'
  on-tertiary-fixed: '#0d1b36'
  on-tertiary-fixed-variant: '#3a4664'
  background: '#131313'
  on-background: '#e2e2e2'
  surface-variant: '#353535'
typography:
  display-hero:
    fontFamily: Inter
    fontSize: 40px
    fontWeight: '700'
    lineHeight: 48px
    letterSpacing: -0.02em
  display-hero-mobile:
    fontFamily: Inter
    fontSize: 32px
    fontWeight: '700'
    lineHeight: 40px
    letterSpacing: -0.02em
  headline-lg:
    fontFamily: Inter
    fontSize: 26px
    fontWeight: '600'
    lineHeight: 32px
  headline-md:
    fontFamily: Inter
    fontSize: 20px
    fontWeight: '600'
    lineHeight: 26px
  headline-sm:
    fontFamily: Inter
    fontSize: 17px
    fontWeight: '600'
    lineHeight: 22px
  body-lg:
    fontFamily: Inter
    fontSize: 16px
    fontWeight: '400'
    lineHeight: 24px
  body-md:
    fontFamily: Inter
    fontSize: 14px
    fontWeight: '400'
    lineHeight: 20px
  body-sm:
    fontFamily: Inter
    fontSize: 12px
    fontWeight: '400'
    lineHeight: 16px
  numeric-hero:
    fontFamily: Inter
    fontSize: 36px
    fontWeight: '700'
    lineHeight: 44px
    letterSpacing: -0.01em
  numeric-card:
    fontFamily: Inter
    fontSize: 22px
    fontWeight: '600'
    lineHeight: 28px
  numeric-sm:
    fontFamily: Inter
    fontSize: 14px
    fontWeight: '600'
    lineHeight: 18px
  label-caps:
    fontFamily: Inter
    fontSize: 11px
    fontWeight: '600'
    lineHeight: 14px
    letterSpacing: 0.06em
  label-badge:
    fontFamily: Inter
    fontSize: 12px
    fontWeight: '600'
    lineHeight: 16px
rounded:
  sm: 0.25rem
  DEFAULT: 0.5rem
  md: 0.75rem
  lg: 1rem
  xl: 1.5rem
  full: 9999px
spacing:
  gutter: 1rem
  margin: 1rem
  space-xs: 0.25rem
  space-sm: 0.5rem
  space-md: 1rem
  space-lg: 1.5rem
  space-xl: 2rem
---

## Brand & Style

This design system expresses a luxury financial atmosphere tailored for Android mobile power users. It fuses high-end private wealth management aesthetics with rigorous, mathematically transparent tracking. Built to handle complex cross-owner accounting, shared debts, and multi-cohort balances, the interface feels authoritative, precise, and bespoke.

The aesthetic blends **Modern Luxury Minimalism** with **Tactile Dark Elevation**:
- Deep, obsidian voids punctuated by midnight blue card surfaces.
- Vibrant lime-gold metallic accents that serve as status beacons, key interactive triggers, and highlights for primary financial achievements.
- High-contrast visual cues designed to communicate financial clarity at a glance, removing anxiety around shared debts, pending replenishments, and multi-currency allocations.
- Rigorous thumb-driven ergonomics anchored to native Android navigation patterns, bottom sheets, and elevated interaction zones.

## Colors

The palette operates primarily in a true dark mode context to conserve power on OLED screens, reduce eye fatigue during late-night ledger entries, and evoke private banking exclusivity.

### Palette Architecture
- **Primary Accent (`#73CC33`)**: A vibrant, rich lime-gold. Used sparingly for primary CTA buttons, floating action anchors, active navigation indicators, and key metric emphasis.
- **Secondary Deep Navy (`#06698C`)**: The foundational tint for structural containers, bottom sheets, navigation bars, and segmented card backgrounds.
- **Tertiary Accent (`#14213D`)**: A striking cyan-blue tone used for specialized indicators, alternative financial categories, and informational highlights.
- **Neutral Void (`#000000`)**: True black base viewport canvas providing extreme contrast ratios for OLED displays.
- **Light Gray Surface (`#E5E5E5`) & Pure White (`#FFFFFF`)**: High-contrast typographic scale for effortless glanceability and decimal reading.
- **Semantic Cross-Debt Alert (`#FF4D4D` / `#3D1714`)**: A high-visibility ruby warning tint reserved exclusively for owner balance shortfalls (`pendiente_reponer`) and overdraft signals, cutting sharply through the midnight-and-lime baseline.

## Typography

Typographic discipline in this design system is driven by financial precision. 

### Tabular Numbers Mandate
Every numerical value representing currency, transaction volume, split-ratio percentages, or account metrics must employ:
`font-variant-numeric: tabular-nums;`
This prevents layout jitter during real-time balance calculations, ensures clean decimal stacking across multi-row lists, and aligns numbers strictly across split owner allocations.

### Structural Roles
- **Hero & Card Displays**: Scaled down slightly on mobile viewports ($\le 390\text{px}$) to avoid awkward wrapping of high 8-digit balance sums.
- **Labels & Badges**: Small, tracked-out uppercase styles for currency tags (`MXN`, `USD`) and entity roles, ensuring quick identification without demanding heavy visual weight.
- **Body Content**: Clean, neutral, high-legibility styling to support contextual notes, transaction details, and multi-owner audit trails.

## Layout & Spacing

### Mobile Architecture
The layout centers on an Android viewport of 390px $\times$ 844px, constrained to a maximum width of 480px when rendered on tablets or desktop displays.

### Layout Boundaries
- **Top Safe Area**: Fully adapts to Android status bars and punch-hole camera cutouts using `env(safe-area-inset-top)`.
- **Bottom Navigation Dock**: Fixed `64px` height positioned above `env(safe-area-inset-bottom)` to eliminate conflict with gesture-based navigation handles.
- **Floating Action Touchpoints**: The central `56px` FAB is anchored into the bottom bar or elevated precisely `16px` above the bottom container.
- **Touch Target Floor**: Interactive targets (numeric entry keys, quick-tag pills, and segment switches) enforce a strict minimum touch surface of `48px` to guarantee zero-miss thumb usability.

### Horizontal & Vertical Rhythm
- Default screen margin: `16px` (`1rem`).
- Inter-card gutter: `16px` (`1rem`).
- Internal card padding: `16px` (`1rem`) on standard cards, expanding to `20px` (`1.25rem`) on primary balance heroes.
- Micro-rhythm: Form element gaps and pill separators adhere strictly to `8px` (`0.5rem`) multiples.

## Elevation & Depth

Visual depth is conveyed through layered surface tones paired with precise, low-opacity ambient glows rather than muddy drop shadows.

### Surface Tiers
1. **Base Layer (`#000000`)**: The viewport canvas.
2. **Surface Level 1 (`#0F1829`)**: Static dashboard cards, transaction group containers, and analytics charts.
3. **Surface Level 2 (`#06698C`)**: Interactive cards, active list items, and segmented progress bars.
4. **Surface Level 3 (`#1A2849`)**: Elevated dialogs, modal tooltips, and high-priority cards.
5. **Overlay Level (`#0B111D`)**: Bottom sheets and quick-entry drawer interfaces, rimmed with a subtle `1px` stroke of `#1E2F52`.

### Lighting & Accent Glows
- **Accent Glow**: Primary FAB and urgent call-to-actions cast an ambient diffusion: `box-shadow: 0 8px 24px rgba(115, 204, 51, 0.25)`.
- **Card Borders**: Subtle `1px` borders using `#1E2F52` prevent containers from bleeding into the pure black backdrop.
- **Debt Warning Elevation**: Alert badges and delinquent balance containers utilize an energetic backlight: `box-shadow: 0 0 16px rgba(255, 77, 77, 0.20)`.

## Shapes

The shape system employs an intentional interplay between structured card geometry and smooth capsule controls:

- **Main Cards & Sheet Surfaces**: `16px` (`rounded-lg`) corner radii, generating a disciplined, premium, architectural framing for balances and ledgers.
- **Interactive Badges, Currency Tags, & Quick Buttons**: Pill-shaped (`border-radius: 9999px`), creating tactile, thumb-friendly tap targets that stand out distinctly against rectangular cards.
- **Primary FAB (Floating Action Button)**: Fully circular (`56px` diameter), emphasizing rapid financial capture as the focal point of the interface.
- **Segmented Progress Bars**: Fully rounded tracks (`9999px`) to maintain fluid elegance inside tight card confines.

## Components

### Buttons & Floating Action Button (FAB)
- **Primary FAB**: A `56px` circular button rendered in lime-gold (`#73CC33`) with dark icon (`#000000`), floating above the navigation tier with an ambient accent glow.
- **Primary Button**: Pill-shaped or `12px` rounded rectangle, filled with `#73CC33`, bold dark navy typography (`#06698C`), minimum touch height of `48px`.
- **Secondary Button**: Navy surface (`#06698C`) with a `1px` outline of `#1E2F52` or `#73CC3340`, paired with crisp white text (`#FFFFFF`).

### Cards & Multi-Owner Containers
- Background `#0F1829` with a delicate `1px` border of `#1E2F52`.
- Internal sections are separated by micro-dividers (`#1E2F52`).
- Integrated segmented progress bars: A `6px` tall horizontal bar demonstrating the proportional division between owners, budgets, or categories.
- Includes a dedicated header row displaying the account type badge (`MXN`, `USD`) and theoretical vs. physical balance states.

### Pills, Badges, & Cross-Debt Alerts
- **Debt Warning Pill (`pendiente_reponer`)**: Capsule shape with ruby tint background (`#3D1714`), crisp alert border (`#FF4D4D`), and high-visibility alert text (`#FFA3A3`), flagged with an exclamation or warning icon.
- **Entity Identification Badges**: Color-coded micro-pills assigning unique, high-contrast hue tags to each account owner (`duenos`).
- **Currency & Account Tags**: Pill capsules with a subtle navy background (`#1A2849`), bordered with `#1E2F52`, displaying tabular uppercase text.

### Bottom Navigation Bar
- A rigid `64px` height container fixed at the bottom with a dark blue tone (`#0B111D`) and a `1px` top boundary (`#1E2F52`).
- 4 navigation points: `Inicio` (Home), `Cuentas` (Accounts), `Gráficas` (Analytics), and `Ajustes` (Settings).
- Active item uses accent (`#73CC33`) with subtle ambient dot indicator; inactive items use muted slate (`#8A99AD`).

### Bottom Sheet Entry & Numeric Keypad
- Slides up from the viewport base with a deep navy surface (`#0B111D`), topped with a `32px x 4px` rounded grab handle (`#1E2F52`).
- Displays a dedicated Hero Display input for money amounts with full `tabular-nums` formatting.
- Features large tactile keypad buttons (minimum `48px` height, standard `56px`) with clear haptic-ready states.

### Input Fields & Segmented Controls
- **Inputs**: Rounded (`12px`) dark navy containers (`#06698C`), light text (`#FFFFFF`), subtle focus rings shifting to accent (`#73CC33`).
- **Segmented Tabs**: Enclosed pill container hosting segment pills ("Gasto", "Ingreso Dividido", "Mover / Reasignar", "Cambio Divisa") where the active tab lifts into accent or elevated navy with sharp white typography.