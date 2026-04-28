package com.example.app.agent;

import com.example.app.common.ApiResponse;
import com.example.app.common.AuditLog;
import com.example.app.common.AuditLog.Actions;
import com.example.app.security.JwtAuthenticationFilter.AuthUser;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/agent")
@RequiredArgsConstructor
public class AgentController {

    private final AgentClient agentClient;

    @PostMapping("/chat")
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<Map<String, Object>> chat(@AuthenticationPrincipal AuthUser user,
                                                 @RequestBody ChatReq req) {
        int n = req.getMessages() == null ? 0 : req.getMessages().size();
        AuditLog.event(Actions.AGENT_CHAT, user.userId(),
                String.format("{messageCount=%d}", n));
        return ApiResponse.ok(agentClient.chat(user.userId(), req.getMessages()));
    }

    @GetMapping("/health")
    public ApiResponse<Map<String, Object>> health() {
        return ApiResponse.ok(agentClient.health());
    }

    @Data
    public static class ChatReq {
        @NotEmpty
        private List<Map<String, Object>> messages;
    }
}
