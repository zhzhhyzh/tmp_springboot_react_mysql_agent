package com.example.app.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jws;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtTokenProvider tokenProvider;
    private final StringRedisTemplate redis;

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        String header = request.getHeader("Authorization");
        if (header != null && header.startsWith("Bearer ")) {
            String token = header.substring(7);
            try {
                Jws<Claims> jws = tokenProvider.parse(token);
                Claims c = jws.getPayload();
                String type = c.get("type", String.class);
                String jti = c.getId();
                if ("access".equals(type) && jti != null
                        && !Boolean.TRUE.equals(redis.hasKey("bl:" + jti))) {
                    String username = c.get("username", String.class);
                    String role = c.get("role", String.class);
                    Long userId = Long.valueOf(c.getSubject());
                    var auth = new UsernamePasswordAuthenticationToken(
                            new AuthUser(userId, username, role),
                            null,
                            List.of(new SimpleGrantedAuthority("ROLE_" + role)));
                    auth.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
                    SecurityContextHolder.getContext().setAuthentication(auth);
                    MDC.put("userId", String.valueOf(userId));
                    log.debug("jwt auth ok user={} role={} jti={}", username, role, jti);
                } else if ("access".equals(type) && jti != null) {
                    log.warn("jwt blacklisted jti={}", jti);
                }
            } catch (Exception e) {
                // invalid token -> leave context empty -> 401 downstream
                log.warn("jwt invalid: {}", e.getMessage());
            }
        }
        chain.doFilter(request, response);
    }

    public record AuthUser(Long userId, String username, String role) {}
}
