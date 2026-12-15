# Needs a human decision

## 2026-12-15 - `multi-slot saves, career achievements, global leaderboard, and sign out work end to end`

Status: known failing test, not papered over. The rest of the suite is green.

What fails: after `nav_departments` the test looks for `dept_tile_save_slots` and the node is
absent from the semantics tree, so `performScrollTo` throws.

What is established:
- The hub does open on that control and its tiles render in the scrollable column
  (`department_hub_grid`); captured at 360x640 RTL in the same sequence, tiles visible.
- `dept_tile_save_slots` is a plain entry in the single hub tile list in `DepartmentHubView.kt`,
  with no condition around it.
- The sibling tutorial test reaches `dept_tile_career_profile` through the same control in the
  same list, so the path itself works.
- The bottom medallion now opens the hub instead of toggling it (a medallion labelled "open"
  that could close the screen was a real bug), and the failure did not change.
- Adding a 15 second `waitUntil` for the tile did not change it either.

So the difference is inside this test's own state, not in the hub. Next step that would settle
it: capture the screen from inside this exact test on a throwaway branch, rather than guessing
from the outside.
