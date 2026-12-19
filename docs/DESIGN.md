# Design notes

The app is for one person reading their own spending on a phone, mostly in one hand. The first
question is "what did I spend and who owes me", so those two numbers sit at the top. Layout follows
iOS habits on Android: bottom tabs, large titles that shrink on scroll, grouped rounded cards on a
tinted page, and selection that starts with press and hold. Colours are vivid in both themes.

## Tokens (`ui/theme`)

| Role | Light | Dark | Used for |
| --- | --- | --- | --- |
| Page and card | `#F2F2F7`, `#FFFFFF` | `#0F0F17`, `#1C1C28` | Background and grouped areas |
| Ink | `#0B0B14`, soft `#5F5F6B` | `#F2F2F7`, soft `#B0B0BE` | Text; money out is plain ink |
| Indigo | `#5B46F6` | `#9D92FF` (Spent card `#4A37D6`) | Buttons, add button, selection, Spent card |
| Amber | text `#8F5300`, tint `#FFEDC2` | text `#FFC53D`, tint `#433100` | Owed to you |
| Gain | `#0A7A39` | `#3DDC84` | Money in (always with a plus sign) |
| Categories | solid, tint and ink per category: Food orange, Bills violet, Travel blue, Shopping pink, Entertainment teal, Health green, Other gray | same solids, lighter inks on dark tints | Icon tile and bar (solid), chips and legend (tint, ink) |

Shapes: 8 and 12 dp on fields and chips, 20 dp on grouped cards, 28 dp on the Spent card and sheets.
Type is the system sans with tabular digits on figures; titles and the large figure are bold. No
font files ship with the app.

## Screens

- **Tabs:** Transactions, Owed, Repeats, Settings. Scan Old SMS, Bank senders and Backup open over
  Settings with a back chevron.
- **Add and edit sheets:** large amount, merchant, category chips, Mine / Split / Lent, your share.
- **Shared pieces:** `ui/components/Grouped.kt` (group card, rows, switch row, back bar, search,
  empty message).

## Rules kept from the unslop review

No emoji as illustrations, no tracked capitals, no status dots (the category bar is labelled with
text), sentence case, credits marked with a plus sign and not by colour alone, Back works on every
sub-screen.

## Limits

- The tabbed redesign was checked by screenshot on one phone (Android 16, dark mode). Light mode and large text have not been seen. Contrast is chosen by eye.
- Checked by compile, spotless, detekt, lint and the unit and Robolectric tests.
