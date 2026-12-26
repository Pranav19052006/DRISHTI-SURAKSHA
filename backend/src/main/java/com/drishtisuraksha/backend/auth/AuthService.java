package com.drishtisuraksha.backend.auth;

import com.drishtisuraksha.backend.auth.dto.*;
import com.drishtisuraksha.backend.entity.SystemLog;
import com.drishtisuraksha.backend.entity.User;
import com.drishtisuraksha.backend.enums.AccountStatus;
import com.drishtisuraksha.backend.enums.UserRole;
import com.drishtisuraksha.backend.exception.BadRequestException;
import com.drishtisuraksha.backend.exception.DuplicateResourceException;
import com.drishtisuraksha.backend.exception.ResourceNotFoundException;
import com.drishtisuraksha.backend.exception.TooManyRequestsException;
import com.drishtisuraksha.backend.repository.SystemLogRepository;
import com.drishtisuraksha.backend.repository.UserRepository;
import com.drishtisuraksha.backend.security.CustomUserDetails;
import com.drishtisuraksha.backend.security.JwtService;
import com.drishtisuraksha.backend.security.LoginRateLimiter;
import com.drishtisuraksha.backend.security.TokenRevocationService;
import io.jsonwebtoken.Claims;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final SystemLogRepository systemLogRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final TokenRevocationService tokenRevocationService;
    private final LoginRateLimiter loginRateLimiter;

    public AuthService(
            UserRepository userRepository,
            SystemLogRepository systemLogRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService,
            TokenRevocationService tokenRevocationService,
            LoginRateLimiter loginRateLimiter
    ) {
        this.userRepository = userRepository;
        this.systemLogRepository = systemLogRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.tokenRevocationService = tokenRevocationService;
        this.loginRateLimiter = loginRateLimiter;
    }

    @Transactional
    public UserProfileResponse register(RegisterRequest request) {
        if (!request.getPassword().equals(request.getConfirmPassword())) {
            throw new BadRequestException("Password and confirm password do not match.");
        }

        if (request.getRole() != null && !request.getRole().isBlank()
                && !"RESPONDER".equalsIgnoreCase(request.getRole().trim())) {
            throw new BadRequestException("Public registration cannot assign privileged roles. New users receive RESPONDER.");
        }

        String normalizedEmail = request.getEmail().trim().toLowerCase();
        if (userRepository.existsByEmail(normalizedEmail)) {
            throw new DuplicateResourceException("Email already registered: " + normalizedEmail);
        }

        User user = new User();
        user.setFullName(request.getFullName().trim());
        user.setEmail(normalizedEmail);
        user.setPhoneNumber(request.getPhoneNumber().trim());
        user.setPasswordHash(passwordEncoder.encode(request.getPassword()));
        // Security rule: public registration defaults to RESPONDER, never ADMIN.
        user.setRole(UserRole.RESPONDER);
        user.setAccountStatus(AccountStatus.ACTIVE);

        User saved = userRepository.save(user);
        recordAuthLog(saved, "USER_REGISTERED", "New user registered via public endpoint with RESPONDER role.");
        return UserProfileResponse.from(saved);
    }

    @Transactional
    public AuthResponse login(LoginRequest request) {
        String normalizedEmail = request.getEmail().trim().toLowerCase();
        if (loginRateLimiter.isBlocked(normalizedEmail)) {
            throw new TooManyRequestsException("Too many failed login attempts. Please wait 60 seconds and try again.");
        }

        User user = userRepository.findByEmail(normalizedEmail)
                .orElseThrow(() -> {
                    loginRateLimiter.recordFailure(normalizedEmail);
                    return new BadCredentialsException("Invalid email or password.");
                });

        if (!passwordEncoder.matches(request.getPassword(), user.getPasswordHash())) {
            loginRateLimiter.recordFailure(normalizedEmail);
            recordAuthLog(user, "LOGIN_FAILED", "Failed login attempt due to invalid credentials.");
            throw new BadCredentialsException("Invalid email or password.");
        }

        loginRateLimiter.reset(normalizedEmail);

        if (user.getAccountStatus() == AccountStatus.INACTIVE) {
            throw new DisabledException("Account is inactive. Please contact an administrator.");
        }
        if (user.getAccountStatus() == AccountStatus.BLOCKED) {
            throw new LockedException("Account is blocked. Please contact an administrator.");
        }

        CustomUserDetails userDetails = new CustomUserDetails(user);
        String token = jwtService.generateToken(userDetails);
        recordAuthLog(user, "LOGIN_SUCCESS", "User authenticated successfully.");

        return new AuthResponse(token, jwtService.getExpirationSeconds(), UserProfileResponse.from(user));
    }

    public void logout(String authHeader) {
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            throw new BadRequestException("Authorization Bearer token is required for logout.");
        }
        String token = authHeader.substring(7).trim();
        Claims claims = jwtService.parseAndValidateClaims(token);
        tokenRevocationService.revokeToken(
                jwtService.extractTokenId(claims),
                jwtService.extractExpiration(claims)
        );
    }

    @Transactional(readOnly = true)
    public UserProfileResponse getProfile(CustomUserDetails currentUser) {
        User user = userRepository.findById(currentUser.getId())
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        return UserProfileResponse.from(user);
    }

    @Transactional
    public UserProfileResponse updateProfile(CustomUserDetails currentUser, UpdateProfileRequest request) {
        User user = userRepository.findById(currentUser.getId())
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        user.setFullName(request.getFullName().trim());
        if (request.getPhoneNumber() != null) {
            user.setPhoneNumber(request.getPhoneNumber().trim());
        }
        return UserProfileResponse.from(userRepository.save(user));
    }

    private void recordAuthLog(User user, String actionType, String description) {
        SystemLog log = new SystemLog();
        log.setUser(user);
        log.setActionType(actionType);
        log.setModuleName("AUTHENTICATION");
        log.setDescription(description);
        systemLogRepository.save(log);
    }
}
