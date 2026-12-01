# RideVault – Hinweise für Codex / andere Coding-Agenten

Android-App (Kotlin, Jetpack Compose, Material 3). Aufbau und Build: siehe `README.md`.
Branch mit der aktuellen Arbeit: `claude/busy-pascal-z0tc9p`.

## Build und Test
```
./gradlew test assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```
JDK 17–21 und Android SDK nötig. Die Änderungen unten wurden bisher **nicht kompiliert oder getestet**
(die Cloud-Umgebung hatte kein Android SDK). Zuerst bauen und Fehler beheben.

## Aufgabe: Anpassung an das Xprts-Ave-Design
Quelle: Design System "XpertsAvenue" (Details und Tokens: `docs/design-xpertsavenue.md`).

Erledigt:
- `app/.../XpertsAvenueColors.kt`: festes M3-Farbschema (hell/dunkel), `XaShapes`, `XaSeedColor` (`#016E53`).
- `Theme.kt`: Standard ist das Xprts-Ave-Schema; Systemfarbe (Dynamic Color) und eigene Akzentfarbe bleiben optional.
- `Settings.kt`: Defaults `useSystemColor=false`, `seedColor=XaSeedColor`.
- `SettingsDialog.kt`: erstes Farbfeld ist `#016E53`.
- `ic_launcher_background.xml`: Markengrün `#016E53`.

Offen:
1. **Schrift Overpass** für Display/Headline/Title Large einbinden (`Typography` in `Theme.kt`, Rest Roboto/Standard).
   Overpass als TTF (variabel) nach `app/src/main/res/font/` legen (z. B. von Google Fonts, SIL OFL), Font mit
   `FontFamily(Font(R.font.overpass, ...))` und Gewichten 600/700 verwenden. Nur als WOFF2 im Design System, Android braucht TTF.
2. **Logo/Icon:** Schild-Logo bzw. Monogramm "XA" aus dem Design System als Launcher-Vordergrund
   (aktuell Fahrradcomputer-Symbol, `ic_launcher_foreground.xml`). Negativ-Schild weiß auf `#016E53`.
3. Hartcodierte Farben prüfen (`Accents.kt` Fallback `0xFF2E7D32`, Karten-/Diagrammfarben) und, wo sinnvoll, auf Theme-Rollen umstellen.
4. Kontrast in beiden Themes prüfen (Text 4,5:1).
5. Auf einem Gerät (Pixel 10) hell/dunkel ansehen.

## Regeln aus dem Design System
- Name immer "Xprts Ave" (nie "XPRTS AVE"); Screenreader-Name "Xperts Avenue".
- `brand-green` nur für Logo/Icon, Bedienelemente nutzen `primary`.
- Amber (`tertiary`) sparsam, nie für Fehler. Flächen über Surface-Stufen, kaum Schatten.
- Buttons/Switch Pillenform, Cards 12 dp, Dialoge/Sheets 28 dp.
- Ton: Deutsch, Du-Form, kurz; Buttons beginnen mit Verb; keine Emojis/Ausrufezeichen.
- Material Symbols Rounded, Gewicht 400.
