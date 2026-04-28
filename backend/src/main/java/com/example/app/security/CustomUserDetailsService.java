package com.example.app.security;

import com.example.app.user.entity.UserAccount;
import com.example.app.user.repository.UserAccountRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class CustomUserDetailsService implements UserDetailsService {

    private final UserAccountRepository repo;

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        UserAccount acc = repo.findByUsername(username)
                .orElseThrow(() -> new UsernameNotFoundException("user not found: " + username));
        if (!"ACTIVE".equals(acc.getStatus())) {
            throw new UsernameNotFoundException("user disabled");
        }
        return User.builder()
                .username(acc.getUsername())
                .password(acc.getPasswordHash())
                .authorities(List.of(new SimpleGrantedAuthority("ROLE_" + acc.getRole())))
                .build();
    }
}
