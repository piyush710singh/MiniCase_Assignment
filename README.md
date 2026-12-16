# MiniCase assessment

MiniCase is the supplied Python service. The assessment tests use Java 17, Selenium, TestNG, and Maven. The original starter is commit `9a659f8afb63cdfe0dae7f6bc55741ecce70d785`. [Assignment overview](ASSIGNMENT_OVERVIEW.md) explains the brief, the starter package, the work, and the remaining steps.

## Run

Install Python 3.12, Java 17 or newer, Maven, and Chrome. From this directory, install the app dependencies once:

```sh
python -m pip install -r app/requirements.txt
```

On Windows with PowerShell 7:

```powershell
pwsh -File .\run.ps1
```

On Linux or macOS:

```sh
bash run.sh
```

The runner starts MiniCase on port 8765 with a fresh SQLite file under `test-results/`, waits for `/health`, runs `mvn clean test`, and stops the service. ChromeDriver is resolved by Selenium Manager. No token or remote model account is needed. The tests use the fictional demo tokens provided by the app. The command exits nonzero if startup, a required assertion, the evaluator, or the 0.90 extraction score gate fails.

TestNG results from Maven Surefire are in `target/surefire-reports/`. The three audit summaries are [run 1](reports/evaluation/run-1.json), [run 2](reports/evaluation/run-2.json), and [run 3](reports/evaluation/run-3.json). GitHub Actions uploads these and service logs even when checks fail.

## Results

Local run on 16 Dec 2026: 8 tests passed, 0 failed. The output is in [local-run.txt](reports/local-run.txt). See the [defect evidence](reports/defect.md), [extraction evaluation](reports/evaluation.md), and [risk map](reports/risks.md). The starter's Reader PATCH defect was reproduced before the fix and passed after it. The extractor, catalog, contract, documents, and expected labels are unchanged.

Approximate active time: 1 hour. Next check: reject an invalid supplied value on `POST /cases` and confirm no row is created.
