# MiniCase assessment overview

## What was in the ZIP

`SDET-Assessment.zip` contained `MiniCase-SDET-Exercise.pdf` and a second archive, `MiniCase-SDET-Candidate.zip`. The second archive held the MiniCase starter project. Its README explained how to run the app. The PDF described the assessment and its scoring.

MiniCase is a small, local web application for reviewing fictional safety reports. A Reviewer pastes report text into the page, asks the app to extract structured fields, creates a case, edits the case, and saves it. A Reader should be able to view cases but not change them. The product itself is a Python FastAPI service with a browser page and SQLite storage. The supplied files also include:

| File or directory | Purpose |
| --- | --- |
| `app/` and `web/` | API, extractor, and browser page |
| `catalog.json` | Field rules, including age 0 through 120 and reporter type IDs |
| `openapi.yaml` | HTTP endpoints, status codes, and response shapes |
| `documents/` | Ten fictional input reports |
| `expected/` | Reference values for those ten reports |
| `tests/` | Empty starter test directory |
| `docker-compose.yml` | Another way to start the supplied service |

The supplied extractor runs locally. It does not need an AI account or API key. The candidate was asked to keep the extractor, catalog, contract, input reports, and expected labels unchanged.

## What the assessment asked for

The brief allowed up to five active hours within 72 hours of the invitation. The invitation set the submission deadline at Thursday, 17 Dec 2026, end of day. The scoring adds up to 100 points:

| Area | Points | Expected evidence |
| --- | ---: | --- |
| Browser workflow | 20 | Create and edit through a real browser, reload, then check saved values independently |
| API and storage | 20 | Success and rejection responses, a catalog boundary, roles, and a read-only SQLite comparison |
| Defect and fix | 20 | One failing regression on the starter, a focused product fix, and the same test passing |
| Extractor evaluation | 15 | Score all ten reports three times and preserve predictions and summaries |
| CI and reproducibility | 15 | One local command, a GitHub Actions workflow, and uploaded evidence on success or failure |
| Risk review | 10 | Four main risks, mapped tests and results, plus the next check to add |

The PDF specifically suggested Python, pytest, and Playwright for the test suite. This project uses Java, Selenium, TestNG, and Maven because that was requested for this version of the assignment. Maven builds and runs the tests; TestNG provides the test annotations and assertions; Selenium drives Chrome. The Python service remains the product under test. This is a deliberate change from the PDF's requested test stack, so a reviewer who requires that exact stack may score it differently.

## How the project was built

The supplied starter was committed first as `9a659f8afb63cdfe0dae7f6bc55741ecce70d785`. The test project has one Maven file, three test classes, and two small helpers under `src/test/java/minicase/`. The test classes are grouped by what they exercise:

| Test | What it checks |
| --- | --- |
| `WorkflowTest.createFromReportAndSaveAgeAcrossReload` | Pastes `doc-01.txt` into the page, extracts and creates a case, saves a changed age, reloads, and compares the page with a fresh API read while checking untouched data |
| `WorkflowTest.addEventKeepsOriginalEvent` | Adds an event through the page and checks that the original event ID and value survive |
| `WorkflowTest.deleteEventKeepsSiblingById` | Deletes one event through the page and checks that the sibling's stored ID and value survive |
| `ApiTest.ageBoundaryAndRejectedEditPreserveData` | Accepts age 0, rejects the neighboring invalid age -1 with 422 and an error body, and confirms the saved case did not change |
| `ApiTest.reviewerCanSaveAndSqliteMatchesFreshApiRead` | Saves as Reviewer, reads the case again, and compares the value with the actual SQLite file opened read-only |
| `ApiTest.readerCanReadButCannotSave` | Lets Reader GET a case, requires 403 for Reader PATCH, checks that the denied edit changed nothing, and requires 401 with no token |
| `ExtractionEvaluationTest.scorerSeparatesMissingExtraWrongAndAbsent` | Checks the scoring rules with a fixed synthetic example |
| `ExtractionEvaluationTest.evaluateTenReportsThreeTimes` | Calls the real extractor 30 times and writes three auditable summaries |

Each workflow and API test creates its own case. The runner starts with a fresh test database and does not call the shared reset endpoint during tests. Browser assertions use explicit waits, then reload and reopen the case after saving. The suite does not rely on the page saying `Saved.` as proof of persistence.

## Defect found and fixed

The starter used the general role check on `PATCH /cases/{case_id}`. That let a Reader edit a case even though Reader is meant to be read only and the API contract lists a forbidden response. The regression test received 200 instead of 403 and showed the age had changed to 41. The focused fix changed that endpoint to require the Reviewer role. The same TestNG test was run against the baseline service before the fix and against the current service after it. The [defect report](reports/defect.md) links the full [failing output](reports/defect-before.txt) and passing output.

## Extractor results

For each of the three runs, the evaluator sends all ten unchanged reports to `POST /extract`. It compares typed scalar values and reporter IDs with the supplied labels. It pairs events one to one by normalized term, without removing meaningful punctuation. It counts correct, wrong, missing, extra, and both-absent values separately, and reports correct / (correct + wrong + missing + extra). A zero denominator is N/A.

The captured runs scored 0.953, 0.942, and 0.942 overall. Three wrong predictions were marked High in every run: two onset dates and one patient age. The prediction, label, field counts, and High errors for each report are in the three JSON files linked from the [evaluation report](reports/evaluation.md). The extractor was not changed. The proposed release bar is 0.98 overall and no wrong High values for age, seriousness, or onset date. The automated CI floor is 0.90 because the small sample varied between runs; a passing CI build does not mean the proposed release bar was met.

## Remaining risk

The [risk map](reports/risks.md) lists four main risks. Three have automated assertions and all three passed locally. The largest open gap is case creation from an extraction with a supplied invalid value: the brief requires 422 and no new case, but that path is not yet tested or fixed. The next test should send an invalid supplied age, require 422, and confirm the case count is unchanged.

Two other product findings remain open. The catalog allows age 120, while current validation rejects it. A combined update of age and events can omit the age write while reporting success. Those are recorded as findings rather than silently included in the green suite. The three High extractor mistakes are also open findings.

## How to run and submit

Install Python 3.12, Java 17 or newer, Maven, and Chrome. From this directory, install the supplied service dependencies with `python -m pip install -r app/requirements.txt`. Then run `pwsh -File .\run.ps1` on Windows PowerShell 7 or `bash run.sh` on Linux or macOS. The runner starts an isolated service on port 8765, creates a fresh database in `test-results/`, runs `mvn clean test`, and stops the service. Maven Surefire writes TestNG results to `target/surefire-reports/`. The [captured local run](reports/local-run.txt) had 8 passes, no failures, and no errors.

The GitHub Actions workflow runs on pushes and pull requests and uploads test results, extractor summaries, and service logs even on failure. It has been created but has not been verified on GitHub because this local repository has no remote. The local Git history has the starter commit followed by the assessment work. To get the submitted SHA, run `git rev-parse HEAD` after the final commit.

The invitation asks for a private GitHub repository, the full SHA, and a link to the matching Actions run in the reply email. If hosting or Actions is unavailable, its fallback is a ZIP with source, workflow, patch or commit references, exact run command, output, and reports. The private repository, reviewer invitation, CI run link, and reply email still need to be completed by the person submitting. The supplied message did not include a reviewer username or delivery address. Keep the exercise private.

The README records approximately one hour of active implementation time so far.
