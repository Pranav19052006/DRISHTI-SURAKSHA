# DRISHTI SURAKSHA — AI Model Evaluation & Limitations

## 1. Evaluation Status

Formal precision/recall benchmarking against a labelled public-safety dataset has **not yet been executed** in Part 6. No fabricated accuracy percentages are reported.

## 2. Known Limitations by Module

- **Smoke & Fire Baseline (`opencv-hsv-smoke-fire-baseline`):** Relies on HSV color thresholds; bright orange/yellow lights, sunsets, or fog can trigger false positives, and dark smoke in low light can cause false negatives.
- **Fall Detection (`opencv-temporal-posture-fall-experimental`):** Uses bounding-box aspect ratio; a single image cannot reliably distinguish sitting, bending, or lying down from a fall.
- **Accident Indicator (`opencv-motion-accident-indicator-experimental`):** Uses frame-to-frame motion delta; camera shake or sudden lighting changes can trigger false positives. Stopped vehicles alone are never treated as accidents.
- **Crowd Analysis (`opencv-crowd-density-experimental`):** Uses OpenCV HOG pedestrian detection, which undercounts heavily occluded crowds.
