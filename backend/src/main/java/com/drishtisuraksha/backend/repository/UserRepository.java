package com.drishtisuraksha.backend.repository;

import com.drishtisuraksha.backend.entity.User;
import com.drishtisuraksha.backend.enums.AccountStatus;
import com.drishtisuraksha.backend.enums.UserRole;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByEmail(String email);
    boolean existsByEmail(String email);
    Page<User> findByRole(UserRole role, Pageable pageable);
    Page<User> findByAccountStatus(AccountStatus accountStatus, Pageable pageable);
}
