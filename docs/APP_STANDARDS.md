# App standards

Rules every screen of this app follows. Keep them minimal and consistent.

## Settings: how inputs are done

Settings is one scrollable screen. Each group has a small section label and, below it, a panel (rounded,
`surfaceContainer` fill, 1dp `outlineVariant` border). Rows inside a panel are separated by `HorizontalDivider`.

| Input | Use for | How |
|---|---|---|
| Pills | 2-3 short options (theme) | One row of equal-width selectable pills, min height 52dp, 16dp corners. Selected = `secondaryContainer` fill, `primary` border and text; unselected = `outlineVariant` border. One tap applies it. |
| Radio rows | 4+ options or long labels (language) | Whole row is `selectable(role = Role.RadioButton)`, min height 64dp, title + optional subtitle, `RadioButton(onClick = null)` at the end. One tap applies it. |
| Switch rows | on/off | Title, subtitle, `Switch` at the end; whole row toggles. |
| Link/action rows | open a dialog or action | Title + subtitle, min height 48dp. |

- Changes apply immediately; there is no Save button.
- Touch targets are at least 48dp. Selection is never shown by colour alone (border, radio or check too).
- All text comes from string resources.

## Language selector

- Section "Language" in Settings: one row showing the current choice with a chevron; tapping opens a modal with
  radio rows (one tap applies and closes): **System default** first, then every shipped language. The theme
  selector works the same way.
- Each language is shown in its own name (English, Español, ...), not translated.
- Default is **System default**: the app uses the system language if it ships it, otherwise English.
  English lives in `values/`; each extra language is a `values-xx/` folder.
- Implementation: list the shipped languages in `res/xml/locales_config.xml`, reference it with
  `android:localeConfig` on `<application>`, and apply the choice with
  `AppCompatDelegate.setApplicationLocales(...)` (`LocaleListCompat.getEmptyLocaleList()` = follow system).
  The platform persists the choice, so it is not stored in the app preferences.

## Theme selector

- Section "Theme" in Settings, three pills: **System**, **Light**, **Dark**.
- Default is **System**. Persist the mode (enum `ThemeMode { SYSTEM, LIGHT, DARK }`, default `SYSTEM`).
- `AppTheme(mode)` in `ui/theme/Theme.kt` picks dark when `mode == DARK`, or when `mode == SYSTEM` and
  `isSystemInDarkTheme()`.

## Version and About

- Last item of Settings: a centred text button (min height 48dp), `bodySmall`, `onSurfaceVariant`, reading
  `<app name> v<version name>`.
- Tapping it opens an `AlertDialog` titled **About** with, stacked:
  1. app name (`titleMedium`)
  2. `Version <name> (build <code>)`
  3. the project URL in `primary` colour, underlined; tapping it opens it (`ACTION_VIEW`, toast if no browser is found)
- One button: **Close**. There are no Open or Copy buttons.
- Values come from `R.string.app_name` and `BuildConfig.VERSION_NAME`, `VERSION_CODE`, `APP_URL`; never hard-code them.

## Actions

- Per-row actions are icon-only (`RowIconButton`, 48dp) and carry a `contentDescription` from the existing label string.
- Main actions use icon + text (`IconTextButton`). Dialog buttons stay text-only.

## Suggested string keys

`settings_title`, `settings_section_language`, `settings_section_theme`, `language_system`, `theme_system`,
`theme_light`, `theme_dark`, `settings_version` (`%1$s v%2$s`), `about_title`, `about_version`
(`Version %1$s (build %2$d)`), `about_open`, `about_copy`, `about_no_browser`, `action_cancel`.

## Visual style

The app uses style **"A · Material You Soft"**: tonal lavender surfaces, indigo accent, Figtree, 16-28dp corners,
filled buttons without outlines. Fixed colours (no dynamic colour) so it looks the same on every device.

- Tokens live in `ui/theme` (`Color.kt`, `Type.kt`, `Theme.kt`); screens read only `MaterialTheme`, never raw colours,
  corner radii or fonts. Shared pieces are in `ui/components` (`RemoteKey`, `SelectChip`, `StatusPill`, `AppPanel`).
- Styles plug in through the `AppStyle` interface. Advanced tools screens wrap their content in `DeveloperTheme`,
  which currently uses the same style. A flat, monospace "Technical Minimal" style may be added later for Advanced
  tools only: implement it as another `AppStyle` and point `DeveloperStyle` at it. That is why Advanced tools must not
  hard-code colours or shapes.
- Selected state always has a mark besides colour (check icon, `selected` semantics).
