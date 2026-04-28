package com.example.app.auth;

import com.example.app.auth.dto.LoginReq;
import com.example.app.auth.dto.RefreshReq;
import com.example.app.auth.dto.RegisterReq;
import com.example.app.auth.dto.TokenResp;
import com.example.app.common.ApiResponse;
import com.example.app.security.JwtAuthenticationFilter.AuthUser;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jws;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;
    private final com.example.app.security.JwtTokenProvider jwt;

    @PostMapping("/register")
    public ApiResponse<TokenResp> register(@Valid @RequestBody RegisterReq req, HttpServletRequest http) {
        return ApiResponse.ok(authService.register(req, http));
    }

    @PostMapping("/login")
    public ApiResponse<TokenResp> login(@Valid @RequestBody LoginReq req, HttpServletRequest http) {
        return ApiResponse.ok(authService.login(req, http));
    }

    @PostMapping("/refresh")
    public ApiResponse<TokenResp> refresh(@Valid @RequestBody RefreshReq req) {
        return ApiResponse.ok(authService.refresh(req));
    }

    @PostMapping("/logout")
    public ApiResponse<Void> logout(@AuthenticationPrincipal AuthUser user, HttpServletRequest http) {
        String jti = null;
        String header = http.getHeader("Authorization");
        if (header != null && header.startsWith("Bearer ")) {
            try {
                Jws<Claims> parsed = jwt.parse(header.substring(7));
                jti = parsed.getPayload().getId();
            } catch (Exception ignore) { }
        }
        authService.logout(user.userId(), jti);
        return ApiResponse.ok(null);
    }
}
