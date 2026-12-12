# DroidBoost — 1-Tap Android Optimizer (WebADB + APK)

[Versão em português](README.md)

100% local Android optimizer, in the browser via **WebUSB + WebADB**
(`@yume-chan/adb`) or on the phone itself via the **APK + Shizuku**. Nothing
to install on the computer and no root on the phone.

## Features (web + APK)

- **Automatic manufacturer detection:** Samsung (One UI), Xiaomi/Redmi/POCO
  (MIUI/HyperOS), Motorola, Realme/OPPO/OnePlus and stock Android/Google.
- **Anti-bootloop lock:** vital system packages (`systemui`, launchers,
  telephony, Google Play Services, keyboard, settings) are never removed.
- **Automatic backup + "Restore everything":** saves the active package list
  before optimizing and reverts packages/settings in 1 tap.
- **Preview ("analyze only"):** before optimizing, an item-by-item review of
  what would be removed/disabled/restricted, with reason, per-app risk badge
  and checkboxes — it only runs after confirmation and respects unchecked
  items. Turbo/Gaming (and any selected risky item) require explicit risk
  acknowledgement.
- **Profiles by use case:** `Gaming` (Turbo debloat + 0.5x animations + AOT
  on, never restricts games/media), `Battery` (Safe debloat + more background
  restriction + 0.5x animations), `Balanced` (= `Safe`), plus `Turbo` (and
  `Custom` on the web). Rules are described in the UI.
- **Optimization history** (web: `localStorage`; APK: internal file) with
  date/time, profile, removed, restricted, cache freed and space gained,
  plus a clear button.
- **Large files on `/sdcard`:** biggest files/folders in Downloads, DCIM,
  Pictures, Movies, Documents and WhatsApp media (timeout + top 50),
  explicit selection, destructive confirmation listing the items and a log
  with freed space. Never system folders, never without selection.
- **Battery:** estimated per-app ranking via `dumpsys batterystats`
  (labelled as an estimate) and background restriction of the worst
  offenders, respecting protected/vital apps.
- **1-tap optimization** (`Balanced`/`Safe`, `Gaming`, `Battery`, `Turbo`):
  brand-aware safe debloat, 0.5x animations and window-blur disabling,
  background restriction (`RUN_IN_BACKGROUND ignore`) only for heavy
  shopping/social/streaming apps (protecting WhatsApp, email, banks,
  government and authenticators), AOT compilation (`speed-profile` for core
  apps, `speed` for the native camera) and all-app cache clearing
  (`pm trim-caches`, no data/login loss) with freed space in the report.
- **Storage cleanup:** biggest apps/games to uninstall and free space.
- **Bilingual PT/EN:** web has a persisted language toggle plus a landing
  page with before/after, APK mockups, FAQ and a prominent APK download
  button; the APK follows the system language.
- **Demo mode (web):** try the full interface without connecting a device.

## Web requirements

- Chromium-based browser on the computer (**Google Chrome**, **Brave**,
  **Microsoft Edge** or **Opera**).
- **USB debugging** enabled in Android *Developer options*.
- **HTTPS** in production (or `http://localhost`) — a WebUSB requirement.

> **Tip:** if you already use `adb` in a terminal, run `adb kill-server`
> before connecting from the browser to free the USB port.

## Run locally

```bash
npm install
npm run dev
```

Open `http://localhost:5173`.

## Free deploy

- **GitHub Pages:** push to `main` and enable **Settings → Pages → Source:
  GitHub Actions**.
- **Cloudflare Pages / Vercel / Netlify:** build command `npm run build`,
  output directory `dist`.

## 📱 APK version (no PC) — DroidBoost for Android

For people without a computer: the same optimizer runs **on the phone**
itself (app in [`android/`](android/)), using
[Shizuku](https://github.com/RikkaApps/Shizuku) (free, no root) for the
shell permission the web version gets via WebADB.

**How to use:**

1. Download the APK from the
   [latest release](https://github.com/robyy2k/droidboost-web/releases)
   (`droidboost.apk`) or the **droidboost-apk** artifact of the *Build
   DroidBoost APK* workflow in Actions. Install it (allow "install unknown
   apps" for your browser/file manager).
2. Install **Shizuku** from the Play Store.
3. Enable Shizuku **without a PC** (Android 11+): Settings → Developer
   options → **Wireless debugging** → in Shizuku, "Start via wireless
   debugging" → pair with the code from "Pair device with pairing code" →
   tap **Start** in Shizuku.
4. Open **DroidBoost**, tap "Request Shizuku permission", authorize, pick a
   profile (**Balanced**, **Gaming**, **Battery**, **Safe** or **Turbo**),
   review the item-by-item **preview** (description/reason, risk badge and
   checkboxes; risk acknowledgement is mandatory for Turbo/Gaming and when a
   risky item is selected) and confirm. Automatic backup and **Restore
   everything** included.

**APK features (v1.3.0):** the same profiles/preview/per-app risk as the web,
optimization **history** in an internal file (date/time, profile, removed,
restricted, cache freed, space gained, with clear button), **large files**
on `/sdcard` (only Download/DCIM/Pictures/Movies/Documents and WhatsApp
media, explicit selection + destructive confirmation, never system),
**battery by app** (estimated `dumpsys batterystats` ranking, labelled as an
estimate, restricting the worst while respecting protected/vital apps),
**scheduled weekly cache cleanup** (Sunday ~10am via AlarmManager, completion
notification with freed space; requires Shizuku running at that time —
otherwise it warns by notification and retries next week), **Device data**
panel, **Storage cleanup** (biggest apps) and a **bilingual PT/EN** interface
following the system language.

**Limitations:**

- Wireless pairing requires **Android 11+**; on older versions Shizuku only
  starts via PC (ADB) or root.
- After **restarting the phone**, Shizuku stops: open its app and tap
  "Start" again (pairing is kept). The scheduled weekly cleanup depends on
  this: without Shizuku running on Sunday ~10am it only warns and reschedules.
- The battery ranking is an **estimate** from `dumpsys batterystats` since
  the last charge, not an exact measurement; with no use after charging it
  may come back empty.
- The APK is signed with its own stable release key (installing over works
  while the signature stays the same; if it changes, uninstall first).
- The database (brand debloat, anti-bootloop lock, protected apps, risk
  notes) is shared with the web version: `android/.../DebloatData.kt` is
  generated from `src/data/debloatDb.ts` by `android/tools/generate_data.py`.

> **Play Protect:** since the APK is distributed outside the Play Store and
> uses Shizuku to run optimization commands, Play Protect may warn during
> installation. Tap **More details → Install anyway**. The source code is
> open in this repository and the APK is signed with its own stable release
> key (since v1.0.1; anyone who installed v1.0.0 must uninstall before
> updating, as the signature changed).
