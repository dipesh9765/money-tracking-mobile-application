# Changelog

## Unreleased

### Add, edit and months
- The add and edit pop-ups use the same grouped cards and coloured amount card as the rest of the app, with Cancel at the top and the app blurred behind them (Android 12 and later).
- Swiping the month card left or right changes the month, like the arrows.

### Tabs
- The bottom bar is a floating frosted-glass capsule and the top bars are glass, with content scrolling behind them (blurred on Android 12 and later). Cards have a soft shine. Day names now scroll with their rows.
- Tapping a tab slides the highlight along the bar and slides the screens past, through every tab in between.

### Splits
- A split can list each person with their own share. "Split equally" divides the bill, "Paid me" takes a share off what is owed, and the Owed tab lists each person apart. They are stored as text such as `Sam: 120; Ganesh: 60 paid`, so CSV, Excel and backups carry them.

### Repeat payments
- Rows where an older import stored the amount ("Rs 55.00") as the merchant are named by their title, and left out when they have none.
- A due date that has passed reads "was due around ..., not recorded yet" instead of "next due".

### Photos
- A photo can be added while adding a transaction, not only when editing, and can be picked from the gallery as well as taken with the camera.
- The daily backup copies receipt photos beside the CSV file, and restoring copies them back. CSV and Excel files gain a `Photo` column with the file name.
- The Backup screen shows the folder's name, and no longer says Google Drive folders cannot be used.

### Navigation, deleting and look
- Bottom tabs for Transactions, Owed, Repeats and Settings replace the top bar menu. Scan Old SMS, Bank senders, Backup, Import, Export and Delete all are rows in Settings.
- Select several transactions by pressing and holding a row or tapping "Select", with "Select all" and one Delete button. Rows hidden by a search are not deleted.
- Swiping a row left now uncovers a Delete button instead of deleting at once. The edit sheet has "Delete transaction".
- A second delete replaces the earlier Undo bar instead of waiting behind it, Undo puts back every deleted row with its original id, and a row edited before a swipe is no longer restored with its old values.
- Vibration on press and hold, selecting, deleting, saving, switches, tabs and month arrows.
- Grouped cards, large titles, a filled card for the month's spending, solid category colours and new light and dark palettes. Adding by hand opens the keypad on the amount.

### Google Play
- The application ID is now `io.github.dipesh9765.expensetracker` and the app is called Expense Tracker (version 2.0.0). It installs beside an older copy; move data with "Back up now" and "Restore from file".
- First run explains SMS access and links the privacy policy before asking. The app can be used without it, and Settings can turn it on later.
- `ACCESS_BACKGROUND_LOCATION` is removed. A place is saved only while the app is in use. Turning places on shows an explanation first.
- Publishing notes in `docs/play/README.md`; the release workflow also builds the Android App Bundle.

### Fixed
- Failed, declined, unsuccessful and "will be debited" messages are no longer read as payments.
- "Unknown Merchant" can no longer be saved automatically or lend its category to other payments.
- The owed list adds up to the owed total, including repayments with no name.
- Category totals in the text export add up to Spent (splits, loans and refunds were counted wrongly).
- Receipt photos are deleted with "Delete all"; photos no transaction uses are removed at the next start.
- With app lock on, the recent-apps thumbnail and screenshots are blocked. Rotating, the camera and file pickers no longer lock the app, and the open screen or add form survives an unlock.
- Scan Old SMS keys messages on their send time, as the live receiver does, so a late SMS is not added twice.
- Editing no longer changes a removed or imported category to Other.
- The 5 MB import limit also applies when the file provider reports no size.
- The running month is compared with the same days of the month before, and the list moves to a new month on its own.
- A CSV file is read as CSV even when its provider calls it an Excel file.
- Receipt previews load in the background and upright; a phone with no camera app shows a message.

### Development
- Lint skips test sources, where its analyser crashed. Unused instrumented-test and Room testing dependencies, test-only money helpers and PROGRESS.md are gone.

### Removed
- The Dashboard tab, its charts and filters, and the Vico chart library. The app opens on the transaction list, and the bottom navigation bar is gone.

### Redesign
- New look: bright indigo for actions, amber for money owed to you, green for money in, near-white and near-black surfaces, category colours and icons, the system sans type.
- Home: a month pager (tap the month for custom dates), the large Spent figure, a colour bar of where the money went, an amber "owed to you" banner that lists every split and loan when tapped, and a dark bar at the bottom with search and add. The add button moved from the top bar to that bar, and Share moved from the floating button to the top bar.
- The add and edit sheets show the amount large, category chips with icons, Mine / Split / Lent, Half and A third buttons for your share, and "₹750 will show as owed to you".
- Backup folder errors say that Google Drive folders cannot be used, and the Backup screen says that Android backup is what copies the database to Drive.

