# Assistant architecture

The assistant is an Android offline first pipeline: query understanding, retrieval planning, hybrid retrieval, policy filtering, grounded generation, citation validation and streaming. Domain components are in `android/domain/src/main/java/com/keepsake/domain/assistant/`. `AssistantOrchestrator` coordinates runs and emits `AssistantStreamEvent`. `RoomAssistantRepository` persists conversations, answers, citations, feedback and metrics. The backend has no extracted fields or evidence, so retrieval is on device.
