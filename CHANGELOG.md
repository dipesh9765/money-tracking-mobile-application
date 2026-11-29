# Changelog

## Unreleased

### Removed
- The Dashboard tab, its charts and filters, and the Vico chart library. The app opens on the transaction list, and the bottom navigation bar is gone.

### Redesign
- New look: bright indigo for actions, amber for money owed to you, green for money in, near-white and near-black surfaces, category colours and icons, the system sans type.
- Home: a month pager (tap the month for custom dates), the large Spent figure, a colour bar of where the money went, an amber "owed to you" banner that lists every split and loan when tapped, and a dark bar at the bottom with search and add. The add button moved from the top bar to that bar, and Share moved from the floating button to the top bar.
- The add and edit sheets show the amount large, category chips with icons, Mine / Split / Lent, Half and A third buttons for your share, and "₹750 will show as owed to you".
- Backup folder errors say that Google Drive folders cannot be used, and the Backup screen says that Android backup is what copies the database to Drive.

### Added
- Search box on the transaction list. It matches merchant, title, bank and category, and the totals follow it.
- An add button opens the Quick Add form for a transaction typed in by hand (it records a debit).
- The edit dialog changes the merchant and title as well as category, bank and direction.
- The figure block shows the amount received when there is any.
- Scan Old SMS adds only the messages you tick. Each new message has a checkbox, "Select all new" ticks them all, and "Add selected" saves them. Before, one button saved every new message.
- Shared and lent money. In Quick Add and the edit dialog a debit can be Mine, Split (you enter your part) or Lent, and a credit can be Mine or Repayment. Only your part counts in Total Spent, a repayment is not counted as received, and the summary card shows "Owed to you" across all dates. CSV and Excel files carry two new columns (`Share`, `MyShare`); older files still import. The database is now version 4.
- The SMS parser reads "deducted" and "charged" as debits, amounts written as "debited by 500.0" (SBI), "UPI/P2M/id/MERCHANT" (Axis) and "; MERCHANT credited" (ICICI) layouts, and drops the "VPA" label from merchants.
- Backup & restore (overflow menu): a daily CSV backup to a folder you choose, "Back up now", and a restore from file. Android backup now copies the database and sender list, so a reinstall can restore them ([ADR 0005](docs/adr/0005-backups.md)). Adds the `RECEIVE_BOOT_COMPLETED` permission.

### Changed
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
