# AI Evaluation Methodology — DRISHTI SURAKSHA

- **AI Confidence vs. Accuracy:** Confidence score distribution (`/api/v1/analytics/ai-detections/confidence`) reflects model output scores, **not** emergency probability or model accuracy.
- **Confusion Matrix Evaluation (`POST /api/v1/analytics/ai-evaluation`):** Computes `Precision = TP / (TP + FP)`, `Recall = TP / (TP + FN)`, `F1 = 2 * P * R / (P + R)`, and `Accuracy = (TP + TN) / Total` with safe zero-division handling.
- **Limitations:** Experimental CV baselines should not be claimed production-ready without a labelled ground-truth evaluation dataset.
