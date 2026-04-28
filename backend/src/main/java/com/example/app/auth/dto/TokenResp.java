package com.example.app.auth.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class TokenResp {
    private String accessToken;
    private String refreshToken;
    private long expiresIn;
    private String tokenType = "Bearer";
    private UserView user;

    public TokenResp(String accessToken, String refreshToken, long expiresIn, UserView user) {
        this.accessToken = accessToken;
        this.refreshToken = refreshToken;
        this.expiresIn = expiresIn;
        this.user = user;
    }

    @Data
    @AllArgsConstructor
    public static class UserView {
        private Long id;
        private String username;
        private String email;
        private String role;
    }
}
