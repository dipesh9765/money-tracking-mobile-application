## Handoff spec: Home, add sheet and edit sheet

### Overview
Home answers "what did I spend this month and who owes me". The add sheet records a transaction by
hand; the same pieces make the edit sheet. Platform: Android, Jetpack Compose, Material 3.

### Layout
Single column, 16 dp outer margin on cards and the bar, 24 dp inset on text. Home scrolls as one
list: figure block, owed banner, then day groups with sticky day headers. The top bar hides on
scroll down and returns on scroll up. The floating bar stays at the bottom and rides above the
keyboard.

### Design tokens used
| Token | Value | Usage |
| --- | --- | --- |
| `primary` | `#4F46E5` light, `#A5A1FF` dark | Add button, save button, selected segment |
| `tertiary` / `tertiaryContainer` | amber text and tint | Owed banner, split and lent labels, owed hint |
| `creditColor()` | `#15803D` / `#4ADE80` | Money in, with a plus sign |
| `floatingBarColor()` | `#111827` / `#2C323D` | Bottom bar |
| `categoryStyle(category)` | tint and ink pair | Icon tile, chip, category bar segment |
| `displayMedium` | system sans, medium, tabular digits | The Spent figure |
| `titleMedium` | 16 sp medium, tabular digits | Row amounts, banner amount |
| shapes | 8, 12, 16, 24, 28 dp | Chips, fields, banner, dialogs, sheets and pill buttons |

### Components
| Component | Variant | Notes |
| --- | --- | --- |
| Month pager | Top bar title | Chevrons move one month; the label opens "Choose dates" (two date pickers) |
| Figure block | Spent, count, received | Received appears only when above zero |
| Category bar | 10 dp, one segment per category | Segment width is the share, minimum 2%; legend shows the top three with percent |
| Owed banner | Closed, open | Shown when owed is above zero or the owed view is on; tap toggles the owed view |
| Expense row | Normal, credit, split, lent, repayment | Icon tile, merchant (or title), "Category, time", amount; amber label for non-own rows |
| Floating bar | Search field plus round add button | Placeholder "Search merchant, bank or category"; clear button when text is present |
| Add / edit sheet | Full height, modal | Large amount, merchant, category chips, Mine / Split / Lent (or Mine / Repayment for credits), your share, hint, save pill |

### States and interactions
| Element | State | Behavior |
| --- | --- | --- |
| Expense row | Tap | Opens the edit sheet |
| Expense row | Swipe left | Deletes, snackbar offers Undo |
| Owed banner | Tap | Lists every split, loan and repayment from all dates; banner text says so and shows "Show all" |
| Month chevron | Tap | Previous or next whole month; leaves the owed view |
| Save | Saving | Label "Saving...", button disabled, spinner |
| Share field | Invalid | Message "Your share must be from 0 up to the full amount" |

### Content
- Empty list: title "No transactions in this period", one line of help, "Add a transaction".
- Empty search: "Nothing matches your search", "Clear the search or widen the dates."
- Long merchant names: one line, ellipsis.
- Large text: rows grow; the save button has a minimum height of 56 dp, not a fixed one.

### Motion
Platform defaults only: sheet slide, swipe reveal, snackbar. No decorative animation.

### Accessibility
- Credits carry a plus sign as well as green. Amber labels carry text.
- Icon-only buttons have descriptions: "Previous month", "Next month", "Share or export",
  "More options", "Add transaction", "Clear search".
- Focus order on the sheet follows reading order: amount, merchant, category, counts as, share, title, save.
- Category icons are decorative; the category name is always in the row text.
