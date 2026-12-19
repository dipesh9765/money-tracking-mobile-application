# ADR 0005: Backups

Status: accepted. Replaces decisions 2 and 3 of [ADR 0002](0002-local-only-no-backup-no-encryption.md).

## Context
Android deletes an app's private data when the app is uninstalled. The owner reinstalls the app now and then and wants their transactions back as they were. ADR 0002 turned all backup off, so a reinstall started from nothing unless the owner had exported by hand.

## Decision
1. **Android Auto Backup is on** (`allowBackup="true"`). The rules copy only the database and `sender_settings.xml`, to the owner's Google backup and to a new phone. Export files and the backup-folder setting are not copied. `PrivacyInvariantsTest` fails the build if the rules include anything else.
2. **A daily file backup.** A system job (`BackupJobService`, once a day, kept across reboots) writes every transaction to `expense-backup.csv` in a folder the owner chooses with the system folder picker. Restoring uses the normal CSV import, which skips duplicates.
3. Some cloud folder providers refuse to create files for other apps. An earlier build saw this with Google Drive ("failed to create folder"); on 2026-12-19 a Drive folder on the owner's phone accepted the CSV, so the app no longer says Drive cannot be used. A direct Drive upload would need the `INTERNET` permission, Google sign-in and an OAuth client, so it was not built.
4. An empty database is never written out, so a reinstall cannot overwrite the last good file before it is restored.
5. The app still has **no `INTERNET` permission**. Google's backup runs in the system, not in the app. The new permission is `RECEIVE_BOOT_COMPLETED`, for the job.
6. Each receipt photo is copied beside the CSV, once (again if the sizes differ). The CSV `Photo` column names it, and photos named by restored rows are copied back. A name the app could not have made is ignored.

## Consequences
- The database holds the text of bank SMS, and it now goes to the owner's Google account when Google backup is on. Turning backup off in Android settings stops that, and the folder backup still works. PRIVACY.md says this.
- The CSV has no SMS text or duplicate key, so a restore from file loses the original SMS body. A restore from Google backup keeps everything.
- After a reinstall the folder permission is gone, so the owner picks `expense-backup.csv` once. Android does not let a fresh install read an old folder on its own.
- Own categories, trusted merchants and the app lock and location switches live outside the database and the sender list, so neither backup carries them. Receipt photos are in the folder backup only. Photos of deleted transactions stay in the folder. Notes, names, accounts and places are database columns and are in both backups.
- The file is rewritten in place. A crash during the write loses that day's copy, and the previous day's is already overwritten.
