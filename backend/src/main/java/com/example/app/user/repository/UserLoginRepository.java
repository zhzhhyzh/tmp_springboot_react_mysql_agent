package com.example.app.user.repository;

import com.example.app.user.entity.UserLogin;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserLoginRepository extends JpaRepository<UserLogin, Long> {
    Page<UserLogin> findByUserIdOrderByLoginTimeDesc(Long userId, Pageable pageable);
}
