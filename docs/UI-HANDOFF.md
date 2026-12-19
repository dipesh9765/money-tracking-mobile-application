## Handoff spec: tabs, transaction list and sheets

### Overview
The Transactions tab answers "what did I spend this month and who owes me". Platform: Android,
Jetpack Compose, Material 3.

### Layout
Bottom bar with four tabs. Each tab has a large title that shrinks on scroll. Content is grouped in
rounded cards, 16 dp from the screen edge. Transactions tab, top to bottom: search field, Spent card
(month arrows), category card, owed card, one card per day under a pinned day name. The add button
floats bottom right.

### Components
| Component | Notes |
| --- | --- |
| Spent card | Arrows move one month; the month name opens "Choose dates" |
| Category card | One segment per category, minimum 2%; the top three named with percent |
| Owed card | Shown when owed is above zero; opens the Owed tab |
| Transaction row | Icon tile, merchant or title, "Category, time", amount; amber label for non-own rows |
| Selection bar | Replaces the tabs: "Delete (N)"; the title bar shows "N selected", Cancel, Select all |
| Add / edit sheet | Large amount, merchant, category chips, Counts as, save button; edit has "Delete transaction" |

### States and interactions
| Element | Action | Behavior |
| --- | --- | --- |
| Row | Tap | Edit sheet; while selecting, picks or unpicks |
| Row | Press and hold | Starts selecting with this row |
| Row | Swipe left | Uncovers Delete; nothing is deleted until it is tapped |
| Delete (N) | Tap | Asks first, then deletes; only rows currently listed |
| Any delete | After | "Undo" bar; a newer delete replaces it |
| Back | Press | Leaves selection, then a pushed screen, then returns to Transactions |

### Vibration
Press and hold, pick, unpick, swipe open, delete, save, a save error, switches, tab change, month
arrows and the add button. Uses `LocalHapticFeedback`; some older phones ignore some types.

### Motion
Bars are blurred glass over the content (`ui/components/Glass.kt`). Tabs slide past each other with one highlight moving along the bar, pushed screens slide, rows animate when added or removed.

### Accessibility
- Each row has a "Delete" accessibility action, so swiping is not required.
- Selected state is announced while selecting.
- Credits carry a plus sign as well as green.
- Icon-only buttons have descriptions: "Previous month", "Next month", "Share or export",
  "Add transaction", "Clear search", "Delete", "Back".
