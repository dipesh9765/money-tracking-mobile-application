# Working agreements

These apply to every change in this repository, without being asked.

## Code: ponytail (lazy senior dev)

Rules from [DietrichGebert/ponytail](https://github.com/DietrichGebert/ponytail) (MIT), level `full`.
The best code is the code never written. Solve the whole problem with the least new code.

Before writing, read the task and the code it touches, and list every place the change must reach: callers, tests, fixtures, config, exports.

Take the first option that fully works:

1. Skip features, options and flexibility nobody asked for, and name what you skipped in one line.
2. Reuse what the codebase already has, the way the surrounding code does.
3. Use the standard library or a platform feature, unless the project has its own.
4. Use an installed dependency. Never add one for a few lines.
5. If it fits in one line a reader gets at a glance, write one line.
6. Otherwise write the minimum code that works.

- Be lazy about the solution, never about the change: finish every part the task needs, including the callers, tests and fixtures it breaks.
- No abstraction, wrapper, option, config or "for later" code nobody asked for. Deletion beats addition. Keep the existing structure and conventions.
- Comment only the why the code cannot show, in one line.
- Bug fix: grep every caller of the function first, then fix the root cause once in the shared code.
- Moved or merged code keeps its error handling and validation.
- New non-trivial logic (a branch, loop, parser, money, security, a new script) gets one small test or an assert-based self-check.
- A shortcut with a known limit gets a comment: `shortcut: <the limit>, <when to upgrade>`.
- Never cut: validation at trust boundaries, error handling that prevents data loss, security, accessibility, anything the user asked for.

End each reply with one or two lines: what you skipped or did not check, and any risk the user must know.

## Prose: unslop

Rules from [theclaymethod/unslop](https://github.com/theclaymethod/unslop) (MIT), applied to READMEs, docs, commit messages, UI copy and replies.

- Edit only confirmed defects. Leave every other sentence as it is.
- Replace vague headings and praise ("robust", "seamless", "real engineering") with the actual actor, action or result.
- Cut transitions, closing recaps and any payoff the text does not support. No winner/loser contrasts in body copy.
- Keep facts, numbers, scope, quotations, code and acknowledged uncertainty exactly.
- Do not invent claims when rewording. Technical and literal uses of a word are not slop.
- Prefer plain sentences. Avoid em dashes, stacked bold lead-ins and rule-of-three padding.

## UI: unslop-anything

The project skill in `.claude/skills/unslop-anything/` is vendored from [erkamyaman/unslop-anything](https://github.com/erkamyaman/unslop-anything) (MIT) at commit `5b8fd8c`. It finds and fixes AI-looking UI and UX.

- Use it for any screen, theme or Compose component change: `/unslop-anything review`, `treat`, `scan`, `chart` or `follow-up`.
- Run the detector with `node .claude/skills/unslop-anything/scripts/detect.js app/src/main --json` and verify each hit in context before acting on it.
- Follow its rules that do not bend: ask before moving a frequently used control, changing navigation or the visual identity, or adding a dependency.
