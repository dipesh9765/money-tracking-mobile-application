# ADR 0006: Publish on Google Play with SMS permissions under the money management exception

Status: accepted. Replaces the decision in [ADR 0004](0004-sms-permissions-and-distribution.md).

## Context
The owner wants the app on Google Play. Google Play restricts `RECEIVE_SMS` and `READ_SMS` to default SMS, phone and assistant apps, with listed exceptions. ADR 0004 said this app fits none of them. That was wrong: the [policy](https://support.google.com/googleplay/android-developer/answer/10208820) (read 2026-12-04) lists "SMS-based money management", for example apps that track and manage budget, with `READ_SMS` and `RECEIVE_SMS` eligible. The exception is subject to Google's review.

Background location is allowed only when it is central to the app, which it is not here.

## Decision
1. Keep the SMS permissions and file the Permissions Declaration Form for the money management exception.
2. Remove `ACCESS_BACKGROUND_LOCATION`. A place is saved only while the app is in use.
3. Explain SMS and location access in the app before asking, and let the app work without SMS access.
4. Publish as `io.github.dipesh9765.expensetracker`, label "Expense Tracker". The code keeps the `com.expenseinterceptor` package names.

## Consequences
- Google can still refuse the declaration. The GitHub APK remains the fallback.
- Payments saved without asking usually have no place, because the app is closed when the SMS arrives.
- The new application ID installs beside an old sideloaded copy. Data moves with the CSV backup and restore, which does not carry SMS text, photos or settings.
- `PrivacyInvariantsTest` fails if background location returns.
