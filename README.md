# Expense Tracker

**A privacy-first Android app that reads bank transaction SMS on the device, turns them into categorised expenses in two taps, and never talks to a server.**

[![CI](https://github.com/dipesh9765/money-tracking-mobile-application/actions/workflows/android-ci.yml/badge.svg)](https://github.com/dipesh9765/money-tracking-mobile-application/actions/workflows/android-ci.yml)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.2-7F52FF?logo=kotlin&logoColor=white)](https://kotlinlang.org/)
[![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?logo=jetpackcompose&logoColor=white)](https://developer.android.com/jetpack/compose)
[![Hilt](https://img.shields.io/badge/DI-Hilt-34A853)](https://dagger.dev/hilt/)
[![License](https://img.shields.io/badge/License-MIT-green.svg)](LICENSE)

A bank texts you "Rs.1,234.50 debited from A/c XX1234 at BIG BAZAAR". The app recognises it, posts a notification, and a tap opens a small dialog with amount, merchant and bank already filled in. Pick a category, save. The same engine can backfill months of old messages and import/export CSV, Excel and PDF.

## Why it is interesting

- **The parser is the product, and it is tested like one.** [`SmsParser`](app/src/main/java/com/expenseinterceptor/domain/sms/SmsParser.kt) is pure Kotlin with 16 table-driven tests. It understands Indian amount formats (`Rs.1234.56`, `1,23,456.00`, `₹`), ignores OTPs and offers, never mistakes an available balance for the amount, and classifies UPI messages that say *"debited ... credited to MERCHANT"* as debits. [The rules are written down](ARCHITECTURE.md#how-an-sms-becomes-an-expense).
- **Money is integer paise.** `Double` rounding drift cannot appear in totals; a `Money` value class does the arithmetic ([ADR 0001](docs/adr/0001-money-as-integer-paise.md)).
- **Privacy is enforced by tests, not just promised.** A build fails if the manifest gains `INTERNET`, the backup rules include more than the database and sender list, an HTTP library appears, or code logs through `Log.d`/`println`. Notifications are private on the lock screen. See [PRIVACY.md](PRIVACY.md).
- **No duplicates.** Live SMS, inbox rescans and file imports all converge on the same rows through a message fingerprint and a content check ([ADR 0003](docs/adr/0003-sms-dedupe-key.md)).
- **Lossless data portability.** CSV and Excel exports include bank and direction and re-import identically; CSV output is hardened against spreadsheet formula injection from hostile SMS text.
- **Tooling and CI.** Layered architecture with ports and use cases, Hilt, Room with exported schemas and tested migrations, 232 tests, detekt with an empty baseline, Android Lint, ktfmt, a coverage gate, R8, and CI.

## Features

| Area | What you get |
| :-- | :-- |
| Interception | Receiver for incoming bank SMS; long messages sent in several parts are joined before parsing |
| Quick categorise | Notification opens a transparent dialog, prefilled; handles several notifications in a row |
| Bank senders | Add or remove the sender ids you trust in the app (no source edits). Defaults cover common Indian banks |
| Transactions | Month arrows or custom dates, search by merchant, title, bank or category (totals follow the search), add a transaction with the + button, tap to edit merchant, title, category, bank and direction, totals for spent and received |
| Deleting | Press and hold a row (or tap Select) to pick several and delete them together; swipe left to uncover a Delete button; or delete from the edit sheet. Each offers Undo, with a vibration on selecting and deleting |
| Navigation | Bottom tabs: Transactions, Owed, Repeats, Settings |
| Shared and lent money | Mark a payment as Split (you enter your part) or Lent, and a credit as Repayment. Only your part counts as spent, a repayment is not income, and the summary shows what is owed to you across all dates |
| Names on owed money | Split, Lent and Repayment take a name. The Owed tab shows who owes what, with a Remind button that shares a message |
| Refunds | A credit can be marked Refund; it lowers what you spent (and its category) instead of counting as money received |
| Remembered categories | A merchant you categorised before gets the same category next time. Tick "Save later payments to this merchant without asking" and later debits from it are saved with a quiet notification |
| Compare and accounts | The Spent figure says how much more or less than the month before. The account or card digits in the SMS ("A/c XX1234") are saved, shown on the row and searchable |
| Repeat payments | Repeats tab: rent, EMIs and subscriptions found from payments about a month apart, with the next due date or a note that it has passed |
| Your own categories | Add or remove categories in Settings; they sit beside the built-in ones |
| Splits | Give each person their own share, split equally, and tick who has paid |
| Notes and receipts | A note on any transaction, and a photo of the bill or split, taken with the camera or picked from the gallery, when adding or editing (kept in the app's private storage) |
| Payment places | Optional. The phone's last known location when a payment arrives is saved; a pin on the row, or the edit sheet, opens it in Google Maps |
| App lock and widget | Optional lock using the phone's PIN, pattern or fingerprint. A home-screen widget shows this month's spending |
| Scan old SMS | Backfill a date range from the inbox; shows which messages are new and which are already saved, and adds only the ones you tick |
| Backup | Android backup of the database, plus a daily CSV and the receipt photos to a folder you choose; restore from that file after a reinstall |
| Export | Formatted text, CSV, Excel (.xlsx), PDF through the share sheet; files are deleted after a day |
| Import | CSV or Excel, duplicate-safe, row-level error report, 5 MB / 50,000 row limits |

## Architecture

```mermaid
flowchart LR
    SMS[(Bank SMS)] --> Receiver[SmsReceiver]
    Receiver --> Handle[HandleIncomingSms]
    Handle --> Parser[SmsParser<br/>pure Kotlin]
    Handle --> Notifier[ExpenseNotifier port]
    Notifier --> Tap[Notification tap]
    Tap --> QuickAdd[QuickAdd<br/>ViewModel]
    UI[Compose UI] --> VMs[Transactions · Transfer<br/>Scan · Senders]
    VMs --> UseCases[ScanSmsInbox · SaveScanned]
    VMs --> Repo[ExpenseRepository port]
    QuickAdd --> Repo
    UseCases --> Repo
    UseCases --> Inbox[SmsInbox port]
    Repo --> Room[(Room / SQLite<br/>integer paise)]
    VMs --> Transfer[CSV · Excel · PDF codecs]
```

The domain layer (`domain/`) has no Android imports except `javax.inject`; Android details (content provider, notifications, SharedPreferences, FileProvider) live behind ports in `data/` and `notification/` and are bound by one Hilt module. Details and trade-offs are in [ARCHITECTURE.md](ARCHITECTURE.md) and [docs/adr](docs/adr).

```
app/src/main/java/com/expenseinterceptor/
├── domain/         Money, Expense, DateRanges, SmsParser, use cases, ports (no Android)
├── data/
│   ├── local/      Room entity, DAO, migrations (schemas exported to app/schemas)
│   ├── repository/ RoomExpenseRepository
│   ├── sms/        ContentResolverSmsInbox
│   ├── settings/   SharedPrefsSenderSettings
│   └── transfer/   CSV / Excel codecs, exporter, importer, file store, PDF writer
├── notification/   AndroidExpenseNotifier
├── receiver/       SmsReceiver (Hilt entry point)
├── di/             Hilt modules
└── ui/             Compose screens and view models (main, quickadd, scan, settings)
```

## Quick start

Requirements: JDK 17, Android SDK 36 (min SDK 26), Android Studio with AGP 9.

```bash
git clone https://github.com/dipesh9765/money-tracking-mobile-application.git
cd money-tracking-mobile-application
echo "sdk.dir=/path/to/Android/Sdk" > local.properties   # Android Studio does this for you
./gradlew assembleDebug                                   # app/build/outputs/apk/debug
```

Install the APK, agree to **SMS** and **Notification** access (or skip it and add payments by hand), then open **Settings → Bank senders** and add the id your bank uses (for `VM-HDFCBK-S` add `HDFCBK`).

### Commands

| Command | What it does |
| :-- | :-- |
| `./gradlew testDebugUnitTest` | 221 JVM tests (Robolectric for Room, receiver and UI smoke tests) |
| `./gradlew koverHtmlReportDebug` | Coverage report in `app/build/reports/kover` |
| `./gradlew spotlessApply` | Format with ktfmt |
| `./gradlew detekt lintDebug` | Static analysis |
| `./gradlew assembleRelease` | Minified release APK (signed only if a keystore is configured) |

### Signed releases

Push a version tag (`git tag v1.1.0 && git push origin v1.1.0`) and the [release workflow](.github/workflows/release.yml) builds the APK and attaches it to a GitHub release. Add the secrets `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS` and `KEY_PASSWORD` to sign it; without them the APK is unsigned.

## Permissions

| Permission | Why |
| :-- | :-- |
| `RECEIVE_SMS` | Be told when a bank SMS arrives |
| `READ_SMS` | Backfill from the inbox ("Scan old SMS") |
| `POST_NOTIFICATIONS` | Show the "tap to categorise" notification |
| `ACCESS_FINE_LOCATION`, `ACCESS_COARSE_LOCATION` | Only if you turn on "Save payment locations" in Settings |
| `RECEIVE_BOOT_COMPLETED` | Keep the daily backup job after a reboot |

There is no `INTERNET` permission; CI fails if one appears.

## Engineering quality

| Area | What is in place |
| :-- | :-- |
| Tests | 232 tests: parser tables, money, date ranges (including DST and zones), CSV/Excel round trips and error paths, use cases, every view model (Turbine), Room against real SQLite, **v1→v5, v2→v5 and v4→v5 migrations**, the receiver driven by real SMS PDUs, and a smoke test that boots the real activity with the real Hilt graph |
| Mutation spot check | Breaking the formula guard or the debit/credit order fails 14 tests |
| Coverage | Kover, 77.9% of non-UI lines, 75% enforced in CI |
| Static analysis | ktfmt (Spotless), detekt with **no baseline**, Android Lint with `abortOnError` |
| Privacy checks | `PrivacyInvariantsTest` plus a CI step that inspects the merged release manifest |
| Release | R8 minify and resource shrinking, tag-triggered release workflow |

## Known limitations

- Not run on a physical device in this overhaul: the SMS receiver, notification permission flow, Android 13+ prompts, PDF rendering and the minified release APK were verified through Robolectric and builds only. Smoke-test on a phone before sharing an APK.
- `READ_SMS` and `RECEIVE_SMS` are restricted permissions on Google Play. Publishing needs a declaration under the money management exception, which Google reviews ([ADR 0006](docs/adr/0006-google-play.md), [publishing notes](docs/play/README.md)).
- Payment places are the phone's last known position, ignored if older than 10 minutes, and saved only while the app is in use: a payment you add, or one you open within 10 minutes of its SMS. Payments saved without asking usually have none. The place is where the phone was, which can differ from the shop.
- The app lock setting, own categories and trusted merchants are not in the backups, so a restored phone starts without them. Android backup does not carry receipt photos; the daily folder backup does. CSV and Excel files name each photo but do not contain it.
- App lock covers the main screen only; the Quick Add form opened from a notification and the home-screen widget are not locked. A camera or file picker the app opened may stay up for 2 minutes before the app asks again.
- Parsing is heuristic and tuned for Indian bank formats. A new bank format may need a parser rule; add a row to `SmsParserTest` first.
- Two byte-identical SMS on the same UTC day collapse into one expense (see ADR 0003). Real bank messages carry balances or references, which makes this rare.
- The database is not encrypted (ADR 0002). Anyone with the unlocked device or root can read it.
- Backups: Android backup is on for the database and sender list, and a daily CSV goes to a folder you choose, not a Drive folder ([ADR 0005](docs/adr/0005-backups.md)). The CSV does not carry the SMS text.
- The time zone is read at launch.

## Roadmap

Budgets per category, per-bank parser rule packs loaded from a file, and an instrumented test suite for the Android 13+ permission flow.

## Contributing and license

See [CONTRIBUTING.md](CONTRIBUTING.md) and [SECURITY.md](SECURITY.md). Released under the [MIT License](LICENSE).