### Added
- Remembered categories: Quick Add fills in the category last used for the same merchant (any letter case), until you pick one yourself.
- Saved without asking: a "Save later payments to this merchant without asking" tick in Quick Add. Debits from such a merchant are saved in the chosen category the moment the SMS arrives, with a quiet "Expense saved" notification. If the save fails you get the normal notification. Credits and other merchants still ask. Merchants can be removed in Settings.
- Names on owed money: Split, Lent and Repayment take an optional name. The owed banner opens a per-person list with a Remind button that shares a message.
- Refunds: a credit can be marked Refund. It lowers Spent and its category total and is not counted as received. CSV and Excel files carry `REFUND` in the Share column.
- "More than October" line under Spent, comparing with the month before (or the same-length period before a custom range). It follows the search.
- Account or card digits are read from the SMS ("A/c XX1234", "Card ending 1234"), saved, shown on the row and matched by search.
- Repeat payments screen: merchants paid three or more times about a month apart for about the same amount, with the next due date.
- Settings screen: your own categories, merchants saved without asking, app lock and payment locations.
- Notes on transactions, and a receipt photo from the edit sheet, stored in the app's private `files/receipts` folder.
- Payment places: with "Save payment locations" on, the phone's last known position is saved when an SMS arrives (or a transaction is added) and shown as a pin on the row and a "View where you paid" button; both open Google Maps or any map app through a `geo:` link. Adds `ACCESS_FINE_LOCATION`, `ACCESS_COARSE_LOCATION` and `ACCESS_BACKGROUND_LOCATION`; there is still no `INTERNET` permission.
- App lock using the phone's own PIN, pattern or fingerprint (`KeyguardManager`, no new dependency).
- Home-screen widget with this month's spending (`AppWidgetProvider`, no new dependency).
- CSV and Excel files gain `Person`, `Account`, `Note`, `Latitude` and `Longitude` columns; files with 6, 8 or 10 columns still import. The database is now version 5 (migration 4→5).
- Search box on the transaction list. It matches merchant, title, bank and category, and the totals follow it.
- An add button opens the Quick Add form for a transaction typed in by hand (it records a debit).
- The edit dialog changes the merchant and title as well as category, bank and direction.
- The figure block shows the amount received when there is any.
- Scan Old SMS adds only the messages you tick. Each new message has a checkbox, "Select all new" ticks them all, and "Add selected" saves them. Before, one button saved every new message.
- Shared and lent money. In Quick Add and the edit dialog a debit can be Mine, Split (you enter your part) or Lent, and a credit can be Mine or Repayment. Only your part counts in Total Spent, a repayment is not counted as received, and the summary card shows "Owed to you" across all dates. CSV and Excel files carry two new columns (`Share`, `MyShare`); older files still import. The database is now version 4.
- The SMS parser reads "deducted" and "charged" as debits, amounts written as "debited by 500.0" (SBI), "UPI/P2M/id/MERCHANT" (Axis) and "; MERCHANT credited" (ICICI) layouts, and drops the "VPA" label from merchants.
- Backup & restore (overflow menu): a daily CSV backup to a folder you choose, "Back up now", and a restore from file. Android backup now copies the database and sender list, so a reinstall can restore them ([ADR 0005](docs/adr/0005-backups.md)). Adds the `RECEIVE_BOOT_COMPLETED` permission.

### Changed
- `HandleIncomingSms` can hand the save to a background job; the SMS receiver keeps the process alive for it with `goAsync`.
- System Back on Scan Old SMS and Bank senders returns to the list instead of closing the app. Both screens use a standard top app bar that clears the status bar.
- Transaction rows show the bank and date on one line, mark money received with a plus sign, and drop the letter tile and the DEBIT/CREDIT badge.
- The empty list says "No transactions in this period", because the list is filtered by the chosen dates.
- Quick Add opens as a bottom sheet. The share options are rows with a one-line description each, not four filled buttons.
- The date pickers are outlined buttons with "to" between them. Delete all uses the error colour. The Quick Add save button grows with large text instead of clipping.

## 1.1.0

### Added
- Bank sender ids are editable inside the app (overflow menu → Bank senders); previously users had to edit a Kotlin file and rebuild.
- "Scan old SMS" shows which detected messages are new and which are already saved, and saving skips duplicates.
- Credits and debits are tracked separately: the summary shows spent and received, and the dashboard net total subtracts credits.
- CSV and Excel exports include bank and direction; older six-column files still import.
- Import reports duplicates and per-row errors; files over 5 MB or 50,000 rows are refused.
- 143 tests (there were none), Kover coverage gate (75%, measured 79.4% of non-UI lines), detekt with no baseline, Android Lint, ktfmt, R8 release builds and a CI workflow.
- Room schema export and tested migrations.
- SECURITY, PRIVACY, ARCHITECTURE, CONTRIBUTING, ADRs and an MIT license.

### Changed
- Amounts are stored and summed as integer paise instead of `Double` (database v3, migrated automatically).
- Architecture: domain layer with ports and use cases, Hilt bindings, and the 723-line `MainViewModel` split into Transactions, Dashboard and Transfer view models.
- One `DateRanges` class replaces three hand-written month calculations; weeks now start on Monday.
- Notifications are private on the lock screen and no longer overwrite each other.
- Android backup and device transfer are disabled, and cleartext traffic is off.
- Toolchain: Compose BOM, lifecycle, Room and AndroidX updated; Kotlin 2.2, AGP 9.0.

### Fixed
- `Rs.1234.56` was read as 123 and lakh-grouped amounts (`1,23,456.00`) as 1.
- UPI debits that say "credited to MERCHANT" were recorded as credits.
- Balances and limits ("Avl Bal Rs 5,000") could be taken as the transaction amount; OTP messages produced expense notifications.
- The bank name for `CF-HASTIB-S` was recorded as `S`.
- Long bank SMS split into several parts were parsed piece by piece.
- Re-scanning the inbox or re-importing a file duplicated every row.
- Export then import turned every credit into a debit and dropped the bank.
- Multi-line fields broke CSV import; spreadsheet rows after a gap were skipped.
- Tapping a second notification while the quick-add dialog was open kept showing the first transaction.
- "Total spent" included credits.
- CSV export could carry spreadsheet formulas from SMS text (formula injection).
- SMS text, amounts and merchants were written to logcat.
- A rotated screen could reset the quick-add form.

### Removed
- The unreachable SMS debug screen and its in-memory log of message previews.
- Unused strings and colours.
