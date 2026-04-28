package com.example.app.user;

import com.example.app.common.AuditLog;
import com.example.app.common.AuditLog.Actions;
import com.example.app.common.BusinessException;
import com.example.app.common.PageResult;
import com.example.app.user.entity.UserAccount;
import com.example.app.user.entity.UserLogin;
import com.example.app.user.entity.UserProfile;
import com.example.app.user.repository.UserAccountRepository;
import com.example.app.user.repository.UserLoginRepository;
import com.example.app.user.repository.UserProfileRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class UserService {

    private final UserAccountRepository accountRepo;
    private final UserProfileRepository profileRepo;
    private final UserLoginRepository loginRepo;

    @Transactional(readOnly = true)
    public Map<String, Object> getMe(Long userId) {
        UserAccount a = accountRepo.findById(userId)
                .orElseThrow(() -> new BusinessException(404, "user not found"));
        UserProfile p = profileRepo.findByUserId(userId).orElseGet(UserProfile::new);

        Map<String, Object> out = new HashMap<>();
        out.put("id", a.getId());
        out.put("username", a.getUsername());
        out.put("email", a.getEmail());
        out.put("role", a.getRole());
        out.put("status", a.getStatus());
        out.put("createdAt", a.getCreatedAt());
        out.put("profile", p);
        return out;
    }

    @Transactional
    public UserProfile updateProfile(Long userId, UserProfile patch) {
        UserProfile p = profileRepo.findByUserId(userId).orElseGet(() -> {
            UserProfile np = new UserProfile();
            np.setUserId(userId);
            return np;
        });

        // Track which fields actually changed so the audit log shows only diffs.
        List<String> changed = new ArrayList<>();
        if (patch.getFullName() != null && !patch.getFullName().equals(p.getFullName())) {
            changed.add("fullName");
            p.setFullName(patch.getFullName());
        }
        if (patch.getAvatar() != null && !patch.getAvatar().equals(p.getAvatar())) {
            changed.add("avatar");
            p.setAvatar(patch.getAvatar());
        }
        if (patch.getPhone() != null && !patch.getPhone().equals(p.getPhone())) {
            changed.add("phone");
            p.setPhone(patch.getPhone());
        }
        if (patch.getBio() != null && !patch.getBio().equals(p.getBio())) {
            changed.add("bio");
            p.setBio(patch.getBio());
        }

        UserProfile saved = profileRepo.save(p);
        AuditLog.event(Actions.PROFILE_UPDATE, userId, userId,
                "changedFields=" + changed);
        return saved;
    }

    @Transactional(readOnly = true)
    public PageResult<UserLogin> loginHistory(Long userId, int page, int size) {
        Pageable pg = PageRequest.of(page, size);
        return PageResult.from(loginRepo.findByUserIdOrderByLoginTimeDesc(userId, pg));
    }
}
