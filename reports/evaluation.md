# Extraction evaluation

Each run sends the ten unchanged UTF-8 reports to the real `POST /extract` endpoint. The prediction and label for every report are saved in [run 1](evaluation/run-1.json), [run 2](evaluation/run-2.json), and [run 3](evaluation/run-3.json).

| Run | Correct | Wrong | Missing | Extra | Both absent | Score |
| --- | ---: | ---: | ---: | ---: | ---: | ---: |
| 1 | 82 | 3 | 1 | 0 | 1 | 0.953 |
| 2 | 81 | 3 | 2 | 0 | 1 | 0.942 |
| 3 | 81 | 3 | 2 | 0 | 1 | 0.942 |

Score is correct / (correct + wrong + missing + extra), per field and pooled. An empty denominator is N/A. A pair of null values counts as both absent and stays out of the denominator. IDs, dates, booleans, zero, and punctuation retain their JSON types and exact values. Event terms are matched after trimming, collapsing whitespace, and lowercasing; punctuation remains. Each predicted event can be used once. Duplicate terms are paired in label order with the first unused matching prediction. Unmatched events contribute missing or extra counts for each non-null field.

The following wrong High predictions occurred in all three runs:

| Report | Field | Expected | Actual |
| --- | --- | --- | --- |
| doc-05 | events.onset_date | 2026-02-03 | 2026-03-02 |
| doc-08 | events.onset_date | 2026-06-05 | 2026-05-06 |
| doc-09 | patient_age | 0 | 8 |

Observed pooled range: 0.942 to 0.953. Missing serious values varied between runs. I would require at least 0.98 pooled accuracy and no wrong High values for age, serious, or onset date before release. That threshold holds this build, but it reduces the chance of presenting a confident wrong safety value as trustworthy. CI uses a 0.90 stable bound to catch a large regression without making this small variable sample flaky. The separate scorer fixture checks correct, wrong, missing, extra, and both-absent accounting.
