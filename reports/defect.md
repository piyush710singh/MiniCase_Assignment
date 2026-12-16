# Reader can edit cases

The supplied README assigns Reader read-only access. `openapi.yaml` lists 403 for a denied PATCH. On the supplied starter, `ApiTest.readerCanReadButCannotSave` received 200 and the stored age changed from 40 to 41.

Baseline: `9a659f8afb63cdfe0dae7f6bc55741ecce70d785`

Before fix, the current TestNG regression was run against the baseline service with `mvn -Dtest=ApiTest#readerCanReadButCannotSave test`. The full output is in [defect-before.txt](defect-before.txt):

```text
Tests run: 1, Failures: 1, Errors: 0
expected [403] but found [200]
response patient_age: 41
```

The fix requires the reviewer role on the PATCH handler. The same test also checks that Reader can still GET the case and that a denied edit leaves age 40. A separate test checks that Reviewer can save age 41 and that the fresh API and SQLite file agree.

After fix, `pwsh -File run.ps1` passed. The full output is in [local-run.txt](local-run.txt):

```text
Tests run: 8, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS
```

The fix is the one-line change from `Depends(current_role)` to `Depends(require_reviewer)` in `app/minicase/main.py`.
