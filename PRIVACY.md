# Privacy

Expense Interceptor does not collect, transmit or share any data. It has no account, no server, no analytics and no network permission.

## What the app reads
| Data | When | Why |
| :-- | :-- | :-- |
| Incoming SMS from the senders **you** list | When a message arrives | To detect a bank transaction and offer to categorise it |
| Past SMS from those senders | Only when you tap "Scan old SMS" | To backfill earlier transactions. Messages from other senders are discarded immediately and never shown |

## What the app stores
On the device only, in the app's private database:
amount, merchant, category, optional note, bank, direction, how it counts (yours, split, lent or repayment), timestamp and the text of the bank SMS you saved.

## What leaves the device
Nothing, unless you choose **Share / Export** or keep Android backup and the daily file backup on (see Backups). Export writes a file to the app cache, hands it to the app you pick in the share sheet, and deletes it after 24 hours. What the receiving app does with it is up to you.

## Backups
Two copies leave the app's private storage, both on purpose:

- **Android backup.** Your database (including the text of saved bank SMS) and your bank sender list are included in Android's backup to your Google account and in phone-to-phone transfer. Turn off backup in Android settings to stop this.
- **Daily file backup.** Once a day the app writes your transactions (not the SMS text) to `expense-backup.csv` in a folder you choose on the phone, an SD card or a synced folder. Google Drive folders cannot be used (Drive does not let apps save files there). You can see and delete that file. The Android backup above is what puts a copy in your Google Drive.

To restore after a reinstall, Android restores the database by itself when Google backup is on, or you pick `expense-backup.csv` under Backup & restore. See [ADR 0005](docs/adr/0005-backups.md).

## Deleting your data
"Delete all" in the menu removes every expense. Uninstalling the app removes the database and settings.

## Permissions
`RECEIVE_SMS`, `READ_SMS` and `POST_NOTIFICATIONS`. See the [README](README.md#permissions) and [ADR 0004](docs/adr/0004-sms-permissions-and-distribution.md).
