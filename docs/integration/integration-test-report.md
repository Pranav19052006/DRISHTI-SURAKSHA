# Integration Test Report — Part 7 (Java–Python AI Integration)

## 1. Automated Tests Executed

### Java Unit Tests (`mvn test`)
- `JwtAndSecurityUnitTest` (4 tests): PASSED
- `AiIntegrationUnitTest` (5 mocked tests using Mockito for `PythonAiClient` and JPA repositories): PASSED
  - `healthServiceReportsAvailableAndUnavailable`
  - `processingCreatesPendingVerificationIncidentAndNeverAutoVerifies`
  - `duplicateDetectionReusesOpenIncidentWithinWindow`
  - `invalidConfidenceOrMissingFieldsAreRejected`
  - `invalidUploadExtensionIsRejectedBeforeCallingPython`

### Python Unit & Endpoint Tests (`pytest -v`)
- `test_health.py`, `test_validation.py`, `test_detection.py` (13 tests): PASSED

## 2. Live End-to-End MySQL + Browser Verification
- Requires starting MySQL (`MySQL80`), Python AI (`127.0.0.1:8000`), Java Spring Boot (`localhost:8080` with `DRISHTI_DB_PASSWORD` and `DRISHTI_JWT_SECRET`), and Frontend (`localhost:5500`).
