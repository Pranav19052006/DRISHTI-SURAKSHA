# Performance Report — DRISHTI SURAKSHA

- **Target Environment:** Windows 11, 16 GB RAM, CPU-only inference.
- **Optimizations Implemented:**
  - Lazy/singleton OpenCV model initialization in `ai-service/app/services/image_service.py`.
  - CPU frame resizing (`resize_for_cpu`) and configurable video frame sampling (`VIDEO_SAMPLE_FPS=2`) with guaranteed temp-file cleanup.
  - Paginated Spring Data JPA queries (`Pageable`) and `open-in-view=false` in `application.properties`.
  - 10-second failure cooldown in `AiHealthService` to avoid flooding downed AI services.
- **Measured Unit Test Timings:** Java `mvn test` completed in under 10s; Python `pytest` completed in ~2.1s. Live load/stress benchmarking has **NOT** been performed.
