# Owner Lookup

Android app (Java) that shows the **mobile money registered name** for a phone number by running the
provider's "send money" USSD menu and reading the confirmation screen. It always stops **before the PIN
screen** and never enters or stores a PIN.

## Features
- Number input with paste, contact picker, Uganda number normalisation (0772..., +256772..., 772...)
- Network auto-detect from the number prefix, or force MTN / Airtel
- Dual-SIM aware: picks the SIM that matches the network
- Two lookup methods
  - **Direct**: sends one chained USSD string with `TelephonyManager.sendUssdRequest`
  - **Guided**: dials the start code and answers each menu through an accessibility service
- Result card: copy name, call (opens dialer), save to contacts, share, raw reply viewer
- History with search, per-item actions, export and clear
- Saved results answer instantly for repeat numbers (can be switched off)
- Editable USSD codes, menu steps, dummy amount and name pattern (regex) in Settings
- Light and dark theme, first-run responsible-use notice

## Build
**GitHub (no computer needed):** push this folder to a repo. The workflow in `.github/workflows/build.yml`
builds a debug APK. Open the repo's **Actions** tab, open the latest run, download **OwnerLookup-debug-apk**.

**Android Studio:** File > Open this folder, let Gradle sync, press Run.

## First-time setup on the phone
1. Install the APK, allow the Phone permission when asked.
2. Dial your provider's send-money menu by hand once and note the options you pick.
3. Open Settings in the app and edit the direct code / guided steps for MTN and Airtel to match.
   The defaults are only a best guess.
4. If Direct fails, switch to Guided and turn on Owner Lookup under Accessibility.

## Notes
- Each lookup is a live network session (a few seconds). Saved results are the only truly instant ones.
- Menus change. If a provider reorders its menu, update the steps in Settings.
- The accessibility service ignores everything unless a lookup is running.
- Use only for numbers you have a genuine reason to check. Bulk lookups or harassment may breach provider
  terms and Uganda's Data Protection and Privacy Act, 2019.
