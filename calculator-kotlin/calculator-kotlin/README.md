# Calculator — Kotlin + Jetpack Compose starter

## 1. Create the project in Android Studio
1. Install the latest **Android Studio** (it includes the Android SDK and an emulator).
2. **New Project → Empty Activity** (the Compose one), then:
   - Name: `Calculator`
   - Package name: `com.dasun.calculator`
   - Language: Kotlin, Minimum SDK: API 24
   - Build configuration language: Kotlin DSL
3. Let Gradle sync finish. The template already sets up Compose, Material 3 and a recent target SDK.

Using exactly the name `Calculator` makes the template create `ui/theme/CalculatorTheme`, which `MainActivity.kt` imports.
If you pick another name, change that import to match.

## 2. Add these files
Copy them into the same paths in your project, and replace the template's `MainActivity.kt`:

```
app/src/main/java/com/dasun/calculator/
    MainActivity.kt          ← replaces the template one
    CalculatorScreen.kt      ← the UI (display + keypad)
    CalculatorViewModel.kt   ← keeps state across rotation
    CalculatorLogic.kt       ← what each key does (pure Kotlin, testable)
    Evaluator.kt             ← parses and calculates the expression (no eval)
app/src/test/java/com/dasun/calculator/
    CalculatorLogicTest.kt   ← 22 unit tests
```
No extra dependencies are needed.

## 3. Run it
- Press ▶ Run with an emulator or your phone (enable USB debugging in Developer options).
- Right-click `CalculatorLogicTest` → Run to check the logic.
- Open `CalculatorScreen.kt` and use the Split view to see the `@Preview`.

## How it's organised
- **Evaluator** — recursive-descent parser using `BigDecimal`, so `0.1 + 0.2 = 0.3`,
  × and ÷ come before + and −, and dividing by zero gives a friendly message.
- **CalculatorLogic.reduce(state, action)** — a pure function, so every key rule can be tested without a phone:
  no leading zeros, one decimal point per number, operator replaces operator, `5×−3` works,
  "=" then an operator continues from the answer, "=" then a digit starts fresh.
- **CalculatorScreen** — stateless Compose UI; it just draws `CalcState` and sends `CalcAction`s.

## Ideas for your next version
- Number-base converter (BIN / OCT / DEC / HEX) for A/L ICT students
- Calculation history list
- Dark/light theme toggle, haptic feedback on key press
- Brackets and % support (extend `parseFactor` in Evaluator)

## Before publishing
- Replace the launcher icon: right-click `res` → New → Image Asset.
- Build → Generate Signed App Bundle → **Android App Bundle (.aab)**. Keep the keystore file and passwords safe: you need the same key for every future update.
