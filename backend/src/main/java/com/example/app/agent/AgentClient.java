package com.example.app.agent;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;

import java.util.Map;

@Slf4j
@Component
@RequiredArgsConstructor
public class AgentClient {

    private final WebClient orchestratorClient;

    public Map<String, Object> chat(Long userId, java.util.List<Map<String, Object>> messages) {
        long t0 = System.currentTimeMillis();
        int msgCount = messages == null ? 0 : messages.size();
        log.info("orchestrator call user={} messages={}", userId, msgCount);
        try {
            @SuppressWarnings("unchecked")
            Map<String, Object> resp = orchestratorClient.post()
                    .uri("/agent/chat")
                    .bodyValue(Map.of("userId", userId, "messages", messages))
                    .retrieve()
                    .bodyToMono(Map.class)
                    .block();
            log.info("orchestrator ok user={} elapsedMs={} model={}",
                    userId, System.currentTimeMillis() - t0,
                    resp == null ? null : resp.get("model"));
            return resp;
        } catch (Exception e) {
            log.error("orchestrator error user={} elapsedMs={} msg={}",
                    userId, System.currentTimeMillis() - t0, e.getMessage(), e);
            throw e;
        }
    }

    public Map<String, Object> health() {
        return orchestratorClient.get()
                .uri("/health")
                .retrieve()
                .bodyToMono(Map.class)
                .block();
    }
}
