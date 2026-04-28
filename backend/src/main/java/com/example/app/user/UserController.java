package com.example.app.user;

import com.example.app.common.ApiResponse;
import com.example.app.common.PageResult;
import com.example.app.security.JwtAuthenticationFilter.AuthUser;
import com.example.app.user.entity.UserLogin;
import com.example.app.user.entity.UserProfile;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    @GetMapping("/me")
    public ApiResponse<Map<String, Object>> me(@AuthenticationPrincipal AuthUser user) {
        return ApiResponse.ok(userService.getMe(user.userId()));
    }

    @PutMapping("/me")
    public ApiResponse<UserProfile> updateProfile(@AuthenticationPrincipal AuthUser user,
                                                  @RequestBody UserProfile patch) {
        return ApiResponse.ok(userService.updateProfile(user.userId(), patch));
    }

    @GetMapping("/me/login-history")
    public ApiResponse<PageResult<UserLogin>> loginHistory(@AuthenticationPrincipal AuthUser user,
                                                           @RequestParam(defaultValue = "0") int page,
                                                           @RequestParam(defaultValue = "20") int size) {
        return ApiResponse.ok(userService.loginHistory(user.userId(), page, size));
    }
}
