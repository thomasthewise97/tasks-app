# TickTick import

## Task backup CSV

TickTick web: Settings → Backup → Generate Backup. The file is a CSV named like `TickTick-backup-YYYY-MM-DD.csv`.

The importer skips the metadata preamble (`Date`, `Version`, and the multi-line `Status` legend) and finds the header row by the `Folder Name`, `List Name`, and `Title` columns. Both the 7.0 layout and the 7.1+ layout with a `Kind` column are accepted.

| TickTick column | Tasks field |
| --- | --- |
| Folder Name | Category. Blank folder means the list is ungrouped. |
| List Name | List. `Inbox` maps to Inbox. |
| Title | Task title |
| Content | Notes. Checklist rows use `▫` open and `▪` done lines as checklist items. |
| Tags | Comma-separated tags |
| Due Date / Start Date | Due date. Start Date is used when Due Date is empty. |
| Is All Day | All-day flag. Timed tasks keep the local clock time. |
| Timezone | Used to convert the exported instant into a local date and time. |
| Reminder | One or more offsets: `-PT15M`, `TRIGGER:-PT1H`, `PT0S`, separated by `;` or `,` |
| Repeat | `FREQ=DAILY`, `WEEKLY` with `BYDAY`, `MONTHLY`, `YEARLY`, `INTERVAL`. `RRULE:` prefix is optional. |
| Priority | 0 none, 1 low, 3 medium, 5 high |
| Status | 0 open, 1 or 2 completed, -1 treated as completed |
| Completed Time | Completion timestamp kept on the task and in completed history |
| taskId / parentId | Subtask parent link |

TickTick's CSV does not include `repeatFrom`. After-completion repeats are imported as ordinary calendar repeats unless the Repeat cell itself marks completion-based recurrence. Custom `ERULE` dates are skipped with a warning.

Completed repeating occurrences in the backup stay completed. The open row for that series is imported as the live repeating task.

## Habit export

TickTick's official task CSV does not include habits. The desktop app can export habits as an Excel workbook, one sheet per habit.

Each sheet starts with a Basic Information block (`Habit Name`, `Habit Status`, `Frequency`, `Reminder`) and a log table with `Date`, `Time`, `Status`, `Total check-ins`, `Mood`, and `Habit Log`. Completed rows become check-ins. `Habit Log` becomes the written journal text.

Import the `.xlsx` from Settings → Import TickTick habits Excel.

## Fixtures

Tests use small synthetic files only:

- `app/src/test/resources/ticktick-backup-sample.csv`
- `app/src/test/resources/habits-sample.xlsx`

Do not commit a real TickTick export.
