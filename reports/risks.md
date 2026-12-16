# Risk map

| Risk | Requirement | Test ID and level | Result |
| --- | --- | --- | --- |
| Reader changes a case | Reader is read only; PATCH lists 403 | `ApiTest.readerCanReadButCannotSave`, API | Passed after fix; failed on starter |
| Reviewer sees a save that did not persist | Saved fields survive reload, API read, and SQLite read | `WorkflowTest.createFromReportAndSaveAgeAcrossReload`, browser; `ApiTest.reviewerCanSaveAndSqliteMatchesFreshApiRead`, API/storage | Passed |
| Editing events loses a sibling | Event IDs remain stable and untouched events survive | `WorkflowTest.addEventKeepsOriginalEvent`, `WorkflowTest.deleteEventKeepsSiblingById`, browser/API | Passed |
| Invalid supplied extraction enters storage | Supplied invalid values return 422 without creating a case | No automated test yet | Open |

Three of four risks have automated assertions; all three passed locally. The remaining gap is invalid supplied extraction. A passing suite could miss `POST /cases` accepting an invalid age or reporter ID and creating a draft with bad data. The next test would compare case count before and after a request with supplied age 121, require 422 with an `errors` entry for `patient_age`, and verify no case was added. The create path currently lacks catalog validation.

Other findings:

| Finding | Impact | Status |
| --- | --- | --- |
| Catalog allows age 120, but `check_case` rejects it with `>= 120` | A valid boundary value cannot be saved | Open; lower boundary 0 and neighboring -1 are tested |
| Updating age and events in one PATCH does not write `patient_age` in the event branch | A combined review save can show success while losing the age edit | Open; current browser tests save age and events separately |
| Three wrong High extraction values are listed in the evaluation report | Reviewers may trust a wrong value | Open; extractor kept unchanged as required |
