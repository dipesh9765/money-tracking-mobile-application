# Publishing on Google Play

Policy pages change. These notes are from 2026-12-04; check the linked pages when you submit.

## Build the upload file

```powershell
./gradlew bundleRelease
```

The result is `app/build/outputs/bundle/release/app-release.aab`. It is signed when `release-key.jks` and `keystorePassword` are present. Use that key as your **upload key** and enrol in Play App Signing. Keep a copy of the key and password somewhere other than this computer. A tag push also builds the bundle in GitHub Actions if the signing secrets are set.

Raise `versionCode` in `app/build.gradle.kts` before every new upload.

## Steps in Play Console
1. Create a developer account (one-time fee, identity check).
2. A personal account created after 13 November 2023 must run a [closed test with at least 12 testers for 14 days in a row](https://support.google.com/googleplay/android-developer/answer/14151465) before it can publish to production.
3. Create the app, then fill in the store listing, content rating, target audience (18 and over), ads (none), financial features declaration, data safety and privacy policy.
4. Upload the bundle to a closed test.
5. File the SMS permissions declaration (below).
6. Apply for production access when the test period is over.

## Store listing

**App name:** Expense Tracker

**Short description (80 characters at most):**
Track spending from bank SMS. No internet access, your data stays on the phone.

**Full description:**
Expense Tracker turns your bank's transaction SMS into a list of expenses on your phone.

- Get a notification when a payment SMS arrives and save it in two taps
- Add past payments by scanning old bank SMS
- Add cash payments by hand
- See monthly spending by category and compare it with last month
- Track money others owe you from split bills and loans
- Find repeat payments such as rent and subscriptions
- Export to CSV, Excel, PDF or text, and keep a daily backup in a folder you choose
- Lock the app with your phone's PIN or fingerprint

The app has no internet permission and no ads. It reads SMS only from the bank senders you list. You can also use it without SMS access and add payments yourself.

SMS formats differ between banks. The app is built for Indian bank messages.

**Category:** Finance. **Privacy policy:** https://github.com/dipesh9765/money-tracking-mobile-application/blob/main/PRIVACY.md

**Graphics:** upload [icon-512.png](icon-512.png) and [feature-graphic.png](feature-graphic.png). Both are drawn from the launcher icon. Phone screenshots, taken with made-up transactions: [list](screenshot-1-home.png), [add](screenshot-2-add.png), [share](screenshot-3-share.png), [settings](screenshot-4-settings.png). Retake them when those screens change.

## SMS permissions declaration
See the [policy](https://support.google.com/googleplay/android-developer/answer/10208820).

- **Core functionality:** SMS-based money management (budget tracking).
- **Permissions:** `RECEIVE_SMS`, `READ_SMS`.
- **Why:** The app records payments from bank transaction SMS. `RECEIVE_SMS` detects a new payment. `READ_SMS` adds past payments when the user taps "Scan Old SMS". Banks do not offer another way for an app without a server to learn of these payments.
- **Data handling:** Only messages from bank senders on the user's list are parsed. Nothing is sent off the device by the app, which has no internet permission. No data is sold or shared.

The form may ask for a video. Record: the first-run explanation, agreeing, the system permission prompt, a bank SMS arriving, the notification, saving the expense, and "Scan Old SMS".

## Data safety form
Google counts data as collected when it leaves the device. The app sends nothing: no data collected, no data shared. Android's own backup and files the user exports are started or controlled by the user. Read Google's current definitions before you confirm these answers; you are responsible for them.

## Before you submit
- Test the release build on a real phone: first run with "Agree" and with "Not now", a real bank SMS, scan, app lock, camera, location, widget, export and import.
- If you have the old sideloaded app, run "Back up now" in it, install the new one and use "Restore from file".
