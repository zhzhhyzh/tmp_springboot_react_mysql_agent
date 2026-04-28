package com.example.app.common;

import com.example.app.security.JwtAuthenticationFilter.AuthUser;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.UUID;

/**
 * Injects per-request context into SLF4J MDC so every log line (and any
 * audit entry emitted during the request) can be correlated.
 *
 * MDC keys:
 *   traceId   -> short request id (also echoed back as X-Trace-Id response header)
 *   userId    -> authenticated user id (populated once JwtAuthenticationFilter runs)
 *   clientIp  -> X-Forwarded-For (first hop) or remoteAddr
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 10)
public class MdcFilter extends OncePerRequestFilter {

    public static final String MDC_TRACE_ID = "traceId";
    public static final String MDC_USER_ID = "userId";
    public static final String MDC_CLIENT_IP = "clientIp";
    public static final String HEADER_TRACE_ID = "X-Trace-Id";

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        String incoming = request.getHeader(HEADER_TRACE_ID);
        String traceId = (incoming == null || incoming.isBlank())
                ? UUID.randomUUID().toString().replace("-", "").substring(0, 16)
                : incoming;

        MDC.put(MDC_TRACE_ID, traceId);
        MDC.put(MDC_CLIENT_IP, clientIp(request));

        response.setHeader(HEADER_TRACE_ID, traceId);

        try {
            // userId is populated later by JwtAuthenticationFilter once the bearer
            // token has been validated. We still check here in case a chained call
            // already pushed an Authentication into the context.
            Authentication auth = SecurityContextHolder.getContext().getAuthentication();
            if (auth != null && auth.getPrincipal() instanceof AuthUser u) {
                MDC.put(MDC_USER_ID, String.valueOf(u.userId()));
            }
            chain.doFilter(request, response);
        } finally {
            MDC.clear();
        }
    }

    private String clientIp(HttpServletRequest req) {
        String xf = req.getHeader("X-Forwarded-For");
        if (xf != null && !xf.isBlank()) return xf.split(",")[0].trim();
        return req.getRemoteAddr();
    }
}
