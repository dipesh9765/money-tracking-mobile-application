# Privacy

Expense Tracker (application ID `io.github.dipesh9765.expensetracker`) does not collect, transmit or share any data. It has no account, no server, no analytics and no network permission.

## What the app reads
| Data | When | Why |
| :-- | :-- | :-- |
| Incoming SMS from the senders **you** list | When a message arrives | To detect a bank transaction and offer to categorise it |
| Past SMS from those senders | Only when you tap "Scan old SMS" | To backfill earlier transactions. Messages from other senders are discarded immediately and never shown |

## What the app stores
On the device only, in the app's private database:
amount, merchant, category, optional note, bank, account or card digits, direction, how it counts (yours, split, lent, repayment or refund), who owes you, timestamp, the text of the bank SMS you saved and, if you turned it on, the place the payment was made. Receipt photos you take or pick from the gallery are kept as files in the app's private folder. The list of your own categories, the merchants you chose to save automatically, and the app lock and location switches are kept in the app's private settings.

## Location
Off until you turn on "Save payment locations" in Settings, read the explanation and allow location access. The app reads the phone's last known position (it never starts a GPS fix) only while you are using it: when you add a transaction, or open one within 10 minutes of its SMS. It never reads location in the background. Latitude and longitude are kept with that transaction. Nothing is sent anywhere by the app. "View on map" hands the coordinates to the map app on your phone, which is a separate app with its own privacy terms. The place is where the phone was, which may differ from the shop. Turn the setting off to stop saving places; places already saved stay until you delete the transaction. They are part of the database, so Android backup and the CSV and Excel files include them.

## What leaves the device
Nothing, unless you choose **Share / Export** or keep Android backup and the daily file backup on (see Backups). Export writes a file to the app cache, hands it to the app you pick in the share sheet, and deletes it after 24 hours. What the receiving app does with it is up to you.

## Backups
Two copies leave the app's private storage, both on purpose:

- **Android backup.** Your database (including the text of saved bank SMS) and your bank sender list are included in Android's backup to your Google account and in phone-to-phone transfer. Turn off backup in Android settings to stop this.
- **Daily file backup.** Once a day the app writes your transactions (not the SMS text) to `expense-backup.csv`, and copies your receipt photos beside it, in a folder you choose on the phone, an SD card or a synced folder. If that folder is in a cloud service such as Google Drive, the files go to that service. You can see and delete them; deleting a transaction does not remove its photo from that folder.

To restore after a reinstall, Android restores the database by itself when Google backup is on, or you pick `expense-backup.csv` under Backup & restore. See [ADR 0005](docs/adr/0005-backups.md).

## Deleting your data
"Delete all transactions" in Settings removes every expense and receipt photo. A photo belonging to a single deleted or edited transaction is removed the next time the app starts, once it is an hour old. Uninstalling the app removes the database and settings.

## Permissions
`RECEIVE_SMS`, `READ_SMS` and `POST_NOTIFICATIONS`, plus `RECEIVE_BOOT_COMPLETED` for the backup job. `ACCESS_FINE_LOCATION` and `ACCESS_COARSE_LOCATION` are used only if you turn on "Save payment locations". You can refuse SMS access and add payments by hand. See the [README](README.md#permissions) and [ADR 0006](docs/adr/0006-google-play.md).

## Contact
Open an issue at https://github.com/dipesh9765/money-tracking-mobile-application/issues. Do not post bank messages or account numbers there.
