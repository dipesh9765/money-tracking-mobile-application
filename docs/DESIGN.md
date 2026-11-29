# Design notes

The app is for one person reading their own spending on a phone, mostly in one hand. The first
question is "what did I spend and who owes me", so those two numbers sit at the top. The look is
bright and clean: near-white (or near-black) surfaces, one indigo for actions, amber for money owed
to you, green for money in, and a colour for each category.

## Tokens (`ui/theme`)

| Role | Light | Dark | Used for |
| --- | --- | --- | --- |
| Surface | `#FFFFFF`, containers `#F7F8FA` to `#E1E5EB` | `#111318`, containers `#161A21` to `#2C323D` | Page and grouped areas |
| Ink | `#111827`, soft `#5B6472` | `#E7E9EE`, soft `#A3ABB7` | Text; money out is plain ink |
| Indigo | `#4F46E5` | `#A5A1FF` | Buttons, the add button, selected segments |
| Amber | text `#9A5B00`, tint `#FFF4D6` | text `#FFC857`, tint `#3A2A00` | Owed to you: banner, split and lent labels |
| Gain | `#15803D` | `#4ADE80` | Money in (always with a plus sign) |
| Bar | `#111827` | `#2C323D` | The floating search and add bar |
| Categories | tint and ink pairs: Food orange, Bills violet, Travel blue, Shopping pink, Entertainment teal, Health green, Other gray | lighter inks on dark tints | Icon tile, chip, bar segment |

Shapes: 8 and 12 dp on fields and chips, 16 to 20 dp on the banner and fields, 28 dp on sheets and
pill buttons. Type is the system sans with tabular digits on figures; the large figure is medium
weight. No font files ship with the app.

## Screens

- **Home:** month pager, "Spent" figure, category bar, owed banner, day-grouped list, floating bar.
  Handoff details are in [UI-HANDOFF.md](UI-HANDOFF.md).
- **Add and edit sheets:** large amount, merchant, category chips, Mine / Split / Lent, your share.
- **Backup, Scan, Senders:** grouped sections and flat rows in the same tokens.

## Rules kept from the unslop review

No emoji as illustrations, no tracked capitals, no status dots (the category bar is labelled with
text), sentence case, credits marked with a plus sign and not by colour alone, Back works on every
sub-screen.

## Limits

- Checked by compile, spotless, detekt, lint, the unit and Robolectric tests, and on one phone
  (a vivo V2427). Not checked on other screen sizes, tablets or Android versions below the phone's.
- Contrast of the amber and category inks on dark tints has been chosen by eye, not measured.
